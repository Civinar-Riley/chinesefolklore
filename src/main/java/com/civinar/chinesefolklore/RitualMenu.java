package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.*;
import static com.civinar.chinesefolklore.Rites.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.phys.AABB;

/** The open menu owns the countdown. Closing it releases the table without paying. */
final class RitualMenu extends AbstractContainerMenu {
    enum Rite {
        BELL_RITE(100,3,0,2,1,0), PURIFY(160,1,2,1,0,4), BANISH(200,3,2,2,1,0), PRAYER(100,1,0,0,0,0),
        REPOSE(200,2,2,3,1,1);
        final int time;
        final int[] cost;
        Rite(int time,int... cost) { this.time=time; this.cost=cost; }
    }
    private final Player viewer;
    private final BlockPos center;
    private final Offerings table;
    final SimpleContainerData data=new SimpleContainerData(10);
    private UUID selected;
    private long due;
    private long checkAt;
    private record Position(Offerings tray,int slot) {
        ItemStack item() { return tray.items.get(slot); }
        void remove() { tray.items.set(slot,ItemStack.EMPTY); tray.sync(); }
    }
    private final List<Position> items=new ArrayList<>();
    private final List<LivingEntity> targets=new ArrayList<>();
    private IncenseEntity ding;
    private OfferingPlate.Contents plate;
    private WanderingGhost reserved;
    boolean holds(WanderingGhost ghost) {
        return reserved==ghost && table.active==this && !table.isRemoved() && viewer.isAlive() && viewer.level()==ghost.level()
                && viewer.level().getGameTime()<=due && ghost.revealed();
    }
    RitualMenu(int id,Inventory inv) { this(id,inv,null); }
    RitualMenu(int id,Inventory inv,BlockPos center) {
        super(Rites.MENU.get(),id);
        viewer=inv.player; this.center=center;
        table=center==null ? null : (Offerings)viewer.level().getBlockEntity(center);
        addDataSlots(data);
        if (center!=null) inspect();
    }
    Rite rite() { return Rite.values()[data.get(0)]; }
    @Override public boolean stillValid(Player p) {
        return viewer==p && (center==null || table!=null && !table.isRemoved() && viewer.level()==table.getLevel()
                && viewer.level().getBlockEntity(center)==table && center.closerToCenterThan(p.position(),8)
                && p.isAlive() && !p.isSpectator() && viewer.level().mayInteract(p,center));
    }
    @Override public ItemStack quickMoveStack(Player p,int index) { return ItemStack.EMPTY; }
    private boolean validTarget(LivingEntity e) {
        if (!e.isAlive() || e.isSpectator() || e.distanceToSqr(center.getCenter())>(rite()==Rite.REPOSE ? 36 : 25)) return false;
        return switch (rite()) {
            case PURIFY -> e instanceof Player && e.hasEffect(CorpsePoison.POISON);
            case BANISH -> e instanceof Mob m && Escort.valid(m) && Sealing.zombie(m) && m.hasEffect(Sealing.SEALED);
            case REPOSE -> e instanceof WanderingGhost ghost && ghost.availableTo(this) && (due==0 || ghost==reserved && ghost.inRitual());
            case BELL_RITE, PRAYER -> false;
        };
    }
    Item ingredient(int index) {
        if (rite()!=Rite.REPOSE) return material(index);
        return switch (index) {
            case 2 -> Gravestone.MONEY.get();
            case 3 -> OfferingPlate.PLATE.get().asItem();
            case 4 -> Economy.RICE_BOWL.get();
            default -> throw new IllegalArgumentException();
        };
    }
    static Item material(int index) {
        return switch (index) { case 2 -> CINNABAR.get(); case 3 -> SEAL.get(); case 4 -> RICE.get(); default -> BELL.get(); };
    }
    private int count(int index) {
        return (int)items.stream().filter(s->s.item().is(ingredient(index)) && !EscortBell.blessed(s.item())).count();
    }
    boolean inspect() {
        if (!stillValid(viewer)) return false;
        var world=(ServerLevel)viewer.level();
        var state=table.getBlockState();
        if (!(state.getBlock() instanceof OfferingTable t) || !t.altar || state.getValue(OfferingTable.PART)!=1) return false;
        items.clear(); targets.clear(); ding=null;
        for (int i=0;i<3;i++) {
            var pos=OfferingTable.section(center,state,i);
            if (!world.hasChunkAt(pos) || world.getBlockState(pos)!=state.setValue(OfferingTable.PART,i)
                    || !(world.getBlockEntity(pos) instanceof Offerings tray) || !world.mayInteract(viewer,pos)) return false;
            for (int j=0;j<3;j++) items.add(new Position(tray,j));
        }
        plate=null;
        int incense=0, candles=0, plates=0, rice=0;
        for (BlockPos at:BlockPos.betweenClosed(center.offset(-3,-2,-3),center.offset(3,2,3))) {
            if (!world.hasChunkAt(at)) continue;
            var s=world.getBlockState(at);
            if (rite()==Rite.REPOSE && s.is(OfferingPlate.PLATE.get()) && world.mayInteract(viewer,at)
                    && world.getBlockEntity(at) instanceof OfferingPlate.Contents dish) {
                plates++;
                if (dish.food().is(Economy.RICE_BOWL.get())) {
                    rice+=dish.portions();
                    if (plate==null) plate=dish;
                }
            }
            if (s.is(CANDLE.get()) && s.getValue(CandleBlock.LIT)) candles+=s.getValue(CandleBlock.CANDLES);
            if (s.getBlock() instanceof IncenseBlock && world.getBlockEntity(at) instanceof IncenseEntity burner
                    && world.mayInteract(viewer,at)) {
                int lit=burner.available(world,rite()==Rite.PRAYER);
                if (lit>incense) { incense=lit; ding=burner; }
            }
        }
        data.set(1,incense); data.set(2,candles);
        if (rite()==Rite.REPOSE) {
            data.set(3,count(2)); data.set(4,plates); data.set(5,rice);
        } else for (int i=2;i<=4;i++) data.set(i+1,count(i));
        if (rite()==Rite.PRAYER) data.set(6,CoinPouch.balance(viewer));
        else if (rite()==Rite.BELL_RITE) data.set(6,count(5));
        else {
            targets.addAll(world.getEntitiesOfClass(LivingEntity.class,new AABB(center).inflate(rite()==Rite.REPOSE ? 6 : 5),this::validTarget));
            targets.sort(Comparator.comparingDouble(e->e.distanceToSqr(center.getCenter())));
            if (due==0 && targets.stream().noneMatch(e->e.getUUID().equals(selected))) selected=targets.isEmpty()?null:targets.getFirst().getUUID();
            var target=targets.stream().filter(e->e.getUUID().equals(selected)).findFirst().orElse(null);
            data.set(6,target==null?0:targets.size());
            int id=target==null?0:target.getId(); data.set(8,id&65535); data.set(9,id>>>16);
        }
        return ready();
    }
    boolean ready() {
        for (int i=0;i<5;i++) if (data.get(i+1)<rite().cost[i]) return false;
        return data.get(6)>=(rite()==Rite.PRAYER ? Prayer.COST : 1);
    }
    @Override public boolean clickMenuButton(Player p,int button) {
        if (!stillValid(p) || center==null) return false;
        if (button==4 && due!=0) { cancel(); return true; }
        if (due!=0) return false;
        if ((button>=0 && button<3) || button==6 || button==7) {
            data.set(0,button==7 ? Rite.REPOSE.ordinal() : button==6 ? Rite.PRAYER.ordinal() : button);
            selected=null; inspect(); return true;
        }
        if (button==5 && !targets.isEmpty()) {
            int i=0;
            while (i<targets.size() && !targets.get(i).getUUID().equals(selected)) i++;
            selected=targets.get((i+1)%targets.size()).getUUID(); inspect(); return true;
        }
        UUID requested=selected;
        if (button!=3 || table.active!=null || !inspect()) return false;
        if (rite()==Rite.REPOSE) {
            if (!Objects.equals(requested,selected)) return false;
            var ghost=(WanderingGhost)target();
            if (!ghost.reserve(this)) return false;
            reserved=ghost;
        }
        table.active=this;
        due=viewer.level().getGameTime()+rite().time;
        data.set(7,rite().time);
        return true;
    }
    private LivingEntity target() {
        return targets.stream().filter(e->e.getUUID().equals(selected)).findFirst().orElseThrow();
    }
    private void cancel() {
        if (reserved!=null) { reserved.release(this); reserved=null; }
        if (table!=null && table.active==this) table.active=null;
        due=0; data.set(7,0);
    }
    @Override public void removed(Player p) { cancel(); super.removed(p); }
    @Override public void broadcastChanges() {
        if (center!=null) advance(viewer.level().getGameTime());
        super.broadcastChanges();
    }
    void advance(long now) {
        if (due!=0 && now>=due) {
            boolean prayer=rite()==Rite.PRAYER;
            if (table.active==this && inspect() && ding.spend((ServerLevel)viewer.level(),rite().cost[0],prayer,
                    () -> !prayer || CoinPouch.pay(viewer,Prayer.COST))) complete();
            else viewer.displayClientMessage(msg("interrupted"),true);
            cancel(); inspect();
        } else if (now>=checkAt) {
            checkAt=now+10;
            if (!inspect() && due!=0) { cancel(); viewer.displayClientMessage(msg("interrupted"),true); }
            if (due!=0) data.set(7,(int)(due-now));
        }
    }
    private void complete() {
        var world=(ServerLevel)viewer.level();
        for (int i=2;i<=(rite()==Rite.REPOSE ? 2 : 4);i++) {
            int needed=rite().cost[i];
            for (var item:items) if (needed>0 && item.item().is(ingredient(i))) { item.remove(); needed--; }
        }
        if (rite()==Rite.REPOSE) {
            plate.take();
            world.sendParticles(ParticleTypes.END_ROD,reserved.getX(),reserved.getY()+.8,reserved.getZ(),32,.25,.5,.25,.035);
            world.playSound(null,reserved.blockPosition(),net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                    net.minecraft.sounds.SoundSource.BLOCKS,.85f,1.2f);
            Commission.laidToRest(viewer,reserved);
            reserved.discard();
            viewer.giveExperiencePoints(5);
            viewer.getInventory().placeItemBackInInventory(new ItemStack(Items.BOWL));
        } else if (rite()==Rite.PRAYER) Prayer.grant(viewer);
        else if (rite()==Rite.BELL_RITE) {
            for (var s:items) if (s.item().is(BELL.get()) && !EscortBell.blessed(s.item())) {
                s.item().set(BLESSED.get(),true); s.tray.sync(); break;
            }
        } else {
            var victim=target();
            if (rite()==Rite.PURIFY) CorpsePoison.cure((Player)victim);
            else {
                int count=victim instanceof QingZombie ? 2+world.random.nextInt(2) : 1;
                victim.discard(); viewer.getInventory().placeItemBackInInventory(new ItemStack(RESIDUE.get(),count));
            }
        }
        world.sendParticles(ParticleTypes.WAX_ON,center.getX()+.5,center.getY()+1.2,center.getZ()+.5,28,.6,.3,.4,.04);
        viewer.displayClientMessage(msg("complete"),true);
    }
}
