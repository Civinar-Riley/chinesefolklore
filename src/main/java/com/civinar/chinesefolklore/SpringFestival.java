package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Only burning strings and live sessions scan loaded surroundings. Never adds chunk tickets. */
@EventBusSubscriber(modid=ID)
public final class SpringFestival extends SavedData {
    static final Factory<SpringFestival> FACTORY=new Factory<>(SpringFestival::new,SpringFestival::load);
    final Map<BlockPos,Session> active=new HashMap<>();
    final Map<BlockPos,Long> days=new HashMap<>();
    final Map<UUID,Ticket> invitations=new HashMap<>();
    final Map<UUID,Set<UUID>> pendingExperience=new HashMap<>();
    record Ticket(BlockPos site,long until) {}
    static SpringFestival get(ServerLevel w) {return w.getDataStorage().computeIfAbsent(FACTORY,ID+"_spring_festivals");}
    static Component text(String key,Object... args) {return Component.translatable("festival."+ID+"."+key,args);}
    static final class Session {
        final UUID id,host;
        final BlockPos site;
        final double multiplier;
        final Set<UUID> members=new HashSet<>(),contributors=new HashSet<>(),fallen=new HashSet<>(),outside=new HashSet<>();
        final ServerBossEvent healthBar=new ServerBossEvent(text("nian"),BossEvent.BossBarColor.RED,BossEvent.BossBarOverlay.PROGRESS);
        final ServerBossEvent fearBar=new ServerBossEvent(text("fear",0,100),BossEvent.BossBarColor.YELLOW,BossEvent.BossBarOverlay.PROGRESS);
        long due,awaySince=-1,gongUntil,lastDecoration=-1,missingSince=-1;
        UUID beast;
        BlockPos lastPosition;
        int fear,decoration;
        boolean defeated;
        Session(UUID id,BlockPos site,UUID host,double multiplier,long due) {
            this.id=id;this.site=site.immutable();this.host=host;this.multiplier=multiplier;this.due=due;members.add(host);lastPosition=site;
        }
        boolean started() {return beast!=null;}
        int fearLimit() {return 100+20*(members.size()-1);}
        double healthLimit() {return (200+50*(members.size()-1))*multiplier;}
        boolean near(Player p,double radius) {return p.isAlive() && !p.isSpectator() && p.distanceToSqr(site.getCenter())<=radius*radius;}
        boolean accepts(Player p) {return members.contains(p.getUUID()) && near(p,48);}
        void fear(int amount,boolean decor) {
            if(decor) {amount=Math.min(amount,30-decoration);decoration+=amount;}
            fear=Math.min(fearLimit(),fear+Math.max(0,amount));
        }
        void clearBars() {healthBar.removeAllPlayers();fearBar.removeAllPlayers();}
    }
    record Slot(Offerings tray,int index) {
        ItemStack item() {return tray.items.get(index);}
        void take() {item().shrink(1);tray.sync();}
    }
    record Layout(boolean table,boolean permission,int dumplings,int dinner,int upper,int lower,int header,int lamps,boolean night,List<Slot> slots) {
        boolean ready() {return table && permission && night && dumplings>=4 && dinner>=2 && upper>0 && lower>0 && header>0 && lamps>=4;}
    }
    static boolean dinner(ItemStack s) {
        var id=BuiltInRegistries.ITEM.getKey(s.getItem());
        return id.getNamespace().equals(ID) && DINNER.contains(id.getPath());
    }
    static final Set<String> DINNER=Set.of("sticky_rice_bowl","mantou","baozi","tangyuan","nian_gao","tanghulu","cooked_venison","cooked_crocodile");
    static boolean table(ServerLevel w,BlockPos p) {
        if(!w.hasChunkAt(p))return false;var s=w.getBlockState(p);
        if(!(s.getBlock() instanceof OfferingTable t) || !t.altar || s.getValue(OfferingTable.PART)!=1)return false;
        for(int i=0;i<3;i++) {var at=OfferingTable.section(p,s,i);if(!w.hasChunkAt(at) || w.getBlockState(at)!=s.setValue(OfferingTable.PART,i) || !(w.getBlockEntity(at) instanceof Offerings))return false;}
        return true;
    }
    static int lamp(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(HouseholdLights.RED.get()) && PeachLantern.isLit(s)?1:
                s.is(HouseholdLights.STRING.get()) && PeachLantern.isLit(s)?3:0;
    }
    static Layout inspect(ServerLevel w,BlockPos p,Player who) {
        boolean valid=table(w,p),permission=who.isAlive() && !who.isSpectator() && who.mayBuild() && who.level()==w;
        var slots=new ArrayList<Slot>();int dumplings=0,dinner=0,upper=0,lower=0,header=0,lamps=0;
        if(valid) {
            var s=w.getBlockState(p);
            for(int i=0;i<3;i++) {
                var at=OfferingTable.section(p,s,i);permission&=w.mayInteract(who,at) && who.mayUseItemAt(at,Direction.UP,ItemStack.EMPTY);
                var tray=(Offerings)w.getBlockEntity(at);
                for(int j=0;j<3;j++) {var slot=new Slot(tray,j);slots.add(slot);if(slot.item().is(Economy.DUMPLING.get()))dumplings+=slot.item().getCount();if(dinner(slot.item()))dinner+=slot.item().getCount();}
            }
            for(var at:BlockPos.betweenClosed(p.offset(-8,-4,-8),p.offset(8,4,8))) {
                if(!w.hasChunkAt(at))continue;var s2=w.getBlockState(at);lamps+=lamp(s2);
                if(s2.getBlock() instanceof SpringCouplet && !s2.getValue(SpringCouplet.SECOND) && SpringCouplet.partner(s2,w.getBlockState(at.relative(SpringCouplet.step(s2))))) {
                    if(s2.is(SpringCouplet.UPPER.get()))upper++;if(s2.is(SpringCouplet.LOWER.get()))lower++;if(s2.is(SpringCouplet.HEADER.get()))header++;
                }
            }
        }
        long clock=Math.floorMod(w.getDayTime(),24000);
        return new Layout(valid,permission,dumplings,dinner,upper,lower,header,lamps,w.dimensionType().hasSkyLight() && clock>=13000 && clock<23000,slots);
    }
    static boolean eligible(ServerLevel w,Player p,BlockPos site,double radius) {
        return p.level()==w && p.isAlive() && !p.isSpectator() && p.distanceToSqr(site.getCenter())<=radius*radius && w.mayInteract(p,site);
    }
    boolean unused(BlockPos p,long now) {return days.getOrDefault(p,-1L)!=now/24000;}
    static boolean opening(ServerLevel w,BlockPos source,UUID igniter) {
        if(!SPRING_ENABLED.get() || igniter==null || !(w.getPlayerByUUID(igniter) instanceof ServerPlayer p))return false;
        var book=get(w);BlockPos chosen=null;double distance=Double.MAX_VALUE;
        for(var pos:BlockPos.betweenClosed(source.offset(-8,-4,-8),source.offset(8,4,8))) {
            if(!w.hasChunkAt(pos) || !(w.getBlockEntity(pos) instanceof Offerings) || !eligible(w,p,pos,16)
                    || book.active.containsKey(pos) || GhostFestival.get(w).active.containsKey(pos) || !book.unused(pos,w.getGameTime()))continue;
            double d=source.distSqr(pos);if(d>=distance || !inspect(w,pos,p).ready())continue;
            chosen=pos.immutable();distance=d;
        }
        if(chosen==null)return false;
        book.invitations.put(p.getUUID(),new Ticket(chosen,w.getGameTime()+1200));SpringMenu.open(p,chosen);return true;
    }
    boolean ticket(Player p,BlockPos site,long now) {var t=invitations.get(p.getUUID());return t!=null && t.site.equals(site) && now<=t.until;}
    boolean begin(ServerLevel w,BlockPos site,Player p) {
        long now=w.getGameTime();
        if(!SPRING_ENABLED.get() || w.getDifficulty()==Difficulty.PEACEFUL || active.containsKey(site) || GhostFestival.get(w).active.containsKey(site) || !unused(site,now)
                || !ticket(p,site,now) || !eligible(w,p,site,16) || !inspect(w,site,p).ready()
                || ((Offerings)w.getBlockEntity(site)).active!=null)return false;
        var f=new Session(UUID.randomUUID(),site,p.getUUID(),NIAN_HEALTH.get(),now+300);
        active.put(site.immutable(),f);invitations.remove(p.getUUID());setDirty();
        for(var other:w.players())if(eligible(w,other,site,32))other.displayClientMessage(text("invite"),false);
        return true;
    }
    boolean join(ServerLevel w,Session f,Player p) {
        if(f.started() || w.getGameTime()>=f.due || !eligible(w,p,f.site,32))return false;
        boolean result=f.members.add(p.getUUID());if(result)setDirty();return result;
    }
    boolean launch(ServerLevel w,Session f) {
        return launch(w,f,w.getServer().getPlayerList().getPlayer(f.host));
    }
    boolean launch(ServerLevel w,Session f,Player host) {
        if(f.started() || active.get(f.site)!=f)return false;
        if(host==null || !host.getUUID().equals(f.host) || !eligible(w,host,f.site,32))return false;
        var layout=inspect(w,f.site,host);
        if(!layout.ready() || ((Offerings)w.getBlockEntity(f.site)).active!=null)return false;
        f.members.removeIf(id->{var p=id.equals(host.getUUID())?host:w.getPlayerByUUID(id);return p==null || !eligible(w,p,f.site,32);});
        if(f.members.isEmpty())return false;
        var beast=Nian.TYPE.get().create(w);if(beast==null)return false;
        Vec3 spawn=null;
        for(int radius:new int[]{10,7,4}) {
            for(int i=0;i<8 && spawn==null;i++) {
                double angle=i*Math.PI/4;var floor=f.site.offset((int)Math.round(Math.sin(angle)*radius),0,(int)Math.round(Math.cos(angle)*radius));
                if(!w.hasChunkAt(floor))continue;
                for(int dy=2;dy>=-4;dy--) {
                    var at=floor.offset(0,dy,0);beast.setPos(at.getBottomCenter());
                    if(w.getWorldBorder().isWithinBounds(at) && w.getBlockState(at.below()).isFaceSturdy(w,at.below(),Direction.UP)
                            && w.noCollision(beast) && !w.containsAnyLiquid(beast.getBoundingBox())) {spawn=at.getBottomCenter();break;}
                }
            }
            if(spawn!=null)break;
        }
        if(spawn==null)return false;
        beast.prepare(f.id,f.site,f.healthLimit());
        if(!w.addFreshEntity(beast))return false;
        layout=inspect(w,f.site,host);
        if(!beast.isAlive() || beast.isRemoved() || !layout.ready() || !eligible(w,host,f.site,32)) {beast.discard();return false;}
        // All inputs remain in view until the mob has been admitted to the world.
        int dumplings=4,dinner=2;
        for(var slot:layout.slots) {
            while(dumplings>0 && slot.item().is(Economy.DUMPLING.get())) {slot.take();dumplings--;}
            while(dinner>0 && dinner(slot.item())) {
                var rest=slot.item().is(Economy.RICE_BOWL.get()) || slot.item().is(BuiltInRegistries.ITEM.get(id("tangyuan")))?new ItemStack(Items.BOWL):ItemStack.EMPTY;slot.take();dinner--;
                if(!rest.isEmpty())Block.popResource(w,f.site,rest);
            }
        }
        f.beast=beast.getUUID();f.lastPosition=beast.blockPosition();f.due=w.getGameTime()+12000;
        days.put(f.site,w.getGameTime()/24000);setDirty();return true;
    }
    Session session(Nian n) {var f=active.get(n.site());return f!=null && Objects.equals(f.id,n.session()) && Objects.equals(f.beast,n.getUUID())?f:null;}
    static boolean allowed(Nian n,Player p) {if(!(n.level() instanceof ServerLevel w) || p.level()!=w)return false;var f=get(w).session(n);return f!=null && f.accepts(p);}
    static void contribute(ServerLevel w,Session f,Player p) {if(f.accepts(p) && f.contributors.add(p.getUUID()))get(w).setDirty();}
    static void support(Player healer,Player target) {
        if(healer==target || !(target.level() instanceof ServerLevel w) || healer.level()!=w)return;
        for(var f:get(w).active.values())if(f.started() && f.accepts(healer) && f.accepts(target))contribute(w,f,healer);
    }
    static void scare(ServerLevel w,Vec3 at,Entity owner,int amount) {
        if(!(owner instanceof Player p))return;
        for(var n:w.getEntitiesOfClass(Nian.class,new AABB(at,at).inflate(8))) {
            var f=get(w).session(n);if(f==null || !f.accepts(p) || n.distanceToSqr(at)>64)continue;
            f.fear(amount,false);contribute(w,f,p);get(w).setDirty();
        }
    }
    static void gong(ServerLevel w,BlockPos at,Player p) {
        for(var n:w.getEntitiesOfClass(Nian.class,new AABB(at).inflate(10))) {
            var f=get(w).session(n);if(f==null || !f.accepts(p) || n.distanceToSqr(at.getCenter())>100 || w.getGameTime()<f.gongUntil)continue;
            f.gongUntil=w.getGameTime()+160;f.fear(8,false);n.flinch(32);contribute(w,f,p);get(w).setDirty();
        }
    }
    static boolean paper(net.minecraft.world.level.block.state.BlockState s) {return s.getBlock() instanceof SpringCouplet || s.getBlock() instanceof FuPaper;}
    static boolean doorPaper(ServerLevel w,BlockPos p,net.minecraft.world.level.block.state.BlockState s) {
        if(!(s.getBlock() instanceof DoorBlock))return false;var e=DoorWards.get(w,DoorWards.base(p,s));return e!=null && (e.art()==DoorWards.FU || e.art()==DoorWards.INVERTED_FU);
    }
    static void decoration(ServerLevel w,Session f,Nian n) {
        long now=w.getGameTime();if(f.lastDecoration==now)return;f.lastDecoration=now;
        boolean red=false,paper=false;var p=n.blockPosition();
        for(var at:BlockPos.betweenClosed(p.offset(-4,-4,-4),p.offset(4,4,4))) {
            if(!w.hasChunkAt(at))continue;double distance=n.distanceToSqr(at.getCenter());var s=w.getBlockState(at);
            if(distance<=16 && lamp(s)>0)red=true;
            if(distance<=9 && (paper(s) || doorPaper(w,at,s)))paper=true;
        }
        f.fear((red?1:0)+(paper?1:0),true);if(red)n.calmUntil=now+25;
    }
    void finish(ServerLevel w,Session f,String reason,boolean won,boolean driven) {
        if(!active.remove(f.site,f))return;f.clearBars();setDirty();
        if(won) {
            for(UUID id:f.contributors)pendingExperience.computeIfAbsent(id,k->new HashSet<>()).add(f.id);
            var r=w.random;var prizes=new ArrayList<ItemStack>();prizes.add(new ItemStack(Fuzhou.COIN.get(),24+r.nextInt(25)));
            for(int i=0,count=3+r.nextInt(4);i<count;i++)prizes.add(RedPacket.nianReward(2+r.nextInt(7)));
            prizes.add(new ItemStack(Items.GOLD_NUGGET,4+r.nextInt(9)));prizes.add(new ItemStack(Nian.HORN.get()));
            if(driven)prizes.add(new ItemStack(Nian.MASK.get().asItem()));else if(r.nextInt(4)==0)prizes.add(new ItemStack(Nian.HEAD.get()));
            for(var stack:prizes)Block.popResource(w,f.site,stack);
        }
        for(UUID id:f.members) {
            var p=w.getServer().getPlayerList().getPlayer(id);if(p==null)continue;
            p.displayClientMessage(text(reason),false);deliver(w,p);
        }
        if(f.beast!=null && w.getEntity(f.beast) instanceof Nian n)n.discard();
    }
    void deliver(ServerLevel w,Player p) {
        var rewards=pendingExperience.remove(p.getUUID());if(rewards==null)return;
        var knowledge=Handbook.knowledge(p);var claimed=knowledge.getCompound("SpringRewards");
        for(UUID id:rewards)if(!claimed.getBoolean(id.toString())) {claimed.putBoolean(id.toString(),true);p.giveExperiencePoints(60);}
        knowledge.put("SpringRewards",claimed);setDirty();
    }
    void tick(ServerLevel w) {
        long now=w.getGameTime();invitations.values().removeIf(t->t.until<now);
        for(var f:List.copyOf(active.values())) {
            if(!f.started()) {
                if(now>=f.due && !launch(w,f))finish(w,f,"cancelled",false,false);
                else if(now%20==0)for(UUID id:f.members) {var p=w.getPlayerByUUID(id);if(p!=null)p.displayClientMessage(text("preparing",f.members.size(),Math.max(0,(f.due-now+19)/20)),true);}
                continue;
            }
            // Resolve both routes after this tick's entity damage and scheduled bursts.
            if(now%20==0 && w.getEntity(f.beast) instanceof Nian n)decoration(w,f,n);
            if(f.fear>=f.fearLimit() || f.defeated) {finish(w,f,f.fear>=f.fearLimit()?"driven":"defeated",true,f.fear>=f.fearLimit());continue;}
            if(f.fallen.containsAll(f.members)) {finish(w,f,"fallen",false,false);continue;}
            if(now%20!=0)continue;
            if(now>=f.due || w.getDifficulty()==Difficulty.PEACEFUL || !table(w,f.site)) {finish(w,f,"failed",false,false);continue;}
            boolean near=false;
            for(UUID id:f.members) {
                var p=w.getPlayerByUUID(id);if(p==null || !p.isAlive())continue;
                boolean in=f.near(p,48);near|=in;
                if(in) {f.fallen.remove(id);f.outside.remove(id);}else if(f.outside.add(id))p.displayClientMessage(text("outside"),true);
            }
            if(near)f.awaySince=-1;else if(f.awaySince<0)f.awaySince=now;
            if(f.awaySince>=0 && now-f.awaySince>=1200) {finish(w,f,"away",false,false);continue;}
            if(w.getEntity(f.beast) instanceof Nian n) {
                f.lastPosition=n.blockPosition();f.missingSince=-1;
                f.healthBar.setProgress(Math.clamp(n.getHealth()/n.getMaxHealth(),0f,1f));
                f.healthBar.setName(text("health",(int)Math.ceil(n.getHealth()*n.healthScale),Math.round(f.healthLimit()),(f.due-now+19)/20));
                f.fearBar.setProgress(Math.clamp((float)f.fear/f.fearLimit(),0f,1f));f.fearBar.setName(text("fear",f.fear,f.fearLimit()));
                for(var p:w.players()) {if(f.members.contains(p.getUUID())) {f.healthBar.addPlayer(p);f.fearBar.addPlayer(p);}else {f.healthBar.removePlayer(p);f.fearBar.removePlayer(p);}}
                for(var p:List.copyOf(f.healthBar.getPlayers()))if(p.serverLevel()!=w || w.getServer().getPlayerList().getPlayer(p.getUUID())!=p) {f.healthBar.removePlayer(p);f.fearBar.removePlayer(p);}
            } else if(w.hasChunkAt(f.lastPosition)) {
                if(f.missingSince<0)f.missingSince=now;else if(now-f.missingSince>=100) {finish(w,f,"failed",false,false);continue;}
            }
            setDirty();
        }
    }
    @SubscribeEvent public static void tick(LevelTickEvent.Post e) {if(e.getLevel() instanceof ServerLevel w)get(w).tick(w);}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void damage(LivingDamageEvent.Pre e) {
        if(!(e.getEntity() instanceof Nian n) || !(n.level() instanceof ServerLevel w) || !(e.getSource().getEntity() instanceof Player p))return;
        var f=get(w).session(n);if(f==null || !f.accepts(p))return;
        float damage=e.getNewDamage()/n.healthScale;
        if(damage>0)contribute(w,f,p);
        if(damage>=n.getHealth()) {f.defeated=true;damage=Math.max(0,n.getHealth()-1);get(w).setDirty();}
        e.setNewDamage(damage);
    }
    @SubscribeEvent public static void death(LivingDeathEvent e) {
        if(e.getEntity() instanceof Player p && p.level() instanceof ServerLevel w)
            for(var f:get(w).active.values())if(f.members.contains(p.getUUID())) {f.fallen.add(p.getUUID());get(w).setDirty();}
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if(e.getEntity().level() instanceof ServerLevel w)for(var level:w.getServer().getAllLevels())get(level).deliver(level,e.getEntity());
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("folklore").then(Commands.literal("festival").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();var book=get(p.serverLevel());BlockPos pos=null;
            if(GhostFestival.openNearby(p))return 1;
            var ticket=book.invitations.get(p.getUUID());if(ticket!=null && ticket.until>=p.serverLevel().getGameTime())pos=ticket.site;
            if(pos==null)pos=book.active.keySet().stream().filter(at->at.closerToCenterThan(p.position(),32)).min(Comparator.comparingDouble(at->at.distToCenterSqr(p.position()))).orElse(null);
            if(pos!=null)SpringMenu.open(p,pos);else p.displayClientMessage(text("no_event"),false);return 1;
        })));
    }
    private static ListTag ids(Collection<UUID> values) {var n=new ListTag();for(var id:values) {var t=new CompoundTag();t.putUUID("Id",id);n.add(t);}return n;}
    private static Set<UUID> ids(CompoundTag n,String key) {var result=new HashSet<UUID>();for(var tag:n.getList(key,Tag.TAG_COMPOUND))if(((CompoundTag)tag).hasUUID("Id"))result.add(((CompoundTag)tag).getUUID("Id"));return result;}
    @Override public CompoundTag save(CompoundTag n,HolderLookup.Provider lookup) {
        n.putInt("Version",1);var sessions=new ListTag();
        for(var f:active.values()) {
            var t=new CompoundTag();t.putUUID("Id",f.id);t.putLong("Site",f.site.asLong());t.putUUID("Host",f.host);t.putDouble("Multiplier",f.multiplier);t.putLong("Due",f.due);
            t.put("Members",ids(f.members));t.put("Contributors",ids(f.contributors));t.put("Fallen",ids(f.fallen));t.putInt("Fear",f.fear);t.putInt("Decoration",f.decoration);
            t.putLong("Away",f.awaySince);t.putLong("Gong",f.gongUntil);t.putLong("LastDecoration",f.lastDecoration);t.putLong("LastPosition",f.lastPosition.asLong());t.putBoolean("Defeated",f.defeated);
            if(f.beast!=null)t.putUUID("Beast",f.beast);sessions.add(t);
        }
        n.put("Sessions",sessions);var history=new ListTag();days.forEach((p,day)->{var t=new CompoundTag();t.putLong("Pos",p.asLong());t.putLong("Day",day);history.add(t);});n.put("Days",history);
        var rewards=new ListTag();pendingExperience.forEach((p,events)->{var t=new CompoundTag();t.putUUID("Player",p);t.put("Events",ids(events));rewards.add(t);});n.put("Experience",rewards);return n;
    }
    static SpringFestival load(CompoundTag n,HolderLookup.Provider lookup) {
        var result=new SpringFestival();
        for(var tag:n.getList("Sessions",Tag.TAG_COMPOUND)) {
            var t=(CompoundTag)tag;if(!t.hasUUID("Id") || !t.hasUUID("Host"))continue;
            var f=new Session(t.getUUID("Id"),BlockPos.of(t.getLong("Site")),t.getUUID("Host"),Math.clamp(t.getDouble("Multiplier"),.1,10),t.getLong("Due"));
            f.members.clear();f.members.addAll(ids(t,"Members"));if(f.members.isEmpty())continue;
            f.contributors.addAll(ids(t,"Contributors"));f.contributors.retainAll(f.members);f.fallen.addAll(ids(t,"Fallen"));
            f.fear=Math.clamp(t.getInt("Fear"),0,f.fearLimit());f.decoration=Math.clamp(t.getInt("Decoration"),0,30);f.awaySince=t.getLong("Away");f.gongUntil=t.getLong("Gong");f.lastDecoration=t.contains("LastDecoration")?t.getLong("LastDecoration"):-1;f.defeated=t.getBoolean("Defeated");
            f.lastPosition=BlockPos.of(t.getLong("LastPosition"));if(t.hasUUID("Beast"))f.beast=t.getUUID("Beast");result.active.put(f.site,f);
        }
        for(var tag:n.getList("Days",Tag.TAG_COMPOUND)) {var t=(CompoundTag)tag;result.days.put(BlockPos.of(t.getLong("Pos")),t.getLong("Day"));}
        for(var tag:n.getList("Experience",Tag.TAG_COMPOUND)) {var t=(CompoundTag)tag;if(t.hasUUID("Player"))result.pendingExperience.put(t.getUUID("Player"),ids(t,"Events"));}
        return result;
    }
}
