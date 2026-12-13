
package com.avia.mod;

import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class AviaEntity extends PathAwareEntity {

    private static final TrackedData<Integer> LOVE = DataTracker.registerData(AviaEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> AFFECTION = DataTracker.registerData(AviaEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> OBSESSION = DataTracker.registerData(AviaEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private int kissTicks = 0;
    public boolean dateSucceeded = false;
    public boolean isFollowing = false;
    private int eatingTicks = 0;
    private int kissStepTicks = 0;
    private int foodCooldown = 0;
    private PlayerEntity targetPartner = null;

    public AviaEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createAviaAttributes() {
        return PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 0.8));
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        this.dataTracker.startTracking(LOVE, 20);
        this.dataTracker.startTracking(AFFECTION, 15);
        this.dataTracker.startTracking(OBSESSION, 5);
    }

    public int getLove() { return this.dataTracker.get(LOVE); }
    public void setLove(int val) { this.dataTracker.set(LOVE, MathHelper.clamp(val, 0, 100)); }

    public int getAffection() { return this.dataTracker.get(AFFECTION); }
    public void setAffection(int val) { this.dataTracker.set(AFFECTION, MathHelper.clamp(val, 0, 100)); }

    public int getObsession() { return this.dataTracker.get(OBSESSION); }
    public void setObsession(int val) { this.dataTracker.set(OBSESSION, MathHelper.clamp(val, 0, 100)); }

    public void setTargetPartner(PlayerEntity player) {
        this.targetPartner = player;
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.getWorld().isClient) {
            handleCommandActions();

            // 3-Second Crouch-and-Look Kiss Mechanic
            PlayerEntity player = this.getWorld().getClosestPlayer(this, 3.0);
            if (player != null && player.isSneaking() && isPlayerLookingAtAvia(player)) {
                kissTicks++;
                if (kissTicks >= 60) {
                    kissTicks = 0;
                    setLove(getLove() + 10);
                    setAffection(getAffection() + 15);
                    setObsession(getObsession() + 5);

                    if (this.getWorld() instanceof ServerWorld serverWorld) {
                        serverWorld.spawnParticles(ParticleTypes.HEART, this.getX(), this.getEyeY() + 0.3, this.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
                    }
                    player.sendMessage(Text.literal("§d<Avia> §fE-eh?! Y-you're so close... m-my heart is racing..."), false);
                }
            } else {
                kissTicks = 0;
            }
        }
    }

    public void handleCommandActions() {
        // 1. Eating like a player animation (32 ticks)
        if (eatingTicks > 0) {
            eatingTicks--;
            if (eatingTicks % 4 == 0) {
                this.playSound(SoundEvents.ENTITY_GENERIC_EAT, 0.8F, 1.0F);
            }
            if (eatingTicks == 0) {
                this.clearActiveItem();
                this.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
                this.playSound(SoundEvents.ENTITY_PLAYER_BURP, 0.7F, 1.0F);
            }
        }

        // 2. "Kiss me" walk + step forward + heart burst
        if (kissStepTicks > 0 && targetPartner != null) {
            this.getLookControl().lookAt(targetPartner, 30.0F, 30.0F);
            double dist = this.squaredDistanceTo(targetPartner);
            if (dist > 1.1D) {
                this.getNavigation().startMovingTo(targetPartner, 1.15D);
            } else {
                this.getNavigation().stop();
                kissStepTicks--;
                if (kissStepTicks == 5) {
                    Vec3d step = targetPartner.getPos().subtract(this.getPos()).normalize().multiply(0.25);
                    this.addVelocity(step.x, 0, step.z);
                    this.velocityModified = true;
                }
                if (kissStepTicks == 1 && this.getWorld() instanceof ServerWorld sw) {
                    sw.spawnParticles(ParticleTypes.HEART, this.getX(), this.getEyeY() + 0.2, this.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
                    this.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6F, 1.4F);
                }
            }
        }

        // 3. Follow mode when unlocked
        if (dateSucceeded && isFollowing && targetPartner != null && kissStepTicks <= 0) {
            if (this.getPose() == EntityPose.SLEEPING) {
                this.setPose(EntityPose.STANDING);
            }
            double dist = this.squaredDistanceTo(targetPartner);
            if (dist > 9.0D) {
                this.getNavigation().startMovingTo(targetPartner, 1.1D);
            } else if (dist < 4.0D) {
                this.getNavigation().stop();
            }
        }

        // 4. Automatically toss food like a player when nearby player is hungry
        if (foodCooldown > 0) foodCooldown--;
        PlayerEntity hungryPlayer = this.getWorld().getClosestPlayer(this, 10.0);
        if (hungryPlayer != null && hungryPlayer.getHungerManager().getFoodLevel() <= 16 && foodCooldown == 0) {
            this.getLookControl().lookAt(hungryPlayer, 30.0F, 30.0F);
            this.swingHand(Hand.MAIN_HAND);

            Vec3d throwDir = hungryPlayer.getEyePos().subtract(this.getEyePos()).normalize().multiply(0.32);
            ItemEntity foodDrop = new ItemEntity(
                    this.getWorld(),
                    this.getX(),
                    this.getEyeY() - 0.3,
                    this.getZ(),
                    new ItemStack(Items.COOKED_BEEF, 2)
            );
            foodDrop.setVelocity(throwDir.x, throwDir.y + 0.15, throwDir.z);
            foodDrop.setPickupDelay(10);
            this.getWorld().spawnEntity(foodDrop);

            hungryPlayer.sendMessage(Text.literal("§d<Avia> §fHere, eat this—you let your hunger drop again."), false);
            foodCooldown = 200; // 10-second cooldown
        }
    }

    public void startEatingLikePlayer() {
        this.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.COOKED_BEEF));
        this.setCurrentHand(Hand.MAIN_HAND);
        this.eatingTicks = 32;
    }

    public void triggerWalkKiss(PlayerEntity player) {
        this.targetPartner = player;
        this.kissStepTicks = 15;
    }

    public void sleepBesidePlayer(PlayerEntity player) {
        this.isFollowing = false;
        this.getNavigation().stop();
        this.setPosition(player.getX() + 0.8, player.getY(), player.getZ());
        this.setPose(EntityPose.SLEEPING);
    }

    private boolean isPlayerLookingAtAvia(PlayerEntity player) {
        Vec3d lookVec = player.getRotationVec(1.0F).normalize();
        Vec3d toAvia = new Vec3d(this.getX() - player.getX(), this.getEyeY() - player.getEyeY(), this.getZ() - player.getZ()).normalize();
        return lookVec.dotProduct(toAvia) > 0.85;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("AviaLove", getLove());
        nbt.putInt("AviaAffection", getAffection());
        nbt.putInt("AviaObsession", getObsession());
        nbt.putBoolean("AviaDateSucceeded", dateSucceeded);
        nbt.putBoolean("AviaIsFollowing", isFollowing);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("AviaLove")) setLove(nbt.getInt("AviaLove"));
        if (nbt.contains("AviaAffection")) setAffection(nbt.getInt("AviaAffection"));
        if (nbt.contains("AviaObsession")) setObsession(nbt.getInt("AviaObsession"));
        if (nbt.contains("AviaDateSucceeded")) dateSucceeded = nbt.getBoolean("AviaDateSucceeded");
        if (nbt.contains("AviaIsFollowing")) isFollowing = nbt.getBoolean("AviaIsFollowing");
    }
}
