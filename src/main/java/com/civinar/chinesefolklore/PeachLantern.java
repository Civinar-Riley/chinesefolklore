package com.civinar.chinesefolklore;

import net.minecraft.core.*;
import net.minecraft.sounds.*;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

final class PeachLantern extends Block {
    // Keep the five original save values. A recessed beam needs a longer hook than a flat ceiling.
    enum Mount implements StringRepresentable {
        UP(Direction.UP), NORTH(Direction.NORTH), SOUTH(Direction.SOUTH), WEST(Direction.WEST), EAST(Direction.EAST), BEAM(Direction.UP);

        final Direction side;
        Mount(Direction side) { this.side = side; }
        @Override public String getSerializedName() { return this == BEAM ? "beam" : side.getSerializedName(); }
        static Mount forSide(Direction side) { return valueOf(side.name()); }
        static Mount overhead(BlockState above) { return above.is(GardenDecor.BEAMS) ? BEAM : UP; }
    }
    static final EnumProperty<Mount> SUPPORT = EnumProperty.create("support", Mount.class);
    static final BooleanProperty MANUAL = BooleanProperty.create("manual");
    static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private final VoxelShape body;

    PeachLantern() {
        this(15, box(3,2,3,13,15,13));
    }
    PeachLantern(int light, VoxelShape body) {
        super(Properties.ofFullCopy(Blocks.CHERRY_PLANKS).noOcclusion().lightLevel(s -> isLit(s) ? light : 0));
        this.body = body;
        registerDefaultState(defaultBlockState().setValue(SUPPORT,Mount.UP).setValue(MANUAL,true).setValue(POWERED,false));
    }
    static boolean isLit(BlockState state) { return state.getValue(MANUAL) || state.getValue(POWERED); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(SUPPORT,MANUAL,POWERED); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos pos, CollisionContext ctx) { return body; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction support = ctx.getClickedFace().getOpposite();
        if (support == Direction.DOWN) return null;
        var pos = ctx.getClickedPos();
        var world = ctx.getLevel();
        var mount = support == Direction.UP ? Mount.overhead(world.getBlockState(pos.above())) : Mount.forSide(support);
        return defaultBlockState().setValue(SUPPORT,mount).setValue(POWERED,world.hasNeighborSignal(pos));
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction side = state.getValue(SUPPORT).side;
        var anchor = pos.relative(side);
        if (!level.hasChunkAt(anchor)) return false;
        if (side == Direction.UP && level.getBlockState(anchor).is(GardenDecor.BEAMS)) return true;
        return Block.canSupportCenter(level, anchor, side.getOpposite());
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor world, BlockPos pos, BlockPos from) {
        if (side != state.getValue(SUPPORT).side) return state;
        if (!canSurvive(state, world, pos)) return Blocks.AIR.defaultBlockState();
        return side == Direction.UP ? state.setValue(SUPPORT,Mount.overhead(neighbour)) : state;
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction side = state.getValue(SUPPORT).side;
        return side == Direction.UP ? state : state.setValue(SUPPORT, Mount.forSide(rotation.rotate(side)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(SUPPORT).side));
    }
    @Override protected void neighborChanged(BlockState s, Level world, BlockPos pos, Block b, BlockPos other, boolean piston) {
        if (world.isClientSide) return;
        boolean power=world.hasNeighborSignal(pos);
        if (power != s.getValue(POWERED)) world.setBlock(pos,s.setValue(POWERED,power),UPDATE_ALL);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.mayUseItemAt(pos,hit.getDirection(),player.getMainHandItem())) return InteractionResult.FAIL;
        if (!world.isClientSide && !s.getValue(POWERED)) {
            world.setBlock(pos,s.cycle(MANUAL),UPDATE_ALL);
            world.playSound(null,pos,SoundEvents.LANTERN_PLACE,SoundSource.BLOCKS,.6f,1.2f);
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }
}
