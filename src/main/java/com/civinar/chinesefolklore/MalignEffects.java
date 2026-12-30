package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Keep the independent, non-spirit effect chain so a whisk cannot erase potions or other sources. */
@EventBusSubscriber(modid=ID)
public final class MalignEffects {
    static final String DATA=ID+".malignEffects";
    private static List<Holder<MobEffect>> watched() {return List.of(MobEffects.MOVEMENT_SLOWDOWN,MobEffects.WEAKNESS,Sealing.FEAR);}
    private static String key(Holder<MobEffect> effect) {return BuiltInRegistries.MOB_EFFECT.getKey(effect.value()).toString();}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void added(MobEffectEvent.Added e) {
        if(!(e.getEntity() instanceof Player p) || p.level().isClientSide || !watched().contains(e.getEffectInstance().getEffect()))return;
        var data=p.getPersistentData().getCompound(DATA);var type=key(e.getEffectInstance().getEffect());
        if(e.getOldEffectInstance()==null)data.remove(type);
        boolean spirit=e.getEffectSource()!=null && e.getEffectSource().getType().is(Prayer.SPIRITS);
        if(spirit && !data.contains(type)) {
            var record=new CompoundTag();
            if(e.getOldEffectInstance()!=null)record.put("other",e.getOldEffectInstance().save());
            data.put(type,record);
        } else if(!spirit && data.contains(type)) {
            var record=data.getCompound(type);var other=record.contains("other")?MobEffectInstance.load(record.getCompound("other")):null;
            if(other==null)other=MobEffectInstance.load((CompoundTag)e.getEffectInstance().save());
            else other.update(e.getEffectInstance());
            if(other!=null)record.put("other",other.save());
        }
        if(!data.isEmpty())p.getPersistentData().put(DATA,data);
        else p.getPersistentData().remove(DATA);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void removed(MobEffectEvent.Remove e) {
        if(e.getEntity() instanceof Player p && !p.level().isClientSide)p.getPersistentData().getCompound(DATA).remove(key(e.getEffect()));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void expired(MobEffectEvent.Expired e) {
        if(e.getEntity() instanceof Player p && !p.level().isClientSide)p.getPersistentData().getCompound(DATA).remove(key(e.getEffectInstance().getEffect()));
    }
    // Effects pause while the player is offline. Age backups on the same player ticks, not world uptime.
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e) {
        var p=e.getEntity();if(p.level().isClientSide || !p.getPersistentData().contains(DATA))return;
        var data=p.getPersistentData().getCompound(DATA);
        for(var type:Set.copyOf(data.getAllKeys())) {
            var record=data.getCompound(type);
            if(record.contains("other")) {
                var other=age(record.getCompound("other"),1);
                if(other==null)record.remove("other");else record.put("other",other);
            }
        }
    }
    static CompoundTag age(CompoundTag value,int ticks) {
        var next=value.copy();
        if(next.contains("hidden_effect")) {
            var hidden=age(next.getCompound("hidden_effect"),ticks);
            if(hidden==null)next.remove("hidden_effect");else next.put("hidden_effect",hidden);
        }
        int duration=next.getInt("duration");
        if(duration>=0)next.putInt("duration",Math.max(0,duration-ticks));
        if(next.getInt("duration")!=0)return next;
        if(!next.contains("hidden_effect"))return null;
        var promoted=next.getCompound("hidden_effect");
        // Hidden effects encode only their details; a promoted root also needs the effect id.
        if(next.contains("id"))promoted.put("id",next.get("id").copy());
        return promoted;
    }
    static boolean cleanse(Player p) {
        var data=p.getPersistentData().getCompound(DATA);boolean changed=false;
        for(var effect:watched()) {
            var type=key(effect);if(!data.contains(type))continue;
            var record=data.getCompound(type);var current=p.getEffect(effect);
            var other=record.contains("other")?MobEffectInstance.load(record.getCompound("other")):null;
            if(current!=null && (other==null || !current.save().equals(other.save())) && p.removeEffect(effect)) {
                changed=true;
                if(other!=null)p.addEffect(other);
                data.remove(type);
            } else if(current==null || other!=null && current.save().equals(other.save()))data.remove(type);
        }
        if(data.isEmpty())p.getPersistentData().remove(DATA);
        return changed;
    }
}
