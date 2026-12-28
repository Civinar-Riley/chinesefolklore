package com.civinar.chinesefolklore;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

/** Baked geometry and collision use the same coordinates in sixteenths of a block. */
final class Architecture extends Block {
    private static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    static void register() {
        BuildingParts.BOXES.forEach((part, boxes) -> {
            if (BuildingParts.TIMBER.contains(part)) {
                for (String material : List.of("peach", "dark_oak", "vermilion")) {
                    ChineseFolklore.block(material + "_" + part, () -> new Architecture(Blocks.CHERRY_PLANKS, boxes));
                }
            } else ChineseFolklore.block(part, () -> new Architecture(Blocks.STONE_BRICKS, boxes));
        });
    }
    Architecture(Block prototype, int[][] boxes) {
        super(Properties.ofFullCopy(prototype).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (int[] box : boxes) {
                int x = box[0], z = box[2], xx = box[3], zz = box[5];
                for (Direction d = Direction.NORTH; d != facing; d = d.getClockWise()) {
                    int newX = 16 - zz, newXX = 16 - z;
                    z = x; zz = xx; x = newX; xx = newXX;
                }
                shape = Shapes.or(shape, box(x, box[1], z, xx, box[4], zz));
            }
            shapes.put(facing, shape.optimize());
        }
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return rotate(s, m.getRotation(s.getValue(FACING))); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter world, BlockPos pos, CollisionContext c) { return shapes.get(s.getValue(FACING)); }
}
