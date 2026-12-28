package com.civinar.chinesefolklore;

import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

final class Talisman extends Item {
    final boolean explosive;
    Talisman(boolean explosive) { super(new Properties().stacksTo(16)); this.explosive = explosive; }
    @Override public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.isSecondaryUseActive()) {
            if (!ctx.getLevel().isClientSide && ctx.getPlayer() != null) ctx.getPlayer().displayClientMessage(Fuzhou.msg("no_post"), true);
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!world.isClientSide && !player.isSpectator()) {
            var shot = new TalismanFlight(world, player, stack);
            shot.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, .43f, .25f);
            if (!world.addFreshEntity(shot)) return InteractionResultHolder.fail(stack);
            stack.consume(1, player);
            world.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, .45f, 1.2f);
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
    }
}
