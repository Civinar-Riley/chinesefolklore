package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@EventBusSubscriber(modid=ID, value=Dist.CLIENT)
public final class FuzhouClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent e) { e.register(MENU.get(), FuzhouScreen::new); e.register(KingRitual.MENU.get(),KingScreen::new); e.register(SpringMenu.MENU.get(),SpringFestivalScreen::new);e.register(GhostMenu.MENU.get(),GhostFestivalScreen::new); }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(DOG.get(), DogRenderer::new);
        e.registerEntityRenderer(Wildlife.DEER.get(), ctx -> new WildlifeRenderer<>(ctx, new WildlifeRenderer.Sika(), "deer", .5f));
        e.registerEntityRenderer(Wildlife.CROC.get(), ctx -> new WildlifeRenderer<>(ctx, new WildlifeRenderer.Reptile(), "crocodile", .65f));
        e.registerEntityRenderer(CorpseKing.TYPE.get(), KingRenderer::new);
        e.registerEntityRenderer(Nian.TYPE.get(), NianRenderer::new);
        e.registerEntityRenderer(PaperDoll.TYPE.get(), PaperDollRenderer::new);
        e.registerEntityRenderer(WanderingGhost.TYPE.get(), GhostRenderer::new);
        e.registerEntityRenderer(QING.get(), ctx -> new GeoEntityRenderer<>(ctx, new QingModel()));
        e.registerEntityRenderer(FLIGHT.get(), ThrownItemRenderer::new);
        e.registerEntityRenderer(Firecrackers.FLIGHT.get(), ThrownItemRenderer::new);
    }
    @SubscribeEvent public static void clearWater(ViewportEvent.RenderFog event) {
        if (event.getType() != net.minecraft.world.level.material.FogType.WATER
                || !(event.getCamera().getEntity() instanceof net.minecraft.world.entity.player.Player viewer)
                || !Garments.CROCODILE.full(viewer) || viewer.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)
                || viewer.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS)) return;
        float far = Minecraft.getInstance().gameRenderer.getRenderDistance();
        event.setNearPlaneDistance(far);
        event.setFarPlaneDistance(far + 16);
        event.setCanceled(true);
    }
    private static final class QingModel extends GeoModel<QingZombie> {
        @Override public ResourceLocation getModelResource(QingZombie mob) {
            return id(Sealing.marked(mob) ? "geo/qing_bound.geo.json" : "geo/qing_zombie.geo.json");
        }
        @Override public ResourceLocation getTextureResource(QingZombie mob) { return id("textures/entity/qing_zombie.png"); }
        @Override public ResourceLocation getAnimationResource(QingZombie mob) { return id("animations/qing_zombie.animation.json"); }
    }
    private static final class DogRenderer extends MobRenderer<Wolf, WolfModel<Wolf>> {
        DogRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new WolfModel<>(dogMesh()), .45f);
            addLayer(new WolfCollarLayer(this));
            addLayer(new WolfArmorLayer(this, ctx.getModelSet()));
        }
        private static ModelPart dogMesh() {
            var mesh = WolfModel.createMeshDefinition(CubeDeformation.NONE);
            var root = mesh.getRoot();
            root.getChild("head").addOrReplaceChild("real_head", CubeListBuilder.create()
                    .texOffs(0,0).addBox(-2,-3,-2,6,6,4)
                    .texOffs(16,14).addBox(-2,-5,0,2,2,1).addBox(2,-5,0,2,2,1)
                    .texOffs(16,18).addBox(-2,-6,0,1,1,1).addBox(3,-6,0,1,1,1)
                    .texOffs(0,10).addBox(-.5f,0,-5,3,3,4), PartPose.ZERO);
            root.getChild("tail").addOrReplaceChild("real_tail", CubeListBuilder.create()
                    .texOffs(9,18).addBox(0,0,-1,2,6,2).texOffs(9,24).addBox(0,4,-3,2,2,2), PartPose.ZERO);
            return LayerDefinition.create(mesh, 64, 32).bakeRoot();
        }
        @Override protected float getBob(Wolf wolf, float tick) { return wolf.getTailAngle(); }
        @Override public ResourceLocation getTextureLocation(Wolf wolf) { return id("textures/entity/black_dog.png"); }
    }
    @SubscribeEvent public static void layers(EntityRenderersEvent.AddLayers e) {
        add(e, EntityType.ZOMBIE); add(e, EntityType.HUSK); add(e, EntityType.DROWNED); add(e, EntityType.ZOMBIE_VILLAGER);
    }
    private static <T extends LivingEntity> void add(EntityRenderersEvent.AddLayers e, EntityType<T> type) {
        if (e.getRenderer(type) instanceof LivingEntityRenderer<?, ?> renderer) attach(renderer);
    }
    private static <T extends LivingEntity, M extends EntityModel<T>> void attach(LivingEntityRenderer<T,M> renderer) {
        renderer.addLayer(new RenderLayer<T,M>(renderer) {
            @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float walk, float speed,
                                         float tick, float age, float yaw, float pitch) {
                if (!Sealing.marked(mob) || mob.isInvisible() || !(getParentModel() instanceof HeadedModel model)) return;
                pose.pushPose();
                if (mob.isBaby()) { pose.scale(.75f,.75f,.75f); pose.translate(0, 1, 0); }
                model.getHead().translateAndRotate(pose);
                pose.translate(0, -.25, -.31);
                pose.scale(.51f, -.51f, -.51f);
                Minecraft.getInstance().getItemRenderer().renderStatic(SEAL.get().getDefaultInstance(), ItemDisplayContext.NONE,
                        light, OverlayTexture.NO_OVERLAY, pose, buffers, mob.level(), mob.getId());
                pose.popPose();
            }
        });
    }
}
