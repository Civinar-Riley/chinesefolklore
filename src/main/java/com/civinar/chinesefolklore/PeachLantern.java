package com.civinar.chinesefolklore;

import net.minecraft.core.*;
import net.minecraft.sounds.*;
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
    static final DirectionProperty SUPPORT = DirectionProperty.create("support", d -> d != Direction.DOWN);
    static final BooleanProperty MANUAL = BooleanProperty.create("manual");
    static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private final VoxelShape body;

    PeachLantern() {
        this(15, box(3,2,3,13,15,13));
    }
    PeachLantern(int light, VoxelShape body) {
        super(Properties.ofFullCopy(Blocks.CHERRY_PLANKS).noOcclusion().lightLevel(s -> isLit(s) ? light : 0));
        this.body = body;
        registerDefaultState(defaultBlockState().setValue(SUPPORT,Direction.UP).setValue(MANUAL,true).setValue(POWERED,false));
    }
    static boolean isLit(BlockState state) { return state.getValue(MANUAL) || state.getValue(POWERED); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(SUPPORT,MANUAL,POWERED); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos pos, CollisionContext ctx) { return body; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction support = ctx.getClickedFace().getOpposite();
        if (support == Direction.DOWN) return null;
        return defaultBlockState().setValue(SUPPORT,support).setValue(POWERED,ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction side = state.getValue(SUPPORT);
        return Block.canSupportCenter(level, pos.relative(side), side.getOpposite());
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor world, BlockPos pos, BlockPos from) {
        return side == state.getValue(SUPPORT) && !canSurvive(state, world, pos) ? Blocks.AIR.defaultBlockState() : state;
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(SUPPORT,rotation.rotate(state.getValue(SUPPORT))); }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.setValue(SUPPORT,mirror.mirror(state.getValue(SUPPORT))); }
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
