package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.CoffinBlock.*;
import static com.civinar.chinesefolklore.Fuzhou.msg;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A confirmation belongs to one player, one pair of blocks and one price. */
final class KingRitual extends AbstractContainerMenu {
    static final Supplier<MenuType<KingRitual>> MENU=Fuzhou.MENUS.register("king_ritual",()->
            new MenuType<>(KingRitual::new,FeatureFlags.DEFAULT_FLAGS));
    static final int[] PRICE={8,4,1,4,32};
    static final int PAID=5, READY=6, WAIT=7, NIGHT=8;
    private final Player viewer;
    private final BlockPos site;
    private final boolean repeat;
    private final ServerLevel world;
    final ContainerData data=new SimpleContainerData(9);
    static void register() {}

    // The old templates all have seal=1. Reuse their existing properties so saved chunks
    // and all three rotated layouts start with three intact papers and both chains.
    static int step(BlockState s) {
        if (s.getValue(OPEN)) return s.getValue(PAPER)==0 ? 4 : 3;
        return switch (s.getValue(PAPER)) { case 1 -> 0; case 2 -> 1; default -> 2; };
    }
    static void setStep(ServerLevel w,BlockPos site,int step) {
        var s=w.getBlockState(site).setValue(OPEN,step>=3).setValue(PAPER,switch (step) {
            case 0,3 -> 1; case 1 -> 2; default -> 0;
        });
        w.setBlock(site,s,3); w.setBlock(site.above(),s.setValue(HEAD,true),3);
    }
    static boolean intact(ServerLevel w,BlockPos site,Player p) {
        if (!p.isAlive() || p.isSpectator() || p.level()!=w || !site.closerToCenterThan(p.position(),6)
                || !w.hasChunkAt(site) || !w.mayInteract(p,site) || !w.mayInteract(p,site.above())) return false;
        var s=w.getBlockState(site);
        return s.is(ROYAL.get()) && !s.getValue(HEAD) && s.getValue(UP)
                && w.getBlockState(site.above())==s.setValue(HEAD,true);
    }
    static boolean strongAxe(ItemStack stack) {
        return stack.is(ItemTags.AXES) && stack.getItem() instanceof TieredItem tool
                && !net.minecraft.world.level.block.Blocks.GOLD_BLOCK.defaultBlockState().is(tool.getTier().getIncorrectBlocksForDrops());
    }
    static void use(ServerLevel w,BlockPos site,Player p,InteractionHand hand) {
        if (!intact(w,site,p)) return;
        var book=KingTrials.get(w);
        if (book.at(site)!=null || book.calls.containsKey(site)) { p.displayClientMessage(msg("king_busy"),true); return; }
        var held=p.getItemInHand(hand);
        int step=step(w.getBlockState(site));
        boolean repeat=book.cleared.containsKey(site);
        if (!repeat && step<3) {
            if (held.isEmpty() && p.isShiftKeyDown()) {
                setStep(w,site,++step);
                w.playSound(null,site,SoundEvents.BOOK_PAGE_TURN,SoundSource.BLOCKS,1,.76f);
                w.sendParticles(ParticleTypes.WAX_ON,site.getX()+.5,site.getY()+1.4,site.getZ()+.5,10,.36,.36,.36,.06);
            }
            p.displayClientMessage(step==3?msg("king_chain"):msg("king_peel",3-step),true);
        } else if (!repeat && step==3) {
            if (!strongAxe(held)) { p.displayClientMessage(msg("king_chain"),true); return; }
            setStep(w,site,4);
            held.hurtAndBreak(1,p,LivingEntity.getSlotForHand(hand));
            w.playSound(null,site,SoundEvents.CHAIN_BREAK,SoundSource.BLOCKS,1,.68f);
            p.displayClientMessage(msg("king_lid"),true);
        } else if (p instanceof ServerPlayer sp) {
            sp.openMenu(new SimpleMenuProvider((id,inv,user)->new KingRitual(id,inv,site),msg("king_title")));
        }
    }
    KingRitual(int id,Inventory inv) { this(id,inv,null); }
    KingRitual(int id,Inventory inv,BlockPos site) {
        super(MENU.get(),id);
        viewer=inv.player; this.site=site;
        world=site==null?null:(ServerLevel)viewer.level();
        repeat=world!=null && KingTrials.get(world).cleared.containsKey(site);
        addDataSlots(data); if (world!=null) refresh();
    }
    @Override public ItemStack quickMoveStack(Player p,int index) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player p) { return viewer==p && (world==null || intact(world,site,p)); }
    static Item ingredient(int i) {
        return switch (i) {
            case 0 -> Rites.RESIDUE.get(); case 1 -> Fuzhou.SEAL.get(); case 2 -> Fuzhou.DOG_BLOOD.get();
            case 3 -> CINNABAR.get(); default -> Fuzhou.COIN.get();
        };
    }
    static int fullBottle(Player p) {
        for (int i=0;i<p.getInventory().getContainerSize();i++) {
            var stack=p.getInventory().getItem(i);
            if (stack.is(Fuzhou.DOG_BLOOD.get()) && Fuzhou.portions(stack)==4) return i;
        }
        return -1;
    }
    static int available(Player p,int i) {
        if (i==4) return CoinPouch.balance(p);
        if (i==2) return fullBottle(p)<0?0:1;
        return p.getInventory().countItem(ingredient(i));
    }
    static boolean canPay(Player p) {
        for (int i=0;i<PRICE.length;i++) if (available(p,i)<PRICE[i]) return false;
        return true;
    }
    static boolean pay(Player p) {
        if (!canPay(p) || !CoinPouch.pay(p,32)) return false;
        int slot=fullBottle(p);
        var inv=p.getInventory();
        inv.removeItem(slot,1);
        for (int i:new int[]{0,1,3}) Trade.take(p,ingredient(i),PRICE[i]);
        // A single full bottle may be in the off hand even when all 36 backpack slots are occupied.
        if (inv.getItem(slot).isEmpty()) inv.setItem(slot,new ItemStack(Items.GLASS_BOTTLE));
        else Trade.give(p,Items.GLASS_BOTTLE,1);
        return true;
    }
    private boolean refresh() {
        if (!stillValid(viewer)) return false;
        var book=KingTrials.get(world);
        long wait=book.cleared.getOrDefault(site,0L)-world.getGameTime();
        data.set(PAID,repeat?1:0); data.set(NIGHT,world.isNight()?1:0);
        data.set(WAIT,(int)Math.clamp((wait+19)/20,0,32767));
        boolean ready=world.getDifficulty()!=Difficulty.PEACEFUL && !book.calls.containsKey(site) && book.at(site)==null
                && repeat==book.cleared.containsKey(site) && (repeat?wait<=0 && world.isNight():step(world.getBlockState(site))==4);
        if (repeat) for (int i=0;i<PRICE.length;i++) {
            int count=available(viewer,i); data.set(i,count); ready&=count>=PRICE[i];
        }
        data.set(READY,ready?1:0); return ready;
    }
    @Override public void broadcastChanges() {
        if (world!=null && world.getGameTime()%10==0) refresh();
        super.broadcastChanges();
    }
    @Override public boolean clickMenuButton(Player p,int button) {
        if (button!=0 || world==null || viewer!=p || !refresh()) return false;
        long end=world.getGameTime()+(repeat?200:60);
        KingTrials.get(world).calls.put(site,new Call(site,p.getUUID(),end,repeat));
        world.playSound(null,site,CorpseKing.WAKE.get(),SoundSource.HOSTILE,1.15f,.88f);
        p.closeContainer(); return true;
    }
    record Call(BlockPos site,UUID player,long end,boolean paid) {
        boolean tick(ServerLevel w,KingTrials book,long now) {
            var p=w.getPlayerByUUID(player);
            if (p==null || !intact(w,site,p) || w.getDifficulty()==Difficulty.PEACEFUL || book.at(site)!=null
                    || paid!=book.cleared.containsKey(site) || (paid? !w.isNight() || now<book.cleared.get(site)
                    : step(w.getBlockState(site))!=4)) {
                if (p!=null) p.displayClientMessage(msg("interrupted"),true);
                return true;
            }
            if (now>=end) {
                if (!awaken(w,book,p,now)) p.displayClientMessage(msg("king_blocked"),true);
                return true;
            }
            if ((end-now)%10==0) {
                p.displayClientMessage(msg("king_count",(end-now+19)/20),true);
                w.playSound(null,site,SoundEvents.CHAIN_HIT,SoundSource.HOSTILE,.75f,.7f);
                w.sendParticles(ParticleTypes.DUST_PLUME,site.getX()+.5,site.getY()+.22,site.getZ()+.5,7,.48,.15,.48,.02);
            }
            return false;
        }
        boolean awaken(ServerLevel w,KingTrials book,Player p,long now) {
            if (!player.equals(p.getUUID()) || book.at(site)!=null || !intact(w,site,p)
                    || paid!=book.cleared.containsKey(site) || (paid ? !w.isNight() || book.cleared.get(site)>now || !canPay(p)
                    : step(w.getBlockState(site))!=4)) return false;
            var king=CorpseKing.TYPE.get().create(w); if (king==null) return false;
            var front=w.getBlockState(site).getValue(FACE).getOpposite();
            var spawn=findSpace(w,site,front,king,6);
            if (spawn==null) return false;
            king.moveTo(spawn.x,spawn.y,spawn.z,front.toYRot(),0);
            king.prepare(site,KING_HEALTH.get());
            if (!w.addFreshEntity(king)) return false;
            if (paid && !pay(p)) { king.discard(); return false; }
            book.start(new KingTrials.Fight(king.getUUID(),site),p,now);
            setStep(w,site,0);
            if (!p.isCreative()) king.setTarget(p);
            w.playSound(null,site,CorpseKing.WAKE.get(),SoundSource.HOSTILE,1.5f,1);
            return true;
        }
    }
    static Vec3 findSpace(ServerLevel w,BlockPos site,Direction front,Mob mob,int radius) {
        for (int ring=1;ring<=radius;ring++) for (int i=0;i<=2*ring;i++) {
            int side=(i%2==0?1:-1)*((i+1)/2);
            for (int face=0;face<4;face++) {
                var dir=Direction.from2DDataValue(front.get2DDataValue()+face);
                var at=site.relative(dir,ring).relative(dir.getClockWise(),side);
                if (!w.hasChunkAt(at) || !w.getWorldBorder().isWithinBounds(at)) continue;
                if (!w.getBlockState(at.below()).isFaceSturdy(w,at.below(),Direction.UP) || !w.getFluidState(at).isEmpty()) continue;
                var pos=Vec3.atBottomCenterOf(at);
                var box=mob.getDimensions(Pose.STANDING).makeBoundingBox(pos);
                if (w.noCollision(mob,box) && w.getEntities(mob,box,e->e instanceof LivingEntity && !e.isSpectator()).isEmpty()) return pos;
            }
        }
        return null;
    }
}
