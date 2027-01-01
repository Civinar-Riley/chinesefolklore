package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.core.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.*;

final class Gravestone extends Block {
    static final DirectionProperty FACE = BlockStateProperties.HORIZONTAL_FACING;
    static final IntegerProperty RESULT = IntegerProperty.create("result",0,2);
    static final DeferredBlock<Gravestone> STONE = block("gravestone", Gravestone::new);
    static final DeferredBlock<Block> SOIL = block("grave_soil", () -> new Block(Properties.ofFullCopy(Blocks.COARSE_DIRT)));
    static final DeferredBlock<Block> STAND = block("stone_offering_stand", () -> new Block(Properties.ofFullCopy(Blocks.STONE_BRICKS).noOcclusion()) {
        private final VoxelShape stand = Shapes.or(box(1,0,2,15,3,14),box(2,3,3,14,13,13),box(0,13,0,16,16,16));
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(RESULT);}
        @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos pos, CollisionContext ctx) { return stand; }
    });
    static final DeferredItem<Item> MONEY = ITEMS.registerSimpleItem("joss_paper");
    static void register() {}

    private static final VoxelShape ACROSS = Shapes.or(box(1,0,3,15,3,13),box(3,3,5,13,16,11));
    private static final VoxelShape ALONG = Shapes.or(box(3,0,1,13,3,15),box(5,3,3,11,16,13));
    Gravestone() { super(Properties.ofFullCopy(Blocks.STONE_BRICKS).noOcclusion()); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACE); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.setValue(FACE,m.mirror(s.getValue(FACE))); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACE,ctx.getHorizontalDirection().getOpposite());
    }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos pos, CollisionContext ctx) {
        return s.getValue(FACE).getAxis()==Direction.Axis.Z ? ACROSS : ALONG;
    }
}
