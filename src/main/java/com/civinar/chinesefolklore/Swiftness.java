package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.*;
import org.joml.Vector3f;

final class Swiftness extends Item {
    static final DeferredHolder<MobEffect,MobEffect> WIND = IncenseAura.EFFECTS.register("swift_steps", () ->
            new MobEffect(MobEffectCategory.BENEFICIAL, 0x83e6d2) {}.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    id("swift_steps"), .30, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    static final DeferredItem<Swiftness> CHARM = ITEMS.register("swift_talisman", Swiftness::new);
    static final DeferredItem<Item> TOME = ITEMS.register("swift_tome", () -> new Item(new Properties().stacksTo(1)) {
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            var stack = p.getItemInHand(hand);
            if (p.isSpectator()) return InteractionResultHolder.pass(stack);
            if (!level.isClientSide) {
                if (known(p)) {
                    p.displayClientMessage(Fuzhou.msg("reveal_known"),true);
                    return InteractionResultHolder.fail(stack);
                }
                Handbook.knowledge(p).putBoolean("swift",true);
                p.displayClientMessage(Fuzhou.msg("swift_read"),true);
                stack.consume(1,p);
            }
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
    });
    static void register() {}
    static boolean known(Player p) { return Handbook.knowledge(p).getBoolean("swift"); }
    Swiftness() { super(new Properties().stacksTo(16)); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        var stack = p.getItemInHand(hand);
        return new InteractionResultHolder<>(interactLivingEntity(stack,p,p,hand), stack);
    }
    @Override public InteractionResult interactLivingEntity(ItemStack stack, Player p, LivingEntity entity, InteractionHand hand) {
        if (!(entity instanceof Player target)) return InteractionResult.PASS;
        if (!target.isAlive() || !p.isAlive() || p.isSpectator() || target.isSpectator() || p.getCooldowns().isOnCooldown(this))
            return InteractionResult.FAIL;
        if (p.level() instanceof ServerLevel w) {
            if (!target.addEffect(new MobEffectInstance(WIND,1200,0,false,false,true),p)) return InteractionResult.FAIL;
            stack.consume(1,p);
            p.getCooldowns().addCooldown(this,600);
            var gust = new DustParticleOptions(new Vector3f(.54f,.94f,.86f),1);
            for (int i=0; i<24; i++) {
                double a = Math.PI*i/8;
                w.sendParticles(gust,target.getX()+.45*Math.cos(a),target.getY()+.05+i*.02,
                        target.getZ()+.45*Math.sin(a),1,0,0,0,0);
            }
        }
        return InteractionResult.sidedSuccess(p.level().isClientSide);
    }
}
