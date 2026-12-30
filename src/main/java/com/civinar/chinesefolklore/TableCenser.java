package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** One decorative stick, independent of ritual inventories and incense auras. */
final class TableCenser extends GardenDecor implements EntityBlock {
    static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
    static final int EMPTY = 0, READY = 1, LIT = 2, ASHES = 3;
    private static final VoxelShape[] BASE = {box(2,0,3,14,7,13), box(3,0,2,13,7,14),
            box(2,0,3,14,5,13), box(3,0,2,13,5,14)};
    private static final VoxelShape[] STICK = {Shapes.or(BASE[0], box(7,7,7,9,15,9)), Shapes.or(BASE[1], box(7,7,7,9,15,9)),
            Shapes.or(BASE[2], box(7,5,7,9,13,9)), Shapes.or(BASE[3], box(7,5,7,9,13,9))};
    private static int shapeIndex(BlockState state) {
        return (state.getValue(TABLE) ? 2 : 0) + (state.getValue(FACE).getAxis() == Direction.Axis.X ? 1 : 0);
    }

    TableCenser() {
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).strength(2), Direction.DOWN);
        registerDefaultState(defaultBlockState().setValue(TABLE, false).setValue(STAGE, EMPTY));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACE, TABLE, STAGE); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Contents(pos, state); }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return BASE[shapeIndex(state)];
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        int stage = state.getValue(STAGE);
        return (stage == READY || stage == LIT ? STICK : BASE)[shapeIndex(state)];
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level world, BlockPos pos,
                                                         Player player, InteractionHand hand, BlockHitResult hit) {
        boolean insert = held.is(INCENSE.get().asItem());
        boolean spark = held.is(Items.FLINT_AND_STEEL);
        boolean take = held.isEmpty() && hand == InteractionHand.MAIN_HAND;
        // Minecraft tries the main hand first. Let a useful offhand action reach the second click.
        if (take) {
            var offhand = player.getOffhandItem();
            int stage = state.getValue(STAGE);
            if (stage == EMPTY && offhand.is(INCENSE.get().asItem())
                    || stage == READY && (offhand.is(Items.FLINT_AND_STEEL) || offhand.is(IncenseItem.LIT.get())))
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!take && !insert && !spark && !held.is(IncenseItem.LIT.get()))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // Do not fall through to placing incense or lighting a neighbouring block on a rejected click.
        if (!permitted(state, world, pos, player, hit, held) || !(world.getBlockEntity(pos) instanceof Contents contents))
            return ItemInteractionResult.CONSUME_PARTIAL;
        if (world instanceof ServerLevel server) {
            contents.settle(server);
            SoundEvent sound;
            if (insert && contents.stage() == EMPTY) {
                contents.stored = held.copyWithCount(1);
                held.consume(1, player);
                sound = SoundEvents.SAND_PLACE;
            } else if (take && !contents.stored.isEmpty()) {
                var item = contents.stored;
                contents.stored = ItemStack.EMPTY;
                player.getInventory().placeItemBackInInventory(item);
                sound = SoundEvents.SAND_BREAK;
            } else if ((spark || IncenseItem.active(held, world)) && contents.stage() == READY) {
                contents.stored = ItemStack.EMPTY;
                contents.expires = world.getGameTime() + IncenseEntity.LIFETIME;
                world.scheduleTick(pos, this, IncenseEntity.LIFETIME);
                if (spark) IncenseItem.useIgniter(held, player, hand);
                sound = SoundEvents.FLINTANDSTEEL_USE;
            } else return ItemInteractionResult.CONSUME_PARTIAL;
            contents.sync();
            world.playSound(null, pos, sound, SoundSource.BLOCKS, .7f, 1.1f);
            world.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return ItemInteractionResult.sidedSuccess(world.isClientSide);
    }
    @Override protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && world instanceof ServerLevel server && world.getBlockEntity(pos) instanceof Contents contents) {
            contents.settle(server);
            var item = contents.stored;
            contents.stored = ItemStack.EMPTY;
            popResource(world, pos, item);
        }
        super.onRemove(state, world, pos, next, moving);
    }
    @Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (world.getBlockEntity(pos) instanceof Contents contents) contents.refresh(world);
    }
    @Override public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) == LIT && random.nextInt(12) == 0)
            world.addParticle(ParticleTypes.SMOKE, pos.getX()+.5, pos.getY()+(state.getValue(TABLE) ? .83 : .96), pos.getZ()+.5, 0, .012, 0);
    }

    static final class Contents extends BlockEntity {
        private ItemStack stored = ItemStack.EMPTY;
        private long expires;
        Contents(BlockPos pos, BlockState state) { super(INCENSE_HOLDER.get(), pos, state); }
        private int stage() {
            if (expires > 0) return LIT;
            if (stored.isEmpty()) return EMPTY;
            return stored.is(ASH.get()) ? ASHES : READY;
        }
        private void settle(ServerLevel world) {
            if (expires > 0 && expires <= world.getGameTime()) {
                expires = 0;
                stored = new ItemStack(ASH.get());
            }
        }
        private void sync() {
            setChanged();
            var state = getBlockState();
            if (state.getValue(STAGE) != stage()) level.setBlock(worldPosition, state.setValue(STAGE, stage()), Block.UPDATE_CLIENTS);
        }
        private void refresh(ServerLevel world) {
            settle(world);
            if (getBlockState().getValue(STAGE) != stage()) sync();
            if (expires > 0) world.scheduleTick(worldPosition, getBlockState().getBlock(),
                    (int) Math.clamp(expires - world.getGameTime(), 1, IncenseEntity.LIFETIME));
        }
        @Override public void onLoad() {
            super.onLoad();
            if (level instanceof ServerLevel world) refresh(world);
        }
        @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Version", 1);
            if (expires > 0) tag.putLong("Expires", expires);
            else if (!stored.isEmpty()) tag.put("Stored", stored.save(registries));
        }
        @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            expires = Math.max(0, tag.getLong("Expires"));
            var item = ItemStack.parseOptional(registries, tag.getCompound("Stored"));
            stored = expires == 0 && (item.is(INCENSE.get().asItem()) || item.is(ASH.get())) ? item.copyWithCount(1) : ItemStack.EMPTY;
        }
    }
}
