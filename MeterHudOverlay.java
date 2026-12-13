package com.example.aviamod.client;

import com.example.aviamod.AviaEntity;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Box;
import java.util.List;

public class MeterHudOverlay implements HudRenderCallback {

    @Override
    public void onHudRender(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;

        // Find the nearest Avia within 30 blocks
        Box searchBox = client.player.getBoundingBox().expand(30.0);
        List<AviaEntity> nearbyAvias = client.world.getEntitiesByClass(AviaEntity.class, searchBox, entity -> true);
        if (nearbyAvias.isEmpty()) return;

        AviaEntity avia = nearbyAvias.get(0);

        int x = 10;
        int y = 10;
        int barWidth = 100;
        int barHeight = 8;
        int spacing = 18;

        // 1. Love Bar (Hot Pink)
        drawMeter(context, client, "Love", avia.getLove(), x, y, barWidth, barHeight, 0xFFFF4D88);

        // 2. Affection Bar (Soft Coral/Peach)
        drawMeter(context, client, "Affection", avia.getAffection(), x, y + spacing, barWidth, barHeight, 0xFFFF9966);

        // 3. Obsession Bar (Deep Yandere Purple)
        drawMeter(context, client, "Obsession", avia.getObsession(), x, y + (spacing * 2), barWidth, barHeight, 0xFF9900CC);
    }

    private void drawMeter(DrawContext context, MinecraftClient client, String label, int value, int x, int y, int width, int height, int color) {
        // Draw label text
        context.drawTextWithShadow(client.textRenderer, label + ": " + value + "%", x, y, 0xFFFFFF);

        int barY = y + 9;
        // Dark background border
        context.fill(x - 1, barY - 1, x + width + 1, barY + height + 1, 0xAA000000);
        // Empty bar track
        context.fill(x, barY, x + width, barY + height, 0xFF333333);
        // Filled progress bar
        int filledWidth = (int) ((value / 100.0f) * width);
        context.fill(x, barY, x + filledWidth, barY + height, color);
    }
}
