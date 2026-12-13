package com.example.aviamod.client;

import com.example.aviamod.AviaEntity;
import com.example.aviamod.AviaMod;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.Identifier;

public class AviaRenderer extends BipedEntityRenderer<AviaEntity, PlayerEntityModel<AviaEntity>> {

    private static final Identifier TEXTURE = new Identifier(AviaMod.MOD_ID, "textures/entity/avia_skin.png");

    public AviaRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public Identifier getTexture(AviaEntity entity) {
        return TEXTURE;
    }
}
