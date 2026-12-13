package com.example.aviamod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AviaMod implements ModInitializer {
    public static final String MOD_ID = "aviamod";

    public static final EntityType<AviaEntity> AVIA_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "avia"),
            FabricEntityTypeBuilder.create(SpawnGroup.CREATURE, AviaEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.8f))
                    .build()
    );

    public static final RegistryKey<World> SANCTUARY_DIM = RegistryKey.of(
            RegistryKeys.WORLD,
            new Identifier(MOD_ID, "sanctuary")
    );

    private static final Map<UUID, BlockPos> SAVED_RETURN_POS = new HashMap<>();
    private static final Map<UUID, RegistryKey<World>> SAVED_RETURN_DIM = new HashMap<>();
    private static final Map<UUID, BlockPos> LAST_SAFE_SANCTUARY_POS = new HashMap<>();
    private static final Map<UUID, Boolean> FIRST_JOIN_DONE = new HashMap<>();

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(AVIA_ENTITY, AviaEntity.createAviaAttributes());
        DialogueManager.loadResponses();

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.player;
            UUID uuid = player.getUuid();

            if (!FIRST_JOIN_DONE.getOrDefault(uuid, false)) {
                FIRST_JOIN_DONE.put(uuid, true);
                ServerWorld world = player.getServerWorld();
                BlockPos playerPos = player.getBlockPos();

                DateStructureSpawner.spawnDateSetup(world, playerPos);

                AviaEntity avia = new AviaEntity(AVIA_ENTITY, world);
                avia.refreshPositionAndAngles(playerPos.getX() + 2, playerPos.getY(), playerPos.getZ() + 2, 0, 0);
                world.spawnEntity(avia);

                player.sendMessage(Text.literal("§d<Avia> §fI... I set up a little table for us. Please don't go too far..."), false);
            }
        });

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            String rawText = message.getContent().getString();
            String lowerText = rawText.toLowerCase().trim();
            ServerWorld world = sender.getServerWorld();

            if (rawText.equalsIgnoreCase("SAVE ME!")) {
                teleportToSanctuary(sender, "§d<Avia> §fI got you! Nobody can touch you here.");
                return;
            }

            if (lowerText.equals("bring me back safely pls")) {
                returnFromSanctuary(sender);
                return;
            }

            List<AviaEntity> nearbyAvias = world.getEntitiesByClass(
                    AviaEntity.class,
                    sender.getBoundingBox().expand(20.0),
                    entity -> true
            );

            if (!nearbyAvias.isEmpty()) {
                AviaEntity avia = nearbyAvias.get(0);

                if (lowerText.contains("what do you think of my house")) {
                    avia.setWaitingForHouseAnswer(true);
                    sender.sendMessage(Text.literal("§d<Avia> §fIt's cozy... b-but I could make it way bigger and safer for us! Do you want me to upgrade it? (yes/no)"), false);
                    return;
                }

                if (avia.isWaitingForHouseAnswer()) {
                    if (lowerText.equals("yes")) {
                        avia.setWaitingForHouseAnswer(false);
                        HouseUpgrader.upgradeHouse(world, sender.getBlockPos());
                        avia.addAffection(15);
                        sender.sendMessage(Text.literal("§d<Avia> §fTa-da! Magic! Now we have a proper cottage together!"), false);
                        return;
                    } else if (lowerText.equals("no")) {
                        avia.setWaitingForHouseAnswer(false);
                        sender.sendMessage(Text.literal("§d<Avia> §fOh... okay! Whatever makes you happiest, I respect it."), false);
                        return;
                    }
                }

                String reply = DialogueManager.getResponse(lowerText, avia);
                if (reply != null) {
                    sender.sendMessage(Text.literal("§d<Avia> §f" + reply), false);
                }
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                ServerWorld world = player.getServerWorld();

                if (!world.getRegistryKey().equals(SANCTUARY_DIM)) {
                    Box scanBox = player.getBoundingBox().expand(24.0);
                    List<Entity> nearbyEntities = world.getOtherEntities(player, scanBox);

                    for (Entity entity : nearbyEntities) {
                        if (entity instanceof LivingEntity && !(entity instanceof AviaEntity) && !(entity instanceof PassiveEntity)) {
                            String id = Registries.ENTITY_TYPE.getId(entity.getType()).toString().toLowerCase();
                            String name = entity.getName().getString().toLowerCase();

                            if (id.contains("dweller") || name.contains("dweller") || id.contains("stalker") || id.contains("man_from") || id.contains("cave_dweller")) {
                                teleportToSanctuary(player, "§d<Avia> §cNO! §fSomething was hunting you! I pulled you into my sanctuary!");
                                break;
                            }
                        }
                    }
                } else {
                    world.setTimeOfDay(6000);

                    if (player.isOnGround() && player.getY() > 10) {
                        LAST_SAFE_SANCTUARY_POS.put(player.getUuid(), player.getBlockPos());
                    }

                    if (player.getY() < 0) {
                        BlockPos safePos = LAST_SAFE_SANCTUARY_POS.getOrDefault(player.getUuid(), new BlockPos(0, 82, 0));
                        player.fallDistance = 0;
                        player.teleport(world, safePos.getX() + 0.5, safePos.getY() + 1, safePos.getZ() + 0.5, player.getYaw(), player.getPitch());
                        player.sendMessage(Text.literal("§d<Avia> §fCareful! I caught you before you fell into the void!"), false);
                    }

                    player.removeStatusEffect(StatusEffects.POISON);
                    player.removeStatusEffect(StatusEffects.DARKNESS);
                    player.removeStatusEffect(StatusEffects.BLINDNESS);
                    player.removeStatusEffect(StatusEffects.INSTANT_DAMAGE);
                    player.removeStatusEffect(StatusEffects.NAUSEA);
                    player.extinguish();

                    List<HostileEntity> hostiles = world.getEntitiesByClass(HostileEntity.class, player.getBoundingBox().expand(64.0), e -> true);
                    for (HostileEntity hostile : hostiles) {
                        hostile.discard();
                    }
                }
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player && player.getServerWorld().getRegistryKey().equals(SANCTUARY_DIM)) {
                if (source.isOf(DamageTypes.IN_FIRE) ||
                        source.isOf(DamageTypes.ON_FIRE) ||
                        source.isOf(DamageTypes.LAVA) ||
                        source.isOf(DamageTypes.FALL) ||
                        source.isOf(DamageTypes.MOB_ATTACK) ||
                        source.isOf(DamageTypes.GENERIC)) {
                    return false;
                }
            }
            return true;
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof PassiveEntity && entity.getWorld().getRegistryKey().equals(SANCTUARY_DIM)) {
                entity.dropStack(new ItemStack(Items.COOKED_BEEF, 4));
                entity.dropStack(new ItemStack(Items.COOKED_PORKCHOP, 3));
            }
        });
    }

    public static void teleportToSanctuary(ServerPlayerEntity player, String message) {
        if (player.getServer() == null) return;
        ServerWorld sanctuary = player.getServer().getWorld(SANCTUARY_DIM);
        if (sanctuary == null) return;

        if (!player.getServerWorld().getRegistryKey().equals(SANCTUARY_DIM)) {
            SAVED_RETURN_POS.put(player.getUuid(), player.getBlockPos());
            SAVED_RETURN_DIM.put(player.getUuid(), player.getServerWorld().getRegistryKey());
        }

        SanctuaryBuilder.ensureIslandsExist(sanctuary);

        BlockPos spawnPos = new BlockPos(0, 82, 0);
        LAST_SAFE_SANCTUARY_POS.put(player.getUuid(), spawnPos);
        player.fallDistance = 0;
        player.teleport(sanctuary, 0.5, 82.0, 0.5, player.getYaw(), player.getPitch());

        AviaEntity avia = new AviaEntity(AVIA_ENTITY, sanctuary);
        avia.refreshPositionAndAngles(2.5, 82.0, 2.5, 0, 0);
        sanctuary.spawnEntity(avia);

        player.sendMessage(Text.literal(message), false);
    }

    public static void returnFromSanctuary(ServerPlayerEntity player) {
        if (player.getServer() == null) return;
        if (!player.getServerWorld().getRegistryKey().equals(SANCTUARY_DIM)) {
            player.sendMessage(Text.literal("§d<Avia> §fWe're already in the normal world!"), false);
            return;
        }

        RegistryKey<World> returnDimKey = SAVED_RETURN_DIM.getOrDefault(player.getUuid(), World.OVERWORLD);
        ServerWorld returnWorld = player.getServer().getWorld(returnDimKey);
        BlockPos returnPos = SAVED_RETURN_POS.getOrDefault(player.getUuid(), returnWorld.getSpawnPos());

        if (returnWorld != null) {
            player.fallDistance = 0;
            player.teleport(returnWorld, returnPos.getX() + 0.5, returnPos.getY() + 1, returnPos.getZ() + 0.5, player.getYaw(), player.getPitch());
            player.sendMessage(Text.literal("§d<Avia> §fOkay, we're back! Stay close to me, alright?"), false);
        }
    }
}

