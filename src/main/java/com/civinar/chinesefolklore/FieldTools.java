package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredItem;

/** Direct-use tools; neither needs consecration or a continuously running search. */
final class FieldTools {
    static final DeferredItem<Whisk> WHISK=ITEMS.register("taoist_whisk",Whisk::new);
    static Component label(String key,Object... args) {return Component.translatable("field_tools."+ID+"."+key,args);}
    static void register() {}
    static boolean cone(Vec3 look,Vec3 delta) {
        double dot=look.dot(delta),distance=delta.lengthSqr();
        return distance<=16.000001 && dot>=0 && dot*dot*4+1e-6>=distance;
    }
    static boolean repels(Player p,LivingEntity target) {
        return target.getType().is(Prayer.SPIRITS) && !(target instanceof CorpseKing)
                && Charm.valid(p,target) && (!(target instanceof WanderingGhost ghost) || !ghost.festivalBound() || GhostFestival.allowed(ghost,p));
    }
    static boolean useWhisk(ServerLevel w,Player p,InteractionHand hand) {
        if(!p.isAlive() || p.isSpectator() || !p.getItemInHand(hand).is(WHISK.get())
                || p.getCooldowns().isOnCooldown(WHISK.get()))return false;
        boolean cleanse=p.isShiftKeyDown();
        if(cleanse && !MalignEffects.cleanse(p)) {p.displayClientMessage(label("cleanse_empty"),true);return false;}
        if(!cleanse) {
            for(var target:w.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(4),t->repels(p,t))) {
                var delta=target.position().subtract(p.position());
                if(!cone(p.getLookAngle(),delta) || !p.hasLineOfSight(target))continue;
                // Normal collision resolves this impulse; it never teleports through a wall.
                target.knockback(.58,-delta.x,-delta.z);
                target.hurtMarked=true;
            }
        }
        for(int i=-6;i<=6;i++) {
            var axis=p.getLookAngle().yRot(i*(float)Math.PI/18);
            var at=p.getEyePosition().add(axis.scale(cleanse?.7:2.2));
            w.sendParticles(ParticleTypes.END_ROD,at.x,at.y-.3,at.z,1,0,.04,0,.01);
        }
        w.playSound(null,p.blockPosition(),cleanse?SoundEvents.AMETHYST_BLOCK_CHIME:SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,.7f,cleanse?1.4f:.8f);
        p.getCooldowns().addCooldown(WHISK.get(),cleanse?300:120);
        p.getItemInHand(hand).hurtAndBreak(cleanse?2:1,p,LivingEntity.getSlotForHand(hand));
        if(cleanse)p.displayClientMessage(label("cleansed"),true);
        return true;
    }
    static final class Whisk extends SwordItem {
        Whisk() {super(RitualWeapons.Material.WHISK,new Properties().attributes(createAttributes(RitualWeapons.Material.WHISK,2,-2.2f)));}
        @Override public boolean isValidRepairItem(ItemStack s,ItemStack material) {return material.is(Items.WHITE_WOOL);}
        @Override public <T extends LivingEntity> int damageItem(ItemStack s,int amount,T user,java.util.function.Consumer<Item> broken) {
            return amount>0 && user instanceof Player p && Garments.conserve(p)?0:amount;
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flag) {
            lines.add(label("whisk_sweep"));lines.add(label("whisk_cleanse"));
        }
        @Override public InteractionResultHolder<ItemStack> use(Level w,Player p,InteractionHand hand) {
            var s=p.getItemInHand(hand);
            if(p.isSpectator() || p.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(s);
            if(w instanceof ServerLevel level && !useWhisk(level,p,hand))return InteractionResultHolder.fail(s);
            return InteractionResultHolder.sidedSuccess(s,w.isClientSide);
        }
    }
}
