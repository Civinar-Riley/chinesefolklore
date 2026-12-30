package com.civinar.chinesefolklore;

import net.minecraft.core.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A placed block on a still water surface; never a drifting entity. */
final class RiverLantern extends Block {
    RiverLantern() { super(Properties.of().strength(0).sound(SoundType.LANTERN).noOcclusion().noCollission()
            .lightLevel(s->12).pushReaction(PushReaction.DESTROY)); }
    @Override public void setPlacedBy(Level w,BlockPos p,BlockState s,LivingEntity owner,ItemStack stack) {
        if(w instanceof ServerLevel server && owner instanceof Player player)GhostFestival.opening(server,p,player);
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) { return box(2,0,2,14,7,14); }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {
        var water=w.getFluidState(p.below());
        return w.getBlockState(p.below()).getBlock() instanceof LiquidBlock && water.is(FluidTags.WATER)
                && water.isSource() && w.getFluidState(p).isEmpty();
    }
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState other,LevelAccessor w,BlockPos p,BlockPos from) {
        return !canSurvive(s,w,p) ? Blocks.AIR.defaultBlockState() : s;
    }
}
