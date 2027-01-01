package com.civinar.chinesefolklore;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;

/** Each section is a solid, independently breakable part of the temple wall. */
final class TemplePanel extends Block {
    static final IntegerProperty TILE=IntegerProperty.create("tile",0,8);
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    TemplePanel() { super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).noLootTable()); }
    @Override public net.minecraft.world.item.ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader world,net.minecraft.core.BlockPos pos,BlockState state) {
        return new net.minecraft.world.item.ItemStack(TaijiMural.MURAL.get());
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(TILE,FACE); }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState s,Mirror mirror) {
        int tile=s.getValue(TILE);
        if (mirror==Mirror.NONE) return s;
        return s.setValue(FACE,mirror.mirror(s.getValue(FACE))).setValue(TILE,tile+2-2*(tile%3));
    }
}
