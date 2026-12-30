package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.msg;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredItem;
import org.joml.Vector3f;

final class Revelation extends Item {
    static final TagKey<EntityType<?>> SPIRITS=TagKey.create(Registries.ENTITY_TYPE,id("revealable"));
    static final DeferredItem<Revelation> TOME=ITEMS.register("revelation_tome",()->new Revelation(true));
    static final DeferredItem<Revelation> CHARM=ITEMS.register("revelation_talisman",()->new Revelation(false));
    final boolean book;
    Revelation(boolean book) { super(new Properties().stacksTo(book?1:16)); this.book=book; }
    static void register() {}
    static boolean known(Player p) { return Handbook.knowledge(p).getBoolean("revelation"); }
    @Override public InteractionResultHolder<ItemStack> use(Level world,Player p,InteractionHand hand) {
        var stack=p.getItemInHand(hand);
        if (p.isSpectator()) return InteractionResultHolder.pass(stack);
        if (world instanceof ServerLevel w) {
            if (book) {
                if (known(p)) { p.displayClientMessage(msg("reveal_known"),true); return InteractionResultHolder.fail(stack); }
                Handbook.knowledge(p).putBoolean("revelation",true);
                p.displayClientMessage(msg("reveal_read"),true);
            } else {
                if (p.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
                var targets=w.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(12),m->m.isAlive() && p.distanceToSqr(m)<=144
                        && (m.getType().is(SPIRITS) || Sealing.zombie(m) && m.isInvisible())
                        && (!(m instanceof WanderingGhost g) || !g.festivalBound() || GhostFestival.allowed(g,p)));
                if (targets.isEmpty()) { p.displayClientMessage(msg("no_spirit"),true); return InteractionResultHolder.fail(stack); }
                for (var m:targets) {
                    if (m instanceof WanderingGhost ghost) ghost.reveal(p,400);
                    else {
                        if (m instanceof PaperDoll doll) doll.unmask();
                        m.addEffect(new MobEffectInstance(MobEffects.GLOWING,400,0,false,false,true));
                    }
                }
                var gold=new DustParticleOptions(new Vector3f(1,.86f,.35f),1.15f);
                for (int i=0;i<48;i++) {
                    double a=Math.PI*i/24;
                    w.sendParticles(gold,p.getX()+2*Math.cos(a),p.getY()+.22,p.getZ()+2*Math.sin(a),1,0,.05,0,0);
                }
                p.getCooldowns().addCooldown(this,200);
            }
            stack.consume(1,p);
        }
        return InteractionResultHolder.sidedSuccess(stack,world.isClientSide);
    }
}
