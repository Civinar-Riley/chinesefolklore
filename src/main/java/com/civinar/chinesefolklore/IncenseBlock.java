package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

class IncenseBlock extends Block implements EntityBlock {
    static final IntegerProperty STICKS = IntegerProperty.create("sticks", 0, 4);
    static final IntegerProperty BURNING = IntegerProperty.create("burning", 0, 4);
    static final BooleanProperty ASH_LAYER = BooleanProperty.create("ash_layer");
    final int capacity;
    private static final VoxelShape INCENSE_SHAPE = box(5, 0, 5, 11, 10, 11);

    IncenseBlock(int capacity) {
        super((capacity == 0 ? Properties.of().strength(0).noCollission().sound(SoundType.BAMBOO) :
                Properties.ofFullCopy(Blocks.COPPER_BLOCK).strength(3.5f)).noOcclusion().pushReaction(PushReaction.BLOCK));
        this.capacity = capacity;
        registerDefaultState(defaultBlockState().setValue(STICKS, capacity == 0 ? 1 : 0).setValue(BURNING, 0).setValue(ASH_LAYER, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(STICKS, BURNING, ASH_LAYER); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new IncenseEntity(pos, state); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) { return INCENSE_SHAPE; }

    /** Local north is the side with two feet. Only the vessels have a facing. */
    static final class Ding extends IncenseBlock {
        static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        private static final VoxelShape BODY = Shapes.or(box(1, 4, 1, 15, 12, 15), box(2, 0, 2, 14, 4, 14));
        private static final VoxelShape NS = Shapes.or(BODY, box(1, 12, 5, 3, 16, 11), box(13, 12, 5, 15, 16, 11));
        private static final VoxelShape EW = Shapes.or(BODY, box(5, 12, 1, 11, 16, 3), box(5, 12, 13, 11, 16, 15));

        Ding(int capacity) {
            super(capacity);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(FACING);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext c) {
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NS : EW;
        }
        @Override protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }
        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        }
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return capacity > 0 || level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState s, Direction d, BlockState next, LevelAccessor world, BlockPos pos, BlockPos from) {
        return d == Direction.DOWN && !canSurvive(s, world, pos) ? Blocks.AIR.defaultBlockState() : s;
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof IncenseEntity burner) burner.pulse(level);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        boolean ash = capacity > 0 && stack.is(ASH.get());
        boolean stick = capacity > 0 && stack.is(INCENSE.get().asItem());
        boolean flint = stack.is(Items.FLINT_AND_STEEL);
        if (!ash && !stick && !flint && !stack.is(IncenseItem.LIT.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!player.mayUseItemAt(pos, hit.getDirection(), stack)) return ItemInteractionResult.FAIL;
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof IncenseEntity burner) {
            burner.settle(server);
            if (burner.isRemoved()) return ItemInteractionResult.CONSUME;
            if (ash || stick) {
                String failure = ash ? burner.addAsh() : burner.insert();
                if (failure != null) player.displayClientMessage(Component.translatable("message.chinese_folklore." + failure), true);
                else {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.6f, 1.25f);
                }
            } else if ((flint || IncenseItem.active(stack, level)) && burner.ignite(server)) {
                if (flint) IncenseItem.useIgniter(stack, player, hand);
                level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 1);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
