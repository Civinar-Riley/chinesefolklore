package com.civinar.chinesefolklore;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.*;

/** Self-joining courses made of concentric layers. The original facing survives removal of the last neighbour. */
class JoinedRun extends Block {
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final BooleanProperty[] LINKS = {NORTH, EAST, SOUTH, WEST};
    protected final VoxelShape[] shapes = new VoxelShape[16];
    final String part, timber;

    JoinedRun(String part, String timber, Block material, int[][] profile) {
        super(Properties.ofFullCopy(material).noOcclusion());
        this.part=part;this.timber=timber;
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH)
                .setValue(NORTH,false).setValue(EAST,false).setValue(SOUTH,false).setValue(WEST,false));
        for (int i=1;i<16;i++) {
            var shape = Shapes.empty();
            for (int[] layer : profile) {
                int a=layer[2], b=layer[5], y=layer[1], top=layer[4];
                if (layer[0]!=0 || layer[3]!=16 || a+b!=16) throw new IllegalArgumentException("Asymmetric run");
                // One horizontal span, with optional wings to the north and south. Same profile as joinery.py.
                shape = Shapes.or(shape,box((i&8)!=0 ? 0 : a,y,a,(i&2)!=0 ? 16 : b,top,b));
                if (a>0 && (i&1)!=0) shape=Shapes.or(shape,box(a,y,0,b,top,a));
                if (a>0 && (i&4)!=0) shape=Shapes.or(shape,box(a,y,b,b,top,16));
            }
            shapes[i]=shape.optimize();
        }
    }

    private boolean connects(BlockState other, Direction side) {
        if (other.is(this)) return true;
        if (timber!=null && other.getBlock() instanceof TimberSupport post) return timber.equals(post.timber);
        return part.equals("ridge") && other.getBlock() instanceof Architecture ornament
                && ornament.part.equals("chiwen") && other.getValue(HORIZONTAL_FACING)==side.getOpposite();
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        b.add(HORIZONTAL_FACING,NORTH,EAST,SOUTH,WEST);
    }

    private static BooleanProperty link(Direction side) {
        return switch (side) {
            case NORTH -> NORTH; case EAST -> EAST; case SOUTH -> SOUTH; case WEST -> WEST;
            default -> throw new IllegalArgumentException(side.toString());
        };
    }

    // A single neighbour extends the straight piece all the way to its free end.
    static int arms(BlockState state) {
        int m=0;
        for (int i=0;i<4;i++) if (state.getValue(LINKS[i])) m |= 1<<i;
        return switch (m) {
            case 0 -> state.getValue(HORIZONTAL_FACING).getAxis()==Direction.Axis.Z ? 10 : 5;
            case 1,4 -> 5;
            case 2,8 -> 10;
            default -> m;
        };
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state=defaultBlockState().setValue(HORIZONTAL_FACING,context.getHorizontalDirection().getOpposite());
        var world=context.getLevel();
        for (int i=0;i<4;i++) {
            var p=context.getClickedPos().relative(SIDES[i]);
            if (world.hasChunkAt(p)) state=state.setValue(LINKS[i],connects(world.getBlockState(p),SIDES[i]));
        }
        return state;
    }

    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
                                                BlockPos pos, BlockPos other) {
        if (!side.getAxis().isHorizontal()) return state;
        return state.setValue(link(side),connects(neighbour,side));
    }

    @Override protected boolean skipRendering(BlockState state, BlockState adjacent, Direction face) {
        return face.getAxis().isHorizontal() && adjacent.is(this) && state.getValue(link(face))
                && adjacent.getValue(link(face.getOpposite()));
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        var s=state.setValue(HORIZONTAL_FACING,rotation.rotate(state.getValue(HORIZONTAL_FACING)));
        for (int i=0;i<4;i++) s=s.setValue(link(rotation.rotate(SIDES[i])),state.getValue(LINKS[i]));
        return s;
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        var s=state.setValue(HORIZONTAL_FACING,mirror.mirror(state.getValue(HORIZONTAL_FACING)));
        for (int i=0;i<4;i++) s=s.setValue(link(mirror.mirror(SIDES[i])),state.getValue(LINKS[i]));
        return s;
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return shapes[arms(state)];
    }
}
