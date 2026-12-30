package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draw the plant's baked model above the soil, including both halves of tall flowers. */
@EventBusSubscriber(modid=ID, value=Dist.CLIENT)
public final class PlanterClient implements BlockEntityRenderer<Pottery.Plant> {
    private final BlockRenderDispatcher renderer;
    private PlanterClient(BlockRenderDispatcher renderer) { this.renderer = renderer; }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Pottery.PLANT.get(), ctx -> new PlanterClient(ctx.getBlockRenderDispatcher()));
    }
    @Override public int getViewDistance() { return 48; }
    @Override public void render(Pottery.Plant plant, float tick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(plant.stack().getItem() instanceof BlockItem item)) return;
        var state = item.getBlock().defaultBlockState();
        pose.pushPose();
        pose.translate(.5, 5.25 / 16, .5);
        if (state.is(Blocks.BAMBOO)) {
            var leaves = state.setValue(BambooStalkBlock.LEAVES, BambooLeaves.SMALL);
            for (int i = -1; i <= 1; i++) {
                pose.pushPose();
                pose.translate(i * .18, 0, i == 0 ? -.09 : .09);
                pose.scale(.46f, i == 0 ? .33f : i < 0 ? .21f : .26f, .46f);
                pose.translate(-.5, 0, -.5);
                renderer.renderSingleBlock(state, pose, buffers, light, overlay, ModelData.EMPTY, null);
                pose.translate(0, 1, 0);
                renderer.renderSingleBlock(leaves, pose, buffers, light, overlay, ModelData.EMPTY, null);
                pose.popPose();
            }
        } else {
            boolean tall = state.hasProperty(DoublePlantBlock.HALF);
            pose.scale(tall ? .49f : .74f, tall ? .33f : .66f, tall ? .49f : .74f);
            pose.translate(-.5, 0, -.5);
            renderer.renderSingleBlock(state, pose, buffers, light, overlay, ModelData.EMPTY, null);
            if (tall) {
                pose.translate(0, 1, 0);
                renderer.renderSingleBlock(state.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), pose, buffers, light, overlay, ModelData.EMPTY, null);
            }
        }
        pose.popPose();
    }
}
