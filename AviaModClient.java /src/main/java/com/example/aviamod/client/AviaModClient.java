package com.example.aviamod.client;

import com.example.aviamod.AviaMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class AviaModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // 1. Register Avia's 3D model and skin
        EntityRendererRegistry.register(AviaMod.AVIA_ENTITY, AviaRenderer::new);

        // 2. Register the Love/Affection/Obsession HUD meters
        HudRenderCallback.EVENT.register(new MeterHudOverlay());
    }
}
