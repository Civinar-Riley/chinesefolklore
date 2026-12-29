package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.msg;
import static com.civinar.chinesefolklore.Rites.*;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid=ID)
public final class EscortBell extends Item {
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT,ID);
    private static final Map<String,Supplier<SoundEvent>> tones = new HashMap<>();
    static {
        for (String key:List.of("march","halt","renew","dismiss","lost","warning"))
            tones.put(key,SOUNDS.register("bell_"+key,()->SoundEvent.createVariableRangeEvent(id("bell_"+key))));
    }
    EscortBell() { super(new Properties().durability(256)); }
    static void sound(Player p,String key) {
        p.level().playSound(null,p.blockPosition(),tones.get(key).get(),SoundSource.PLAYERS,.8f,1);
    }
    static boolean blessed(ItemStack s) { return s.is(BELL.get()) && s.getOrDefault(BLESSED.get(),false); }
    @Override public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        if (blessed(stack)) {
            lines.add(msg("blessed").copy().withStyle(ChatFormatting.GOLD));
            lines.add(msg("bell_hint"));
        } else lines.add(msg("unblessed"));
    }
    @Override public boolean isValidRepairItem(ItemStack tool, ItemStack repair) { return repair.is(Items.COPPER_INGOT); }
    static void spend(Player p, InteractionHand hand) {
        var tool = p.getItemInHand(hand);
        // The swords use damageItem for both ordinary strikes and their active skill.
        if (tool.getItem() instanceof RitualWeapons.Blade || !Garments.conserve(p))
            tool.hurtAndBreak(1,p,LivingEntity.getSlotForHand(hand));
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.EntityInteract e) {
        Player p=e.getEntity();
        if (!e.getItemStack().is(BELL.get()) || !(e.getTarget() instanceof Mob mob) || p.isSpectator()) return;
        if (!p.level().isClientSide) {
            var ledger=Escort.get(p.getServer());
            if (!blessed(e.getItemStack())) p.displayClientMessage(msg("unblessed"),true);
            else if (p.isShiftKeyDown()) {
                if (ledger.remove(p,mob,true)) sound(p,"halt");
                else p.displayClientMessage(msg("foreign"),true);
            } else if (ledger.add(p,mob,p.level().getGameTime())) {
                spend(p,e.getHand()); sound(p,"halt");
            } else p.displayClientMessage(msg(ledger.space(p)?"no_member":"full"),true);
        }
        e.setCanceled(true); e.setCancellationResult(InteractionResult.sidedSuccess(p.level().isClientSide));
    }
    @Override public InteractionResultHolder<ItemStack> use(Level world,Player p,InteractionHand hand) {
        var s=p.getItemInHand(hand);
        if (!blessed(s)) {
            if (!world.isClientSide) sound(p,"halt");
        } else p.startUsingItem(hand);
        return InteractionResultHolder.sidedSuccess(s,world.isClientSide);
    }
    @Override public int getUseDuration(ItemStack stack,LivingEntity user) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BLOCK; }
    @Override public void releaseUsing(ItemStack s,Level world,LivingEntity user,int left) {
        if (user instanceof Player p && !world.isClientSide && !p.isShiftKeyDown() && getUseDuration(s,p)-left<20)
            order(p,Escort.Order.TOGGLE);
    }
    @Override public void onUseTick(Level world,LivingEntity user,ItemStack s,int left) {
        if (!(user instanceof Player p) || world.isClientSide) return;
        if (getUseDuration(s,p)-left == (p.isShiftKeyDown()?39:19)) {
            order(p,p.isShiftKeyDown()?Escort.Order.DISMISS:Escort.Order.RENEW);
            p.stopUsingItem();
        }
    }
    static void order(Player p, Escort.Order order) {
        if (p.isSpectator() || !blessed(p.getUseItem())) return;
        var ledger=Escort.get(p.getServer());
        if (!ledger.command(p,order,p.level().getGameTime())) { p.displayClientMessage(msg("no_party"),true); return; }
        if (order==Escort.Order.RENEW) spend(p,p.getUsedItemHand());
        sound(p,switch (order) {
            case RENEW -> "renew";
            case DISMISS -> "dismiss";
            case TOGGLE -> ledger.parties.get(p.getUUID()).following ? "march" : "halt";
        });
    }
}
