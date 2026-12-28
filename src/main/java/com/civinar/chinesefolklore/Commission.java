package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid=ID)
public enum Commission {
    CINNABAR_RUN("oreJob",16,20), PROCESSION("escortJob",3,24);
    static final int OPEN=0, ACTIVE=1, DONE=2;
    static final String PIN="trackedJob", RETURNED="returned";
    final String key;
    final int goal, coins;
    Commission(String key,int goal,int coins) { this.key=key; this.goal=goal; this.coins=coins; }
    int state(Player p) { return Handbook.knowledge(p).getInt(key); }
    int progress(Player p) {
        if (state(p)==DONE) return goal;
        return this==CINNABAR_RUN ? Math.min(goal,p.getInventory().countItem(CINNABAR.get())) : Handbook.knowledge(p).getInt(RETURNED);
    }
    boolean accept(Player p) {
        if (state(p)!=OPEN) return false;
        Handbook.knowledge(p).putInt(key,ACTIVE);
        return true;
    }
    boolean track(Player p) {
        if (state(p)!=ACTIVE) return false;
        var data=Handbook.knowledge(p);
        data.putInt(PIN,data.getInt(PIN)==ordinal()+1 ? 0 : ordinal()+1);
        sync(p);
        return true;
    }
    static void returned(Player p,int n) {
        if (PROCESSION.state(p)!=ACTIVE) return;
        Handbook.knowledge(p).putInt(RETURNED,Math.min(PROCESSION.goal,PROCESSION.progress(p)+n));
        sync(p);
    }
    boolean claim(Player p) {
        if (state(p)!=ACTIVE || progress(p)<goal) return false;
        int slots=Trade.slotsNeeded(p,Fuzhou.COIN.get(),coins);
        if (this==PROCESSION) slots+=Trade.slotsNeeded(p,Pattern.WARD.scroll.get(),1);
        if (slots>Trade.freeSlots(p)) return false;
        if (this==CINNABAR_RUN && !Trade.take(p,CINNABAR.get(),goal)) return false;
        var data=Handbook.knowledge(p);
        data.putInt(key,DONE);
        if (data.getInt(PIN)==ordinal()+1) data.remove(PIN);
        Trade.give(p,Fuzhou.COIN.get(),coins);
        if (this==PROCESSION) Trade.give(p,Pattern.WARD.scroll.get(),1);
        p.giveExperiencePoints(10);
        sync(p);
        return true;
    }
    // Synchronize the pinned job and escort count. The client can count its own cinnabar.
    record Pin(int value) implements CustomPacketPayload {
        static final Type<Pin> TYPE=new Type<>(id("commission_pin"));
        @Override public Type<Pin> type() { return TYPE; }
    }
    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Pin.TYPE,StreamCodec.composite(ByteBufCodecs.VAR_INT,Pin::value,Pin::new),
                (pin,context) -> context.player().getPersistentData().putInt(ID+".pin",pin.value));
    }
    static void sync(Player p) {
        if (p instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp,new Pin(Handbook.knowledge(p).getInt(PIN) | (PROCESSION.progress(p)<<2)));
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { sync(e.getEntity()); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { sync(e.getEntity()); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) { sync(e.getEntity()); }
}
