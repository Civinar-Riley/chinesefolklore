package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.msg;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import org.joml.Vector3f;

@EventBusSubscriber(modid=ID)
public final class RitualWeapons {
    static final DeferredItem<Blade> PEACH=ITEMS.register("peach_sword",()->new Blade(Material.PEACH));
    static final DeferredItem<Blade> COINS=ITEMS.register("coin_sword",()->new Blade(Material.COINS));
    static final DeferredItem<Mirror> MIRROR=ITEMS.register("bagua_mirror",Mirror::new);
    static final DeferredItem<Item> GOLD_THREAD=ITEMS.registerSimpleItem("gold_thread");
    private static final Supplier<SoundEvent> RING=cue("coin_wave"), WOOD=cue("peach_strike");
    private static final DustParticleOptions LIGHT=new DustParticleOptions(new Vector3f(1,.79f,.31f),.86f);
    private static Supplier<SoundEvent> cue(String key) {
        return EscortBell.SOUNDS.register(key,()->SoundEvent.createVariableRangeEvent(id(key)));
    }
    static void register() { WallMirror.register(); }
    static boolean blessed(ItemStack stack) { return stack.getOrDefault(Rites.BLESSED.get(),false); }
    static boolean tempered(ItemStack s) { return s.is(PEACH.get()) && s.getMaxDamage()==500 && blessed(s); }
    static void strengthen(ItemStack s) {
        if (!s.is(PEACH.get()) || !blessed(s) || s.getMaxDamage()!=250) return;
        int damage=s.getDamageValue();
        s.set(DataComponents.MAX_DAMAGE,500);
        s.setDamageValue(damage*2);
    }
    private static void tooltip(ItemStack s,List<Component> lines) {
        if (blessed(s)) lines.add(msg(tempered(s)?"tempered":"blessed").copy().withStyle(ChatFormatting.GOLD));
        lines.add(msg(!blessed(s)?"tool_altar":s.is(MIRROR.get())?"mirror_hint":s.is(COINS.get())?"wave_hint":"peach_hint"));
    }
    enum Material implements Tier {
        PEACH(250,15), COINS(300,12), SABER(768,18), WHISK(200,15);
        private final int uses,enchant;
        Material(int uses,int enchant) { this.uses=uses; this.enchant=enchant; }
        public int getUses() { return uses; }
        public int getEnchantmentValue() { return enchant; }
        public float getSpeed() { return 5; }
        public float getAttackDamageBonus() { return 0; }
        public TagKey<Block> getIncorrectBlocksForDrops() { return Tiers.IRON.getIncorrectBlocksForDrops(); }
        public Ingredient getRepairIngredient() { return Ingredient.of(this==WHISK ? Items.WHITE_WOOL : this==SABER ? Items.IRON_INGOT : this==PEACH ? PLANKS.get().asItem() : Fuzhou.COIN.get()); }
    }
    static boolean corpse(Entity target) { return target instanceof CorpseKing || Sealing.zombie(target); }
    static float bonus(ItemStack s,Entity target) {
        if (s.is(PEACH.get())) {
            if (corpse(target)) return tempered(s)?8:blessed(s)?6:2;
            if (blessed(s) && target instanceof WanderingGhost) return 2;
        }
        if (s.is(COINS.get()) && blessed(s)) {
            if (corpse(target)) return 4;
            if (target instanceof WanderingGhost) return 6;
        }
        return 0;
    }
    static final class Blade extends SwordItem {
        Blade(Material tier) {
            super(tier,new Properties().attributes(createAttributes(tier,tier==Material.PEACH?4:5,tier==Material.PEACH?-2.2f:-2.4f)));
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flag) { tooltip(s,lines); }
        @Override public float getAttackDamageBonus(Entity target,float damage,DamageSource source) {
            return source.getEntity() instanceof LivingEntity attacker?bonus(attacker.getMainHandItem(),target):0;
        }
        @Override public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T user, java.util.function.Consumer<Item> onBroken) {
            return amount > 0 && user instanceof Player player && Garments.conserve(player) ? 0 : amount;
        }
        @Override public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker) {
            if (stack.is(PEACH.get()) && corpse(target)) attacker.playSound(WOOD.get(),.75f,1);
            return super.hurtEnemy(stack,target,attacker);
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand) {
            var s=p.getItemInHand(hand);
            if (this!=COINS.get() || !blessed(s) || p.isSpectator()) return InteractionResultHolder.pass(s);
            if (hand==InteractionHand.MAIN_HAND && p.isShiftKeyDown() && readyMirror(p.getOffhandItem()))
                return InteractionResultHolder.pass(s);
            if (p.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(s);
            if (level instanceof ServerLevel w && !wave(w,p,hand)) {
                p.displayClientMessage(msg("wave_miss"),true);
                return InteractionResultHolder.fail(s);
            }
            return InteractionResultHolder.sidedSuccess(s,level.isClientSide);
        }
    }
    static boolean lockable(Player p,Mob mob) {
        return Charm.valid(p,mob) && !(mob instanceof CorpseKing k && k.bound()) &&
                (corpse(mob) || mob instanceof WanderingGhost ghost && ghost.revealed())
                && p.distanceToSqr(mob)<=100 && p.hasLineOfSight(mob);
    }
    static boolean wave(ServerLevel w,Player p,InteractionHand hand) {
        var s=p.getItemInHand(hand);
        if (!s.is(COINS.get()) || !blessed(s) || p.getCooldowns().isOnCooldown(COINS.get()) || p.isSpectator()) return false;
        var target=w.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(10),m->lockable(p,m)).stream()
                .min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
        if (target==null || !target.hurt(w.damageSources().indirectMagic(p,p),8)) return false;
        target.knockback(.5,p.getX()-target.getX(),p.getZ()-target.getZ());
        Vec3 from=p.getEyePosition().add(0,-.32,0),to=target.getBoundingBox().getCenter();
        int steps=(int)(from.distanceTo(to)*3)+1;
        for (int i=0;i<=steps;i++) {
            Vec3 at=from.lerp(to,i/(double)steps);
            w.sendParticles(LIGHT,at.x,at.y,at.z,1,0,0,0,0);
        }
        w.sendParticles(new ItemParticleOption(ParticleTypes.ITEM,new ItemStack(Fuzhou.COIN.get())),to.x,to.y,to.z,6,.22,.22,.22,.06);
        w.playSound(null,p.blockPosition(),RING.get(),SoundSource.PLAYERS,.82f,1);
        p.getCooldowns().addCooldown(COINS.get(),240); EscortBell.spend(p,hand); return true;
    }
    static boolean readyMirror(ItemStack s) { return s.is(MIRROR.get()) && blessed(s); }
    static boolean cone(Vec3 direction,Vec3 delta,double radius) {
        double dot=direction.dot(delta);
        return dot>=0 && delta.lengthSqr()<=radius*radius && dot*dot*2+1e-6>=delta.lengthSqr();
    }
    static void illuminate(Player p,LivingEntity target) {
        if (target instanceof WanderingGhost ghost && !ghost.reveal(p,300))return;
        if (target instanceof PaperDoll doll) doll.unmask();
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING,300,0,false,false,true),p);
        if (target instanceof CorpseKing k) k.interrupt(p);
        else if (Sealing.zombie(target) && !Sealing.protectedTarget(target)) {
            target.knockback(.92,p.getX()-target.getX(),p.getZ()-target.getZ());
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,60,0),p);
        }
    }
    static boolean flash(ServerLevel w,Player p,InteractionHand hand) {
        if (!readyMirror(p.getItemInHand(hand)) || p.getCooldowns().isOnCooldown(MIRROR.get()) || p.isSpectator()) return false;
        for (var mob:w.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(5),m->m!=p && m.isAlive() && !m.isSpectator())) {
            if (!cone(p.getLookAngle(),mob.position().subtract(p.position()),5) || !p.hasLineOfSight(mob)) continue;
            illuminate(p,mob);
        }
        var axis=p.getLookAngle(); var side=axis.cross(new Vec3(0,1,0)).normalize();
        for (int i=-8;i<=8;i++) {
            double angle=i*Math.PI/32;
            var v=p.getEyePosition().add(axis.scale(1.75*Math.cos(angle))).add(side.scale(1.75*Math.sin(angle)));
            w.sendParticles(LIGHT,v.x,v.y-.24,v.z,1,0,0,0,0);
        }
        w.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.95f,1.33f);
        p.getCooldowns().addCooldown(MIRROR.get(),200); EscortBell.spend(p,hand); return true;
    }
    static final class Mirror extends BlockItem {
        Mirror() { super(WallMirror.BLOCK.get(),new Properties().durability(120)); }
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flag) { tooltip(s,lines); }
        @Override public boolean isValidRepairItem(ItemStack s,ItemStack repair) { return repair.is(Items.COPPER_INGOT); }
        @Override public String getDescriptionId() { return getOrCreateDescriptionId(); }
        @Override public InteractionResult useOn(UseOnContext ctx) {
            if (!ctx.isSecondaryUseActive() || !ctx.getClickedFace().getAxis().isHorizontal()) return InteractionResult.PASS;
            return super.useOn(ctx);
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand) {
            var s=p.getItemInHand(hand);
            if (!readyMirror(s) || p.isSpectator()) return InteractionResultHolder.pass(s);
            if (hand==InteractionHand.OFF_HAND && !p.isShiftKeyDown() && p.getMainHandItem().is(COINS.get())
                    && blessed(p.getMainHandItem())) return InteractionResultHolder.fail(s);
            if (level instanceof ServerLevel w && !flash(w,p,hand)) return InteractionResultHolder.fail(s);
            return InteractionResultHolder.sidedSuccess(s,level.isClientSide);
        }
    }
    @SubscribeEvent public static void reflect(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player p) || event.getNewDamage()<=0 || !(p.level() instanceof ServerLevel)
                || !event.getSource().is(DamageTypes.MOB_ATTACK) && !event.getSource().is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || !(event.getSource().getDirectEntity() instanceof Mob m) || !corpse(m)
                || !readyMirror(p.getMainHandItem()) && !readyMirror(p.getOffhandItem())
                || m instanceof CorpseKing k && k.move()!=CorpseKing.Move.PUNCH || p.getRandom().nextInt(4)!=0) return;
        m.hurt(p.damageSources().thorns(p),2);
        m.knockback(.75,p.getX()-m.getX(),p.getZ()-m.getZ());
    }
}
