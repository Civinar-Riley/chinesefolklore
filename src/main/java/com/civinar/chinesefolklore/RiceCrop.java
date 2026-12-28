package com.civinar.chinesefolklore;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

@EventBusSubscriber(modid = ChineseFolklore.ID)
public final class RiceCrop extends CropBlock {
    RiceCrop() { super(Properties.ofFullCopy(Blocks.WHEAT)); }
    @Override protected ItemLike getBaseSeedId() { return ChineseFolklore.RICE.get(); }

    static class Seed extends ItemNameBlockItem {
        Seed(Block crop, Item.Properties properties) { super(crop, properties); }

        @Override public InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level world, Player player, InteractionHand hand) {
            if (!player.canEat(false) && player.hasEffect(CorpsePoison.POISON)) {
                player.startUsingItem(hand);
                return InteractionResultHolder.consume(player.getItemInHand(hand));
            }
            return super.use(world, player, hand);
        }
        @Override public ItemStack finishUsingItem(ItemStack stack, net.minecraft.world.level.Level world, LivingEntity entity) {
            if (entity instanceof Player p && !world.isClientSide) CorpsePoison.relieve(p);
            return super.finishUsingItem(stack, world, entity);
        }
        @Override public InteractionResult place(BlockPlaceContext ctx) {
            BlockState soil = ctx.getLevel().getBlockState(ctx.getClickedPos().below());
            if (!soil.is(Blocks.FARMLAND) || soil.getValue(FarmBlock.MOISTURE) == 0) return InteractionResult.FAIL;
            return super.place(ctx);
        }

        @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            if (!(target instanceof CorpseKing) && !Sealing.zombie(target) || !target.isAlive()) return InteractionResult.PASS;
            if (!player.level().isClientSide && target.hurt(player.damageSources().playerAttack(player), 4)) {
                if (!(target instanceof CorpseKing)) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60));
                stack.consume(1, player);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
    }

    @SubscribeEvent public static void grassDrops(BlockDropsEvent event) {
        BlockState state = event.getState();
        if (!state.is(Blocks.SHORT_GRASS) && !state.is(Blocks.TALL_GRASS)) return;
        if (!(event.getBreaker() instanceof Player player) || player.isCreative()) return;
        BlockPos pos = event.getPos();
        ServerLevel level = (ServerLevel) event.getLevel();
        // Vanilla resolves both halves on a single break. Only the original, still paired half rolls.
        if (state.is(Blocks.TALL_GRASS)) {
            BlockPos other = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos.above();
            if (!level.getBlockState(other).is(Blocks.TALL_GRASS)) return;
        }
        if (level.random.nextFloat() < 0.03f) {
            event.getDrops().add(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(ChineseFolklore.RICE.get())));
        }
    }

    @SubscribeEvent public static void trades(VillagerTradesEvent event) {
        if (event.getType() == VillagerProfession.FARMER) event.getTrades().get(1).add((trader, random) ->
                new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(ChineseFolklore.RICE.get(), 6), 16, 2, 0.05f));
    }
}
