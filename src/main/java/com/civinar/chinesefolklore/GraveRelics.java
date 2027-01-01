package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.GraveSites.text;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.*;

@EventBusSubscriber(modid=ID)
public final class GraveRelics {
    static final DeferredBlock<LanternBlock> LAMP=BLOCKS.register("soul_guiding_lamp",()->new LanternBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_LANTERN).lightLevel(s->12)));
    static final DeferredItem<LampItem> LAMP_ITEM=ITEMS.register("soul_guiding_lamp",()->new LampItem(LAMP.get()));
    static final DeferredItem<Item> SLIPS=ITEMS.register("spirit_lot_tube",()->new Item(new Item.Properties().stacksTo(1)) {
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<net.minecraft.network.chat.Component> lines,TooltipFlag flag) {lines.add(text("slips_tip"));}
    });
    static final DeferredBlock<Block> CRYPT_MARKER=block("crypt_threshold",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)));
    private static final List<DeferredBlock<Memento>> MEMENTOS=new ArrayList<>();
    static {
        for(String kind:List.of("epitaph_rubbing","grave_paper_effigy","tomb_beast"))
            for(String route:List.of("reposed","plundered"))MEMENTOS.add(block(kind+"_"+route,()->new Memento(kind)));
    }
    static void register() {GraveMenu.register();}
    static Memento memento(int type,boolean rested) {return MEMENTOS.get(type*2+(rested?0:1)).get();}
    static boolean collectible(ItemStack s) {return MEMENTOS.stream().anyMatch(i->s.is(i.get().asItem()));}
    static int collectionCount(Player p) {int n=0;for(var s:p.getInventory().items)if(collectible(s))n+=s.getCount();if(collectible(p.getOffhandItem()))n+=p.getOffhandItem().getCount();return n;}
    static boolean exchange(Player p,boolean lamp) {
        if(collectionCount(p)<2)return false;
        recordCollection(p);
        int remaining=2;
        for(int i=0;i<p.getInventory().getContainerSize() && remaining>0;i++) {
            var s=p.getInventory().getItem(i);if(!collectible(s))continue;int n=Math.min(remaining,s.getCount());s.shrink(n);remaining-=n;
        }
        Trade.give(p,lamp?LAMP_ITEM.get():SLIPS.get(),1);return true;
    }
    static final class Memento extends Block {
        static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
        final String kind;
        Memento(String kind) {super(Properties.ofFullCopy(Blocks.TERRACOTTA).strength(.5f).noOcclusion());this.kind=kind;}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(FACING);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
        @Override protected BlockState rotate(BlockState s,Rotation r) {return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
        @Override protected BlockState mirror(BlockState s,Mirror m) {return s.setValue(FACING,m.mirror(s.getValue(FACING)));}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {
            return kind.equals("epitaph_rubbing")?box(2,0,2,14,2,14):kind.equals("tomb_beast")?box(3,0,3,13,12,13):box(4,0,4,12,14,12);
        }
    }
    static boolean hint(ServerLevel w,Player p,GraveSites.Site site) {
        if(site.done || !site.contains(p.blockPosition(),6))return false;
        var known=Handbook.knowledge(p);String key=w.dimension().location()+"/"+site.key+"/"+site.phase();var hints=known.getCompound("GraveHints");
        if(!hints.getBoolean(key)) {
            if(p.getInventory().countItem(INCENSE.get().asItem())<1) {p.displayClientMessage(text("need_incense"),true);return false;}
            Trade.take(p,INCENSE.get().asItem(),1);hints.putBoolean(key,true);known.put("GraveHints",hints);
        }
        String next=site.route==1?"hint_ritual":site.route==2?(site.event==2?"hint_reseal":"hint_fight"):(site.clues&1)==0?"hint_read":(site.clues&2)==0?"hint_scene":"hint_ready_"+site.event+"_"+site.variant;
        p.displayClientMessage(text(next),false);site.contributors.add(p.getUUID());GraveSites.get(w).setDirty();return true;
    }
    private record Guidance(WanderingGhost ghost,ItemStack lamp) {}
    static void recordCollection(Player p) {
        var known=Handbook.knowledge(p);int bits=known.getInt("GraveCollection");
        for(int i=0;i<MEMENTOS.size();i++)if(p.getInventory().countItem(MEMENTOS.get(i).get().asItem())>0)bits|=1<<i;
        known.putInt("GraveCollection",bits);if(bits==63)GraveSites.award(p,"grave_collector");
    }
    private static final Map<UUID,Guidance> guiding=new HashMap<>();
    static boolean guided(WanderingGhost ghost) {return ghost.guideOwner!=null;}
    static boolean holding(Player p,ItemStack s) {return (p.getMainHandItem()==s || p.getOffhandItem()==s) && s.is(LAMP_ITEM.get());}
    static boolean valid(Player p,Guidance g) {
        return p!=null && p.isAlive() && !p.isSpectator() && p.level()==g.ghost.level() && holding(p,g.lamp)
                && g.ghost.isAlive() && g.ghost.revealed() && !g.ghost.inRitual() && !g.ghost.isRemoved() && p.distanceToSqr(g.ghost)<=144;
    }
    static boolean guide(Player p,ItemStack lamp,WanderingGhost ghost) {
        if(!holding(p,lamp) || p.isSpectator() || !p.isAlive() || !ghost.isAlive() || !ghost.revealed() || ghost.inRitual()
                || ghost.festivalBound() || GraveSites.bound(ghost) || ghost.guideOwner!=null || p.distanceToSqr(ghost)>36)return false;
        var knowledge=Handbook.knowledge(p);
        if(knowledge.getInt("GraveLampFuel")<=0 && p.getInventory().countItem(INCENSE.get().asItem())<1) {p.displayClientMessage(text("need_incense"),true);return false;}
        stop(p.getUUID());
        if(knowledge.getInt("GraveLampFuel")<=0) {Trade.take(p,INCENSE.get().asItem(),1);knowledge.putInt("GraveLampFuel",1200);}
        guiding.put(p.getUUID(),new Guidance(ghost,lamp));ghost.guideOwner=p.getUUID();Sealing.stop(ghost);
        p.displayClientMessage(text("guiding"),true);GraveSites.contributed(ghost,p);return true;
    }
    static void stop(UUID id) {var old=guiding.remove(id);if(old!=null) {old.ghost.guideOwner=null;old.ghost.getNavigation().stop();}}
    static void stop(WanderingGhost ghost) {if(ghost.guideOwner!=null)stop(ghost.guideOwner);}
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e) {
        if(e.getEntity().level().isClientSide)return;var p=e.getEntity();var g=guiding.get(p.getUUID());
        if(g!=null) {
            if(!valid(p,g))stop(p.getUUID());
            else {
                var known=Handbook.knowledge(p);int fuel=known.getInt("GraveLampFuel");
                if(fuel<=0) {if(p.getInventory().countItem(INCENSE.get().asItem())>0) {Trade.take(p,INCENSE.get().asItem(),1);fuel=1200;}else {stop(p.getUUID());return;}}
                known.putInt("GraveLampFuel",fuel-1);
                if(p.tickCount%20==0 && p.level() instanceof ServerLevel w)w.sendParticles(ParticleTypes.SOUL,g.ghost.getX(),g.ghost.getY()+1,g.ghost.getZ(),2,.2,.3,.2,.01);
            }
        }
        if(p.tickCount%40==0)recordCollection(p);
    }
    @SubscribeEvent public static void hurt(LivingDamageEvent.Post e) {if(e.getEntity() instanceof WanderingGhost g && e.getNewDamage()>0)stop(g);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {stop(e.getEntity().getUUID());}
    @SubscribeEvent public static void stopped(ServerStoppedEvent e) {for(var who:List.copyOf(guiding.keySet()))stop(who);}
    static final class GuideGoal extends Goal {
        final WanderingGhost ghost;
        GuideGoal(WanderingGhost ghost) {this.ghost=ghost;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK,Flag.TARGET));}
        @Override public boolean canUse() {return guided(ghost);}
        @Override public boolean canContinueToUse() {return guided(ghost);}
        @Override public void tick() {
            var p=ghost.level().getPlayerByUUID(ghost.guideOwner);if(p==null)return;
            ghost.setTarget(null);ghost.getLookControl().setLookAt(p,20,20);
            if(ghost.tickCount%10==0) {if(ghost.distanceToSqr(p)>4)ghost.getNavigation().moveTo(p,.75);else ghost.getNavigation().stop();}
        }
    }
    static final class LampItem extends BlockItem {
        LampItem(Block b) {super(b,new Item.Properties().stacksTo(1));}
        @Override public InteractionResult interactLivingEntity(ItemStack s,Player p,LivingEntity target,InteractionHand hand) {
            if(!(target instanceof WanderingGhost ghost))return InteractionResult.PASS;
            if(p.level().isClientSide)return InteractionResult.SUCCESS;
            if(ghost.guideOwner!=null && ghost.guideOwner.equals(p.getUUID())) {stop(ghost);return InteractionResult.SUCCESS;}
            boolean ok=guide(p,s,ghost);if(!ok)p.displayClientMessage(text("guide_invalid"),true);return ok?InteractionResult.SUCCESS:InteractionResult.FAIL;
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<net.minecraft.network.chat.Component> lines,TooltipFlag flag) {lines.add(text("lamp_tip"));}
    }
}
