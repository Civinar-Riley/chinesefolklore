package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.id;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

final class RobeRenderer implements GeoRenderProvider {
    private GeoArmorRenderer<Garments.Robe> renderer;
    @Override public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(T entity, ItemStack stack,
            EquipmentSlot slot, HumanoidModel<T> original) {
        if (renderer == null) renderer = new ClothRenderer();
        var mc = net.minecraft.client.Minecraft.getInstance();
        renderer.prepForRender(entity, stack, slot, original, mc.renderBuffers().bufferSource(),
                mc.getTimer().getGameTimeDeltaPartialTick(true), 0, 0, 0, 0);
        return renderer;
    }
    /** Keep the split hem on the chest piece while matching the wearer's real leg poses. */
    private static final class ClothRenderer extends GeoArmorRenderer<Garments.Robe> {
        ClothRenderer() { super(new Model()); }
        @Override protected void applyBoneVisibilityBySlot(EquipmentSlot slot) {
            super.applyBoneVisibilityBySlot(slot);
            showLeg(rightLeg, slot);
            showLeg(leftLeg, slot);
        }
        private void showLeg(GeoBone leg, EquipmentSlot slot) {
            if (leg == null) return;
            boolean hem = slot == EquipmentSlot.CHEST && !body.isHidden();
            boolean sock = slot == EquipmentSlot.LEGS && !leg.isHidden();
            setBoneVisible(leg, hem || sock);
            for (var child : leg.getChildBones()) setBoneVisible(child, child.getName().startsWith("hem") ? hem : sock);
        }
    }
    private static final class Model extends GeoModel<Garments.Robe> {
        @Override public ResourceLocation getModelResource(Garments.Robe item) { return id("geo/" + item.suit.key + "_robe.geo.json"); }
        @Override public ResourceLocation getTextureResource(Garments.Robe item) { return id("textures/armor/" + item.suit.key + ".png"); }
        @Override public ResourceLocation getAnimationResource(Garments.Robe item) { return id("animations/robes.animation.json"); }
    }
}
