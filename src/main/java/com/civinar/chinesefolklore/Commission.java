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
    CINNABAR_RUN("oreJob",16,20), PROCESSION("escortJob",3,24), REPOSE("ghostJob",3,0), KING("kingJob",1,0),
    MEDICINE("medicineJob",5,0), PATROL("patrolJob",5,30);
    static final Commission[] ALL=values();
    static final int OPEN=0, ACTIVE=1, DONE=2;
    static final String PIN="trackedJob", RETURNED="returned";
    final String key;
    final int goal, coins;
    Commission(String key,int goal,int coins) { this.key=key; this.goal=goal; this.coins=coins; }
    int state(Player p) { return Handbook.knowledge(p).getInt(key); }
    int progress(Player p) {
        if (state(p)==DONE) return goal;
        return switch (this) {
            case CINNABAR_RUN -> Math.min(goal,p.getInventory().countItem(CINNABAR.get()));
            case PROCESSION -> Handbook.knowledge(p).getInt(RETURNED);
            case REPOSE -> Handbook.knowledge(p).getInt("ghostsAtRest");
            case KING -> Handbook.knowledge(p).getInt("kingWins");
            case MEDICINE -> supplies(p);
            case PATROL -> Handbook.knowledge(p).getInt("nightPatrol");
        };
    }
    static int supplies(Player p) {
        return Math.min(4, p.getInventory().countItem(RICE.get())) + Math.min(1, p.getInventory().countItem(Wildlife.VELVET.get()));
    }
    int reward(boolean official) { return coins + (official ? coins / 10 : 0); }
    @SubscribeEvent public static void patrol(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.Mob mob) || !(event.getSource().getEntity() instanceof Player p)
                || p.level().isClientSide || !p.level().isNight() || p.isSpectator() || !mob.getType().is(Prayer.SPIRITS)
                || !ReturnRite.allowed(mob) || PATROL.state(p) != ACTIVE || PATROL.progress(p) >= PATROL.goal) return;
        Handbook.knowledge(p).putInt("nightPatrol", PATROL.progress(p) + 1);
        sync(p);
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
    static void laidToRest(Player p,WanderingGhost ghost) {
        if (REPOSE.state(p)!=ACTIVE || !ReturnRite.allowed(ghost) || REPOSE.progress(p)>=REPOSE.goal) return;
        var ledger=Escort.get(p.level().getServer());
        if (!ledger.delivered.add(ghost.getUUID())) return;
        ledger.setDirty();
        Handbook.knowledge(p).putInt("ghostsAtRest",REPOSE.progress(p)+1);
        sync(p);
    }
    static void festivalRepose(Player p,WanderingGhost ghost) {
        if(REPOSE.state(p)!=ACTIVE || REPOSE.progress(p)>=REPOSE.goal)return;
        var ledger=Escort.get(p.level().getServer());if(!ledger.delivered.add(ghost.getUUID()))return;ledger.setDirty();
        Handbook.knowledge(p).putInt("ghostsAtRest",REPOSE.progress(p)+1);sync(p);
    }
    boolean claim(Player p) {
        if (state(p)!=ACTIVE || progress(p)<goal) return false;
        int payment=reward(Garments.OFFICIAL.full(p));
        int slots=Trade.slotsNeeded(p,Fuzhou.COIN.get(),payment);
        var scroll=switch (this) {
            case PROCESSION -> Pattern.WARD.scroll.get();
            case REPOSE -> Pattern.THUNDER.scroll.get();
            case KING -> CorpseKing.SHARD.get();
            case MEDICINE -> Charm.CLEANSE.get();
            case PATROL -> Fuzhou.INK.get();
            default -> null;
        };
        int quantity = this==MEDICINE || this==PATROL ? 2 : 1;
        if (scroll!=null) slots+=Trade.slotsNeeded(p,scroll,quantity);
        int freed=switch (this) {
            case CINNABAR_RUN -> Trade.freedBy(p,CINNABAR.get(),goal);
            case MEDICINE -> Trade.freedBy(p,RICE.get(),4)+Trade.freedBy(p,Wildlife.VELVET.get(),1);
            default -> 0;
        };
        if (slots>Trade.freeSlots(p)+freed) return false;
        if (this==CINNABAR_RUN && !Trade.take(p,CINNABAR.get(),goal)) return false;
        // progress() already checked both capped counts before any inventory change.
        if (this==MEDICINE) {
            Trade.take(p, RICE.get(), 4);
            Trade.take(p, Wildlife.VELVET.get(), 1);
        }
        var data=Handbook.knowledge(p);
        data.putInt(key,DONE);
        if (data.getInt(PIN)==ordinal()+1) data.remove(PIN);
        if (payment>0) Trade.give(p,Fuzhou.COIN.get(),payment);
        if (scroll!=null) Trade.give(p,scroll,quantity);
        p.giveExperiencePoints(10);
        sync(p);
        return true;
    }
    // Send the tracked job and only its count. The client counts supplies in its own inventory.
    record Pin(int value) implements CustomPacketPayload {
        static final Type<Pin> TYPE=new Type<>(id("commission_pin"));
        @Override public Type<Pin> type() { return TYPE; }
    }
    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Pin.TYPE,StreamCodec.composite(ByteBufCodecs.VAR_INT,Pin::value,Pin::new),
                (pin,context) -> context.player().getPersistentData().putInt(ID+".pin",pin.value));
    }
    static void sync(Player p) {
        if (!(p instanceof ServerPlayer sp)) return;
        int pin=Handbook.knowledge(p).getInt(PIN);
        int value=pin>0 && pin<=ALL.length ? pin | (ALL[pin-1].progress(p)<<4) : 0;
        PacketDistributor.sendToPlayer(sp,new Pin(value));
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { sync(e.getEntity()); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { sync(e.getEntity()); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) { sync(e.getEntity()); }
}
