package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.msg;
import com.google.common.collect.*;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import top.theillusivec4.curios.api.*;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/** One functional slot. Cooldowns belong to the player, including across death and reconnects. */
@EventBusSubscriber(modid=ID)
public final class Ornament extends Item implements ICurioItem {
    static final String SLOT="folklore_ornament";
    static final int COOLDOWN=20*60*20;
    private static final String UNTIL="heartMirrorUntil";
    static final DeferredItem<Ornament> PEACE=ornament("peace_jade"), LUCK=ornament("fortune_jade"),
            WARD=ornament("warding_jade"), MIRROR=ornament("heart_mirror");
    static final List<DeferredItem<Ornament>> ALL=List.of(PEACE,LUCK,WARD,MIRROR);
    private static DeferredItem<Ornament> ornament(String key) { return ITEMS.register(key,()->new Ornament(key)); }
    private final String label;
    private Ornament(String key) { super(new Properties().stacksTo(1));label=key; }
    @Override public boolean isEnchantable(ItemStack stack) { return false; }
    @Override public boolean canEquip(SlotContext slot,ItemStack stack) { return SLOT.equals(slot.identifier()) && slot.index()==0; }
    @Override public Multimap<Holder<Attribute>,AttributeModifier> getAttributeModifiers(SlotContext slot,ResourceLocation key,ItemStack stack) {
        if (this!=PEACE.get() || !canEquip(slot,stack) || slot.cosmetic()) return ImmutableMultimap.of();
        return ImmutableMultimap.of(Attributes.MAX_HEALTH,new AttributeModifier(id("peace_jade"),2,AttributeModifier.Operation.ADD_VALUE));
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag) {
        lines.add(msg(label+"_hint").copy().withStyle(ChatFormatting.AQUA));
        if (this==MIRROR.get()) lines.add(msg("heart_mirror_life").copy().withStyle(ChatFormatting.GOLD));
    }
    static ItemStack worn(Player p) {
        var slot=CuriosApi.getCuriosInventory(p).flatMap(inv->inv.getStacksHandler(SLOT)).orElse(null);
        return slot==null || slot.getSlots()==0 || !slot.getActiveStates().get(0)?ItemStack.EMPTY:slot.getStacks().getStackInSlot(0);
    }
    static int reduction(ItemStack worn,Entity source) {
        if (source==null || worn.isEmpty()) return 0;
        if (worn.is(MIRROR.get()) && source.getType().is(Prayer.SPIRITS)) return 15;
        return worn.is(WARD.get()) && Sealing.zombie(source)?10:0;
    }
    static boolean lucky(LivingEntity victim,int roll) {
        return victim instanceof Enemy && !victim.getPersistentData().getBoolean(Escort.SUMMON) && roll<15;
    }
    @SubscribeEvent public static void loot(LivingDropsEvent event) {
        var victim=event.getEntity();
        if (!(victim.level() instanceof ServerLevel w) || !(event.getSource().getEntity() instanceof Player p)
                || !w.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT) || !worn(p).is(LUCK.get()) || !lucky(victim,w.random.nextInt(100))) return;
        var coin=new ItemEntity(w,victim.getX(),victim.getY(),victim.getZ(),new ItemStack(Fuzhou.COIN.get()));
        coin.setDefaultPickUpDelay();event.getDrops().add(coin);
    }
    static long until(Player p) {
        return p.level().isClientSide?p.getPersistentData().getLong(ID+"."+UNTIL):Handbook.knowledge(p).getLong(UNTIL);
    }
    static int seconds(Player p) { return (int)Math.clamp((until(p)-p.level().getGameTime()+19)/20,0,COOLDOWN/20); }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void rescue(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player p) || !(p.level() instanceof ServerLevel world) || !p.isAlive()
                || event.getNewDamage()<p.getHealth()+p.getAbsorptionAmount() || event.getSource().is(DamageTypes.GENERIC_KILL)
                || !worn(p).is(MIRROR.get()) || until(p)>world.getGameTime()) return;
        // Player absorption is subtracted after this event. Don't consume the rescue on a survivable hit.
        Handbook.knowledge(p).putLong(UNTIL,world.getGameTime()+COOLDOWN);
        if (p.getHealth()<1) p.setHealth(1);
        event.setNewDamage(p.getHealth()-1+p.getAbsorptionAmount());
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,60,2,false,true,true));
        p.displayClientMessage(msg("heart_rescue"),true);sync(p);
        world.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,1.4f,.75f);
        world.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,p.getX(),p.getY()+1,p.getZ(),15,.3,.4,.3,.08);
    }
    record Timer(long until) implements CustomPacketPayload {
        static final Type<Timer> TYPE=new Type<>(id("heart_timer"));
        @Override public Type<Timer> type() { return TYPE; }
    }
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToClient(Timer.TYPE,
                StreamCodec.composite(ByteBufCodecs.VAR_LONG,Timer::until,Timer::new),
                (timer,ctx)->ctx.player().getPersistentData().putLong(ID+"."+UNTIL,timer.until)));
    }
    private static void sync(Player p) { if (p instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp,new Timer(until(sp))); }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) { sync(event.getEntity()); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) { sync(event.getEntity()); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { sync(event.getEntity()); }
}
