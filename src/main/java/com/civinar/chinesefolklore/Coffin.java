package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.CoffinBlock.*;
import static com.civinar.chinesefolklore.Fuzhou.msg;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Only the foot owns a snapshot. No living entity is kept ticking inside a coffin. */
final class Coffin extends BlockEntity {
    static final TagKey<EntityType<?>> ALLOWED=TagKey.create(Registries.ENTITY_TYPE,id("coffinable"));
    static final java.util.function.Supplier<SoundEvent> OPEN_LID=cue("coffin_open"), CLOSE_LID=cue("coffin_close"), KNOCK_LID=cue("coffin_knock");
    private static java.util.function.Supplier<SoundEvent> cue(String name) {
        return EscortBell.SOUNDS.register(name,()->SoundEvent.createVariableRangeEvent(id(name)));
    }
    static void register() {}
    static final int DAY=24000, WARNING=DAY/2, KNOCK=DAY/4;
    private CompoundTag body;
    private boolean nailed, waitsForNight;
    private int oldSeal;
    private long wakeAt, nextCheck;
    long until;
    LivingEntity sleeper;
    Mob display;
    private float lid, previousLid;
    Coffin(BlockPos pos,BlockState state) {
        super(TYPE.get(),pos,state);
        lid=previousLid=lidOpen(state)?1:0;
    }
    private static boolean lidOpen(BlockState state) {
        return state.getValue(OPEN) && (((CoffinBlock)state.getBlock()).days>=0 || state.getValue(PAPER)==0);
    }
    void animateLid() {
        previousLid=lid;
        lid=lidOpen(getBlockState())?Math.min(1,lid+.1f):Math.max(0,lid-.1f);
    }
    float lid(float partialTick) { return previousLid+(lid-previousLid)*partialTick; }
    boolean empty() { return body==null && oldSeal==0; }
    boolean sealed(long now) { return until>now; }
    private BlockPos head() { return worldPosition.relative(axis(getBlockState())); }
    private int days() { return ((CoffinBlock)getBlockState().getBlock()).days; }
    private boolean sleeping() {
        if (getBlockState().getValue(UP)) return false;
        if (sleeper!=null && sleeper.isAlive() && sleeper.getSleepingPos().filter(head()::equals).isPresent()) return true;
        // A sleeping player may have rejoined after the block was loaded.
        return level.players().stream().anyMatch(p->p.isSleeping() && p.getSleepingPos().filter(head()::equals).isPresent());
    }
    private void sound(SoundEvent sound,float volume) {
        level.playSound(null,worldPosition,sound,SoundSource.BLOCKS,volume,days()==3?1.12f:days()==7?.92f:.73f);
    }
    private void sync(boolean open) {
        var s=getBlockState();
        int paper=!sealed(level.getGameTime())?0:until-level.getGameTime()<=WARNING?2:1;
        var changed=s.setValue(OPEN,open).setValue(PAPER,paper);
        setChanged();
        if (changed!=s) {
            level.setBlock(worldPosition,changed,2);
            if (level.hasChunkAt(head()) && pair(s,level.getBlockState(head()))) level.setBlock(head(),changed.setValue(HEAD,true),2);
        }
        level.sendBlockUpdated(worldPosition,s,changed,2);
        if (s.getValue(OPEN)!=open) sound(open?OPEN_LID.get():CLOSE_LID.get(),.68f);
    }
    // Structure templates carry only an age code. Assign a fresh UUID once, on the server.
    private void initialize(ServerLevel w) {
        if (oldSeal==0) return;
        var zombie=Fuzhou.QING.get().create(w);
        zombie.moveTo(worldPosition,0,0);
        zombie.getPersistentData().putString(ID+".origin","mortuary");
        zombie.setPersistenceRequired();
        var snapshot=new CompoundTag();
        if (!zombie.save(snapshot)) return;
        body=snapshot;
        waitsForNight=oldSeal<0;
        until=waitsForNight?0:w.getGameTime()+oldSeal;
        oldSeal=0;
        setChanged();
        w.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
    }
    boolean store(ServerLevel w,Player player) {
        if (!empty() || sleeping() || !getBlockState().getValue(OPEN)) return false;
        var ledger=Escort.get(w.getServer());
        var party=ledger.parties.get(player.getUUID());
        var now=w.getGameTime();
        if (party==null || party.away!=0 || party.end<=now || !party.dimension.equals(w.dimension())) return false;
        var center=Vec3.atCenterOf(worldPosition).lerp(head().getCenter(),.5);
        Mob nearest=null; double best=9;
        for (var entry:party.members.entrySet()) {
            if (entry.getValue()!=0 || !(w.getEntity(entry.getKey()) instanceof Mob m) || !Escort.valid(m)
                    || !m.getType().is(ALLOWED) || m.isPassenger() || m.isVehicle() || m.isLeashed()
                    || !Escort.controlled(m) || !player.getUUID().equals(m.getPersistentData().getUUID(Escort.OWNER))) continue;
            double dist=m.distanceToSqr(center);
            if (dist<=best) { nearest=m; best=dist; }
        }
        if (nearest==null) return false;
        var snapshot=new CompoundTag();
        if (!nearest.save(snapshot) || !ledger.remove(player,nearest,false)) return false;
        // The escort marker is transient. Strip its persistent owner from the captured snapshot as well.
        snapshot.getCompound("NeoForgeData").remove(Escort.OWNER);
        body=snapshot;
        nearest.discard();
        wakeAt=now+200;
        nextCheck=wakeAt;
        sync(true);
        return true;
    }
    boolean seal(long now) {
        if (empty() || until==Long.MAX_VALUE) return false;
        until=days()==0?Long.MAX_VALUE:now+(long)days()*DAY*(nailed?2:1);
        wakeAt=0; waitsForNight=false; nextCheck=0;
        sync(false);
        sound(SoundEvents.BOOK_PAGE_TURN,.8f);
        return true;
    }
    boolean nail(long now) {
        if (nailed || !sealed(now) || days()==0) return false;
        nailed=true; until+=(long)days()*DAY; nextCheck=0;
        sound(SoundEvents.WOOD_PLACE,1); sync(getBlockState().getValue(OPEN)); return true;
    }
    boolean peel(long now) {
        if (!sealed(now)) return false;
        until=0; wakeAt=now+60; nextCheck=wakeAt;
        sound(SoundEvents.BOOK_PAGE_TURN,.6f); sync(getBlockState().getValue(OPEN)); return true;
    }
    static Mob restore(ServerLevel w,CompoundTag body) {
        if (body==null || !body.hasUUID("UUID") || w.getEntity(body.getUUID("UUID"))!=null) return null;
        if (!(EntityType.create(body.copy(),w).orElse(null) instanceof Mob mob)) return null;
        Escort.detach(mob,0,0); Escort.peel(mob);
        return mob;
    }
    private boolean release(ServerLevel w,Player owner,boolean broken) {
        var now=w.getGameTime();
        if (owner!=null && (!sealed(now) || !Escort.get(w.getServer()).space(owner))) return false;
        var mob=restore(w,body);
        if (mob==null) return false;
        var face=getBlockState().getValue(FACE);
        var exit=BedBlock.findStandUpPosition(mob.getType(),w,worldPosition,face,face.toYRot());
        if (!broken && exit.isEmpty()) return false;
        mob.moveTo(exit.orElse(Vec3.atBottomCenterOf(worldPosition)),face.getOpposite().toYRot(),0);
        if (owner!=null) {
            if (!Escort.valid(mob) || !mob.getType().is(Escort.ALLOWED)) return false;
            mob.addEffect(new MobEffectInstance(Sealing.SEALED,1,0,false,false,true));
        }
        if (!w.addFreshEntity(mob)) return false;
        if (owner!=null && !Escort.get(w.getServer()).add(owner,mob,now)) {
            mob.discard();
            return false;
        }
        body=null; until=0; wakeAt=0; waitsForNight=false; nextCheck=Long.MAX_VALUE;
        if (!broken) sync(true);
        return true;
    }
    void broken(ServerLevel w) {
        initialize(w);
        if (body!=null && !release(w,null,true)) PendingReleases.keep(w,worldPosition,body);
    }
    void checkDeadline(ServerLevel w) {
        long now=w.getGameTime();
        if (now<nextCheck) return;
        initialize(w);
        nextCheck=Long.MAX_VALUE;
        if (empty() || until==Long.MAX_VALUE) return;
        if (!w.hasChunkAt(head())) { nextCheck=now+20; return; }
        if (sealed(now)) {
            long left=until-now;
            if (left>WARNING) { nextCheck=until-WARNING; return; }
            if (getBlockState().getValue(PAPER)!=2) sync(getBlockState().getValue(OPEN));
            if (left>KNOCK) { nextCheck=until-KNOCK; return; }
            sound(KNOCK_LID.get(),.65f);
            nextCheck=Math.min(until,now+160+w.random.nextInt(100));
        } else if (wakeAt>now) nextCheck=wakeAt;
        else if (waitsForNight && !w.isNight()) nextCheck=now+40;
        else if (!release(w,null,false)) {
            if (!getBlockState().getValue(OPEN) || getBlockState().getValue(PAPER)!=0) sync(true);
            nextCheck=now+40;
        }
    }
    void interact(ServerLevel w,Player p,InteractionHand hand) {
        initialize(w);
        var stack=p.getItemInHand(hand); var now=w.getGameTime();
        boolean sneak=p.isShiftKeyDown(), open=getBlockState().getValue(OPEN);
        String message=null;
        if (stack.is(Rites.BELL.get())) {
            if (!EscortBell.blessed(stack)) message="unblessed";
            else if (sneak) {
                if (release(w,p,false)) { EscortBell.spend(p,hand); EscortBell.sound(p,"halt"); }
                else message=Escort.get(w.getServer()).space(p)?"coffin_failed":"full";
            } else if (store(w,p)) message="coffin_store";
            else message="coffin_near";
        } else if (stack.is(Fuzhou.SEAL.get())) {
            if (sneak && seal(now)) stack.consume(1,p);
            else message="coffin_seal";
        } else if (stack.is(Rites.NAIL.get())) {
            if (nail(now)) stack.consume(1,p);
            else message="coffin_nail";
        } else if (sneak) {
            if (empty() && !getBlockState().getValue(UP) && !sleeping()) {
                p.startSleepInBed(head()).ifLeft(problem->{ if (problem.getMessage()!=null) p.displayClientMessage(problem.getMessage(),true); });
            } else if (peel(now)) message="coffin_wake";
            else message="coffin_sleep";
        } else {
            sync(!open);
            if (!open && !empty() && !sealed(now)) {
                waitsForNight=false;
                if (wakeAt<=now) nextCheck=now;
                setChanged();
            }
        }
        if (message!=null) p.displayClientMessage(msg(message),true);
    }
    @Override public boolean onlyOpCanSetNbt() { return true; }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries) {
        super.saveAdditional(tag,registries);
        tag.putInt("Version",1); tag.putBoolean("Nailed",nailed);
        tag.putLong("Until",until); tag.putLong("Wake",wakeAt);
        tag.putBoolean("Night",waitsForNight); tag.putInt("OldSeal",oldSeal);
        if (body!=null) tag.put("Body",body.copy());
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries) {
        super.loadAdditional(tag,registries);
        nailed=tag.getBoolean("Nailed"); until=tag.getLong("Until"); wakeAt=tag.getLong("Wake");
        waitsForNight=tag.getBoolean("Night"); oldSeal=tag.getInt("OldSeal");
        body=tag.contains("Body",Tag.TAG_COMPOUND)?tag.getCompound("Body").copy():null;
        nextCheck=0; display=null;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag=new CompoundTag(); tag.putLong("Until",until);
        if (body!=null) {
            var appearance=new CompoundTag();
            if (getBlockState().getValue(OPEN)) {
                for (String key:List.of("id","IsBaby","ArmorItems","HandItems","VillagerData","IsVillager","LeftHanded"))
                    if (body.contains(key)) appearance.put(key,body.get(key).copy());
            }
            tag.put("Body",appearance);
        }
        return tag;
    }
    Mob model() {
        if (display==null && body!=null && body.contains("id") && EntityType.create(body.copy(),level).orElse(null) instanceof Mob mob) {
            // This is an appearance snapshot, never a live mob or an AI participant.
            display=mob; mob.setNoAi(true); mob.setOnGround(true);
            if (sealed(level.getGameTime())) mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)
                    .addTransientModifier(Escort.MARK);
        }
        return display;
    }
}
