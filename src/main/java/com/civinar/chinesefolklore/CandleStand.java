package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

/** A single removable ritual candle. Its item stays on the server, its visible state is a block property. */
final class CandleStand extends GardenDecor implements EntityBlock {
    static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);
    static final int EMPTY = 0, READY = 1, LIT = 2;
    static final DeferredBlock<CandleStand> STAND = block("candle_stand", CandleStand::new);
    static final DeferredBlock<Tablet> TABLET = block("memorial_tablet", Tablet::new);
    static final Supplier<BlockEntityType<Socket>> SOCKET = ENTITIES.register("candle_stand", () ->
            BlockEntityType.Builder.of(Socket::new, STAND.get()).build(null));
    static void register() {}

    private static final VoxelShape BASE = box(3,0,3,13,9,13);
    private static final VoxelShape LOWER = box(3,0,3,13,7,13);
    private static final VoxelShape FULL = Shapes.or(BASE, box(6,9,6,10,15,10));
    private static final VoxelShape LOWER_FULL = Shapes.or(LOWER, box(6,7,6,10,13,10));

    CandleStand() {
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).strength(2)
                .lightLevel(s -> s.getValue(STAGE) == LIT ? AbstractCandleBlock.LIGHT_PER_CANDLE : 0), Direction.DOWN);
        registerDefaultState(defaultBlockState().setValue(TABLE, false).setValue(STAGE, EMPTY));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACE, TABLE, STAGE); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Socket(pos, state); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext ctx) {
        boolean empty = s.getValue(STAGE) == EMPTY;
        return s.getValue(TABLE) ? (empty ? LOWER : LOWER_FULL) : (empty ? BASE : FULL);
    }
    @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext ctx) {
        return s.getValue(TABLE) ? LOWER : BASE;
    }
    private static boolean igniter(ItemStack held) {
        return held.is(Items.FLINT_AND_STEEL) || held.is(Items.FIRE_CHARGE);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level world, BlockPos pos,
                                                         Player player, InteractionHand hand, BlockHitResult hit) {
        int stage = state.getValue(STAGE);
        boolean insert = held.is(Rites.CANDLE.get().asItem());
        boolean light = igniter(held);
        boolean take = held.isEmpty() && hand == InteractionHand.MAIN_HAND;
        if (take) {
            var other = player.getOffhandItem();
            if (stage == EMPTY && other.is(Rites.CANDLE.get().asItem()) || stage == READY && igniter(other))
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!insert && !light && !take) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!permitted(state, world, pos, player, hit, held) || !(world.getBlockEntity(pos) instanceof Socket socket)
                || insert && stage != EMPTY || light && stage != READY || take && stage == EMPTY)
            return ItemInteractionResult.CONSUME_PARTIAL;
        if (world instanceof ServerLevel server) {
            if (socket.candle.isEmpty() != (stage == EMPTY)) return ItemInteractionResult.CONSUME_PARTIAL;
            int next = insert ? READY : light ? LIT : stage == LIT ? READY : EMPTY;
            if (!server.setBlock(pos, state.setValue(STAGE, next), UPDATE_CLIENTS)) return ItemInteractionResult.CONSUME_PARTIAL;
            SoundEvent sound;
            if (insert) {
                socket.candle = held.copyWithCount(1);
                held.consume(1, player);
                sound = SoundEvents.CANDLE_PLACE;
            } else if (light) {
                IncenseItem.useIgniter(held, player, hand);
                sound = SoundEvents.FLINTANDSTEEL_USE;
            } else if (stage == LIT) {
                server.sendParticles(ParticleTypes.SMOKE, pos.getX()+.5, wick(pos,state), pos.getZ()+.5, 4, .02,.04,.02,.01);
                sound = SoundEvents.CANDLE_EXTINGUISH;
            } else {
                player.getInventory().placeItemBackInInventory(socket.remove());
                sound = SoundEvents.CANDLE_BREAK;
            }
            socket.setChanged();
            server.playSound(null, pos, sound, SoundSource.BLOCKS, .8f, 1);
            server.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return ItemInteractionResult.sidedSuccess(world.isClientSide);
    }
    private static double wick(BlockPos pos, BlockState state) {
        return pos.getY() + (state.getValue(TABLE) ? 13 : 15) / 16.0;
    }
    @Override public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) != LIT) return;
        double x = pos.getX()+.5, y = wick(pos,state), z = pos.getZ()+.5;
        world.addParticle(ParticleTypes.SMALL_FLAME, x,y,z, 0,0,0);
        if (random.nextInt(4) == 0) world.addParticle(ParticleTypes.SMOKE, x,y,z, 0,.01,0);
    }
    @Override protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && world instanceof ServerLevel && world.getBlockEntity(pos) instanceof Socket socket)
            popResource(world, pos, socket.remove());
        super.onRemove(state, world, pos, next, moving);
    }
    static final class Socket extends BlockEntity {
        private ItemStack candle = ItemStack.EMPTY;
        Socket(BlockPos pos, BlockState state) { super(SOCKET.get(), pos, state); }
        private ItemStack remove() {
            var item = candle;
            candle = ItemStack.EMPTY;
            return item;
        }
        @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (!candle.isEmpty()) tag.put("Candle", candle.save(registries));
        }
        @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            var item = ItemStack.parseOptional(registries, tag.getCompound("Candle"));
            candle = item.is(Rites.CANDLE.get().asItem()) ? item.copyWithCount(1) : ItemStack.EMPTY;
        }
        @Override public void onLoad() {
            super.onLoad();
            if (!(level instanceof ServerLevel server)) return;
            var s = getBlockState();
            int stage = s.getValue(STAGE);
            if (candle.isEmpty() != (stage == EMPTY))
                server.setBlock(worldPosition, s.setValue(STAGE, candle.isEmpty() ? EMPTY : READY), UPDATE_CLIENTS);
        }
    }

    /** The craftable wooden tablet is separate from the Zhongyuan reward. */
    static final class Tablet extends GardenDecor {
        private static final VoxelShape BASE = box(2,0,4,14,3,12);
        private static final VoxelShape SIDE = box(4,0,2,12,3,14);
        private static final VoxelShape[] SHAPES = {
                Shapes.or(BASE, box(4,3,6,12,16,10)), Shapes.or(SIDE, box(6,3,4,10,16,12)),
                Shapes.or(box(2,0,4,14,1,12), box(4,1,6,12,14,10)),
                Shapes.or(box(4,0,2,12,1,14), box(6,1,4,10,14,12))};
        Tablet() {
            super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS), Direction.DOWN);
            registerDefaultState(defaultBlockState().setValue(TABLE, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACE, TABLE); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext ctx) {
            return SHAPES[(s.getValue(TABLE) ? 2 : 0) + (s.getValue(FACE).getAxis()==Direction.Axis.X ? 1 : 0)];
        }
    }
}
