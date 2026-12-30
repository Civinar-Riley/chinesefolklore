package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.id;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

final class NianRenderer extends GeoEntityRenderer<Nian> {
    NianRenderer(EntityRendererProvider.Context ctx) {super(ctx,new Body());shadowRadius=.85f;}
    private static final class Body extends GeoModel<Nian> {
        @Override public ResourceLocation getModelResource(Nian n) {return id("geo/nian.geo.json");}
        @Override public ResourceLocation getTextureResource(Nian n) {return id("textures/entity/nian.png");}
        @Override public ResourceLocation getAnimationResource(Nian n) {return id("animations/nian.animation.json");}
    }
}
