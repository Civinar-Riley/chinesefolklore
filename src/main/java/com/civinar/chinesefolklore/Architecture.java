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
class Architecture extends Block {
    private static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    protected final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
    final String part;

    private static Block piece(String part, String timber, Block prototype, int[][] boxes) {
        return switch (part) {
            case "beam", "carved_beam" -> new TimberBeam(part,timber,prototype,boxes);
            case "pillar", "capital", "dougong" -> new TimberSupport(part,timber,prototype,boxes);
            case "courtyard_wall", "wall_cap", "ridge" -> new JoinedRun(part,null,prototype,boxes);
            default -> new Architecture(part,prototype,boxes);
        };
    }

    static void register() {
        BuildingParts.BOXES.forEach((part, boxes) -> {
            if (BuildingParts.TIMBER.contains(part)) {
                for (String material : List.of("peach", "dark_oak", "vermilion")) {
                    ChineseFolklore.block(material + "_" + part, () -> piece(part, material, Blocks.CHERRY_PLANKS, boxes));
                }
            } else ChineseFolklore.block(part, () -> piece(part, null, Blocks.STONE_BRICKS, boxes));
        });
    }
    Architecture(String part, Block prototype, int[][] boxes) {
        super(Properties.ofFullCopy(prototype).noOcclusion());
        this.part=part;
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
    @Override protected boolean skipRendering(BlockState state, BlockState other, Direction side) {
        // Only faces on full contact planes were marked for culling in the models.
        if (!other.is(this)) return false;
        if (!side.getAxis().isHorizontal()) return true;
        return state.getValue(FACING)==other.getValue(FACING);
    }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return rotate(s, m.getRotation(s.getValue(FACING))); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter world, BlockPos pos, CollisionContext c) { return shapes.get(s.getValue(FACING)); }
}
