package com.avia.mod;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class DialogueManager {

    private static class DialogueEntry {
        List<String> keywords = new ArrayList<>();
        String worldReply;
        String aviaReply;
    }

    private static final List<DialogueEntry> ENTRIES = new ArrayList<>();
    private static final List<String> FALLBACK_WORLD = new ArrayList<>();
    private static final List<String> FALLBACK_AVIA = new ArrayList<>();
    private static final Set<UUID> WAITING_FOR_HOUSE_TRICK = new HashSet<>();
    private static final Random RANDOM = new Random();

    public static void loadDialogue(ResourceManager manager) {
        ENTRIES.clear();
        FALLBACK_WORLD.clear();
        FALLBACK_AVIA.clear();

        Identifier id = new Identifier(AviaMod.MOD_ID, "dialogue/responses.json");
        Optional<Resource> resource = manager.getResource(id);

        if (resource.isPresent()) {
            try (InputStreamReader reader = new InputStreamReader(resource.get().getInputStream(), StandardCharsets.UTF_8)) {
                JsonObject root = new Gson().fromJson(reader, JsonObject.class);

                JsonArray entriesArr = root.getAsJsonArray("entries");
                for (JsonElement el : entriesArr) {
                    JsonObject obj = el.getAsJsonObject();
                    DialogueEntry entry = new DialogueEntry();
                    for (JsonElement kw : obj.getAsJsonArray("keywords")) {
                        entry.keywords.add(kw.getAsString().toLowerCase());
                    }
                    entry.worldReply = obj.get("world").getAsString();
                    entry.aviaReply = obj.get("avia").getAsString();
                    ENTRIES.add(entry);
                }

                for (JsonElement el : root.getAsJsonArray("fallback_world")) {
                    FALLBACK_WORLD.add(el.getAsString());
                }
                for (JsonElement el : root.getAsJsonArray("fallback_avia")) {
                    FALLBACK_AVIA.add(el.getAsString());
                }
            } catch (Exception e) {
                AviaMod.LOGGER.error("Failed to load Avia dialogue JSON", e);
            }
        }
    }

    public static void handlePlayerChat(ServerPlayerEntity player, String rawMessage) {
        String msg = rawMessage.toLowerCase().trim();
        ServerWorld world = player.getServerWorld();
        UUID playerId = player.getUuid();

        // 1. Check if Avia is waiting for "yes" or "no" on the magic trick house
        if (WAITING_FOR_HOUSE_TRICK.contains(playerId)) {
            if (msg.contains("yes") || msg.contains("yeah") || msg.contains("sure") || msg.contains("ok")) {
                WAITING_FOR_HOUSE_TRICK.remove(playerId);
                HouseUpgrader.buildCozyHouse(world, player, true);
                return;
            } else if (msg.contains("no") || msg.contains("nah") || msg.contains("nope") || msg.contains("dont")) {
                WAITING_FOR_HOUSE_TRICK.remove(playerId);
                HouseUpgrader.buildCozyHouse(world, player, false);
                return;
            }
        }

        // 2. Check for "what do you think of my house"
        if (msg.contains("think of my house") || msg.contains("rate my house") || msg.contains("look at my house")) {
            WAITING_FOR_HOUSE_TRICK.add(playerId);
            player.sendMessage(
                    Text.literal("<Avia> ").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD)
                            .append(Text.literal("U-um... it's a little small, isn't it? H-hey, do you wanna see a magic trick? (Say yes or no)").formatted(Formatting.WHITE)),
                    false
            );
            return;
        }

        // 3. Spawn the 3x3 Date Table & Avia if requested in chat
        if (msg.contains("spawn avia") || msg.contains("date me") || msg.contains("come out avia") || msg.contains("lets date")) {
            DateStructureSpawner.spawnDateSetup(world, player);
            return;
        }

        // 4. Match against the JSON dialogue entries (supports 1,000+ entries)
        for (DialogueEntry entry : ENTRIES) {
            for (String kw : entry.keywords) {
                if (msg.contains(kw)) {
                    sendDualReply(player, entry.worldReply, entry.aviaReply);
                    return;
                }
            }
        }

        // 5. Fallback reply if no specific keyword matched
        String worldFallback = FALLBACK_WORLD.isEmpty() ? "I am listening." : FALLBACK_WORLD.get(RANDOM.nextInt(FALLBACK_WORLD.size()));
        String aviaFallback = FALLBACK_AVIA.isEmpty() ? "I-I'm listening!" : FALLBACK_AVIA.get(RANDOM.nextInt(FALLBACK_AVIA.size()));
        sendDualReply(player, worldFallback, aviaFallback);
    }

    private static void sendDualReply(ServerPlayerEntity player, String worldText, String aviaText) {
        player.sendMessage(
                Text.literal("[The World] ").formatted(Formatting.DARK_RED, Formatting.BOLD)
                        .append(Text.literal(worldText).formatted(Formatting.RED, Formatting.ITALIC)),
                false
        );
        player.sendMessage(
                Text.literal("<Avia> ").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD)
                        .append(Text.literal(aviaText).formatted(Formatting.WHITE)),
                false
        );
    }
}
