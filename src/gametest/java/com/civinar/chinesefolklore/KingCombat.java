package com.civinar.chinesefolklore;

import static net.minecraft.world.InteractionHand.*;
import java.util.EnumSet;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;

/** Script only the fighter. No boss relocation, pose, health, AI or timing overrides. */
final class KingCombat {
    private static CorpseKing king;
    private static long lastTick,lastSwing;
    private static int stages,hits,blocks;
    private static volatile boolean done;
    private static volatile RuntimeException failure;
    private static final EnumSet<CorpseKing.Move> seen=EnumSet.noneOf(CorpseKing.Move.class);
    private static void check(boolean ok,String why) { if (!ok) throw new IllegalStateException(why); }
    static void tick(Minecraft mc,BlockPos site,int n) {
        if (failure!=null) throw failure;
        if (done) {mc.stop();return;}
        if (n==142) mc.options.hideGui=false;
        var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();
        server.execute(()->{
            if (failure!=null) return;
            try { step(server.getPlayerList().getPlayer(uuid),site,n); }
            catch (RuntimeException error) { failure=error; }
        });
    }
    private static void step(ServerPlayer p,BlockPos site,int n) {
        if (done) return;
        var w=p.serverLevel();var book=KingTrials.get(w);long now=w.getGameTime();
        if (n==142) {
            check(book.calls.containsKey(site) && !p.isCreative(),"expected real countdown in survival");
            var blade=new ItemStack(RitualWeapons.PEACH.get());blade.set(Rites.BLESSED.get(),true);p.setItemInHand(MAIN_HAND,blade);
            var mirror=new ItemStack(RitualWeapons.MIRROR.get());mirror.set(Rites.BLESSED.get(),true);p.setItemInHand(OFF_HAND,mirror);
            p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.NETHERITE_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Items.NETHERITE_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET,new ItemStack(Items.NETHERITE_BOOTS));
            var enchants=w.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
            for (var armor:p.getArmorSlots()) armor.enchant(enchants.getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.PROTECTION),4);
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,1800,1));
            p.addEffect(new MobEffectInstance(Charm.SHELTER,900));
            check(Commission.KING.accept(p),"accept");
        }
        if (lastTick==now) return;lastTick=now;
        if (king==null) {
            if (book.calls.containsKey(site)) return;
            var f=book.at(site);check(f!=null,"awakening failed");king=(CorpseKing)w.getEntity(f.king);
            check(king!=null && king.getHealth()==300 && !king.isNoAi(),"unexpected boss state");
        }
        check(p.isAlive() && !p.isCreative() && !p.isSpectator(),"fighter died");
        if (king.isDeadOrDying()) {
            check(stages==14 && blocks>=1 && hits>=20 && book.at(site)==null && book.cleared.containsKey(site)
                    && Commission.KING.claim(p) && !Commission.KING.claim(p),"battle payout or progression");
            System.out.println("FOLKLORE_KING_COMBAT_OK moves="+seen+" hits="+hits+" interrupts="+blocks+" health="+p.getHealth()
                    +" bladeWear="+p.getMainHandItem().getDamageValue()+" ticks="+king.tickCount);done=true;return;
        }
        var move=king.move();stages|=1<<king.phase();
        if (seen.add(move) || n%100==0) System.out.println("FOLKLORE_COMBAT move="+move+" phase="+king.phase()+" hp="+king.getHealth()+" distance="+p.distanceTo(king)+" fighter="+p.getHealth());
        check(n<1700,"combat timed out");
        if (!p.hasLineOfSight(king)) return;
        if (move.interruptible() && p.distanceToSqr(king)<25 && !p.getCooldowns().isOnCooldown(RitualWeapons.MIRROR.get())) {
            p.lookAt(Anchor.EYES,king.getBoundingBox().getCenter());
            if (RitualWeapons.MIRROR.get().use(w,p,OFF_HAND).getResult().consumesAction() && king.restrained()) blocks++;
        }
        if (now-lastSwing>=13 && p.canInteractWithEntity(king,0) && p.getAttackStrengthScale(.5f)>=.99f) {
            lastSwing=now;p.lookAt(Anchor.EYES,king.getBoundingBox().getCenter());float before=king.getHealth();
            p.attack(king);p.swing(MAIN_HAND);if (king.getHealth()<before) hits++;
            if (hits==1) check(Math.abs(before-king.getHealth()-7.333333f)<.002,"unexpected armored sword damage");
            if (hits==1) System.out.println("FOLKLORE_BLADE base="+p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                    +" bonus="+RitualWeapons.bonus(p.getMainHandItem(),king)+" actual="+(before-king.getHealth())+" armor="+king.getArmorValue());
        }
    }
}
