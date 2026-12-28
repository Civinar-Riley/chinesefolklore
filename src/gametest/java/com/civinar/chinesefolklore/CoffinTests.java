package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import static com.civinar.chinesefolklore.CoffinBlock.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class CoffinTests {
    static Coffin place(GameTestHelper h,CoffinBlock block,boolean up) {
        for (int x=-2;x<=2;x++) for (int z=-2;z<=2;z++) h.setBlock(P.offset(x,-1,z),Blocks.STONE);
        var at=h.absolutePos(P); var w=h.getLevel();
        var state=block.defaultBlockState().setValue(UP,up).setValue(OPEN,true);
        w.setBlock(at,state,3); block.setPlacedBy(w,at,state,null,ItemStack.EMPTY);
        return (Coffin)w.getBlockEntity(at);
    }
    static Mob recruit(GameTestHelper h,Player p) {
        var mob=h.spawn(EntityType.HUSK,P.east());
        mob.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
        mob.getPersistentData().putString(ID+".origin","natural");
        var w=h.getLevel(); Sealing.bind(mob);
        h.assertTrue(Escort.get(w.getServer()).add(p,mob,w.getGameTime()),"recruit");
        return mob;
    }
    static Coffin nativeBody(ServerLevel w,BlockPos at,int left) {
        var c=(Coffin)w.getBlockEntity(at);
        var tag=new CompoundTag(); tag.putInt("OldSeal",left);
        c.loadWithComponents(tag,w.registryAccess()); c.checkDeadline(w);
        return c;
    }
    @GameTest(template="empty") public static void roundTrip(GameTestHelper h) {
        var w=h.getLevel(); var p=player(h); var c=place(h,BLACK.get(),false); var z=recruit(h,p);
        var id=z.getUUID(); long now=w.getGameTime();
        h.assertFalse(c.store(w,player(h)),"foreign owner");
        h.assertTrue(c.store(w,p) && z.isRemoved() && !c.empty(),"capture");
        h.assertTrue(c.seal(now) && c.until==now+7*Coffin.DAY && c.nail(now) && c.until==now+14*Coffin.DAY && !c.nail(now),"nail limit");
        var saved=c.saveWithoutMetadata(w.registryAccess());
        h.assertFalse(c.getUpdateTag(w.registryAccess()).getCompound("Body").contains("UUID"),"sent private data");
        c.loadWithComponents(saved,w.registryAccess());
        p.setShiftKeyDown(true); var bell=new ItemStack(Rites.BELL.get());
        bell.set(Rites.BLESSED.get(),true); p.setItemInHand(InteractionHand.MAIN_HAND,bell);
        c.interact(w,p,InteractionHand.MAIN_HAND);
        h.assertTrue(c.empty() && bell.getDamageValue()==1 && w.getEntity(id) instanceof Mob,"extract once");
        var m=(Mob)w.getEntity(id);
        h.assertTrue(Escort.controlled(m) && m.getItemBySlot(EquipmentSlot.HEAD).is(Items.GOLDEN_HELMET)
                && m.getPersistentData().getString(ID+".origin").equals("natural"),"identity, gear and provenance");
        Escort.get(w.getServer()).remove(p,m,false); h.succeed();
    }
    @GameTest(template="empty") public static void breakHead(GameTestHelper h) { broken(h,true); }
    @GameTest(template="empty") public static void breakFoot(GameTestHelper h) { broken(h,false); }
    static void broken(GameTestHelper h,boolean up) {
        var w=h.getLevel(); var p=player(h); var c=place(h,WARD.get(),up); var z=recruit(h,p);
        var at=c.getBlockPos(); var other=at.relative(axis(c.getBlockState()));
        h.assertTrue(c.store(w,p) && c.seal(w.getGameTime()) && c.until==Long.MAX_VALUE && !c.nail(w.getGameTime()),"permanent");
        w.destroyBlock(up?other:at,true);
        h.assertTrue(w.isEmptyBlock(at) && w.isEmptyBlock(other) && w.getEntity(z.getUUID()) instanceof Mob,"lost on break");
        var area=new AABB(at).inflate(3);
        h.assertTrue(w.getEntitiesOfClass(Mob.class,area,m->m.getUUID().equals(z.getUUID())).size()==1,"duplicate");
        var drops=w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area,m->m.getItem().is(WARD.get().asItem()));
        h.assertTrue(drops.size()==1 && !drops.getFirst().getItem().has(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA),"one empty drop");
        h.succeed();
    }
    @GameTest(template="empty") public static void fullParty(GameTestHelper h) {
        var w=h.getLevel(); var p=player(h); var c=place(h,RED.get(),true);
        nativeBody(w,c.getBlockPos(),6000);
        h.assertTrue(c.getBlockState().getValue(PAPER)==2,"torn paper");
        var ledger=Escort.get(w.getServer());
        for (int i=0;i<ChineseFolklore.PARTY_LIMIT.get();i++) recruit(h,p);
        p.setShiftKeyDown(true); var bell=new ItemStack(Rites.BELL.get()); bell.set(Rites.BLESSED.get(),true);
        p.setItemInHand(InteractionHand.MAIN_HAND,bell); c.interact(w,p,InteractionHand.MAIN_HAND);
        h.assertTrue(!c.empty() && bell.getDamageValue()==0 && c.sealed(w.getGameTime()),"failed extraction mutated state");
        ledger.command(p,Escort.Order.DISMISS,w.getGameTime()); h.succeed();
    }
    @GameTest(template="empty") public static void peeling(GameTestHelper h) {
        var w=h.getLevel(); var c=place(h,WOOD.get(),false); var p=player(h); var z=recruit(h,p); var now=w.getGameTime();
        h.assertTrue(c.store(w,p) && c.seal(now) && c.until==now+72000 && c.peel(now),"wood seal");
        h.runAfterDelay(55,()->h.assertTrue(!c.empty() && w.getEntity(z.getUUID())==null,"early wake"));
        h.runAfterDelay(62,()->{h.assertTrue(c.empty() && w.getEntity(z.getUUID())!=null,"3 second wake"); h.succeed();});
    }
    @GameTest(template="empty") public static void overdueReload(GameTestHelper h) {
        var w=h.getLevel(); var c=place(h,RED.get(),false); var p=player(h); var z=recruit(h,p);
        c.store(w,p); c.seal(w.getGameTime());
        var tag=c.saveWithoutMetadata(w.registryAccess());tag.putLong("Until",w.getGameTime()-1);
        c.loadWithComponents(tag,w.registryAccess()); c.checkDeadline(w); c.checkDeadline(w);
        h.assertTrue(c.empty() && w.getEntity(z.getUUID())!=null && c.getBlockState().getValue(OPEN),"reload extended deadline");h.succeed();
    }
    @GameTest(template="empty") public static void bedAndExclusions(GameTestHelper h) {
        var w=h.getLevel(); var c=place(h,WOOD.get(),false); var p=player(h); var head=c.getBlockPos().north();
        var state=w.getBlockState(head);
        h.assertTrue(state.isBed(w,head,p) && state.getRespawnPosition(EntityType.PLAYER,w,head,0).isPresent(),"respawn");
        var z=recruit(h,p); p.startSleeping(head);
        h.assertFalse(c.store(w,p),"sleeping player"); p.stopSleeping();
        z.getPersistentData().putBoolean(Escort.SUMMON,true); h.assertFalse(c.store(w,p),"summoned");
        z.getPersistentData().remove(Escort.SUMMON);
        h.assertTrue(c.store(w,p) && !state.isBed(w,head,p) && state.getRespawnPosition(EntityType.PLAYER,w,head,0).isEmpty(),"occupied bed");
        h.succeed();
    }
    @GameTest(template="empty") public static void allSixTemplates(GameTestHelper h) {
        var w=h.getLevel(); var settings=new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        for (String plan:java.util.List.of("west","pond","gallery")) for (String suffix:java.util.List.of("","_rear")) {
            var key=ChineseFolklore.id("mortuary/"+plan+suffix);
            var t=w.getStructureManager().get(key).orElseThrow();
            h.assertTrue(t.filterBlocks(P,settings,Blocks.CHEST).size()==1,"supply chest "+key);
            h.assertTrue(t.filterBlocks(P,settings,Fuzhou.TABLE.get()).size()>=1,"workshop "+key);
            h.assertTrue(t.filterBlocks(P,settings,Rites.DARK_ALTAR.get()).size()==3,"altar "+key);
            h.assertTrue(t.filterBlocks(P,settings,ROYAL.get()).size()==(suffix.isEmpty()?0:2),"back hall "+key);
            int fresh=0,torn=0,old=0;
            for (var b:java.util.List.of(WOOD.get(),BLACK.get(),RED.get())) for (var info:t.filterBlocks(P,settings,b)) {
                if (info.state().getValue(HEAD)) continue;
                int age=info.nbt().getInt("OldSeal");
                if (age<0) old++; else if (age<=Coffin.WARNING) torn++; else fresh++;
            }
            h.assertTrue(fresh==2 && torn==1 && old==1,"sleep states "+key);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void studyAndTrace(GameTestHelper h) {
        var p=player(h); var locked=WorkshopTests.table(p,Items.GLOWSTONE_DUST,2);
        locked.submit(Trace.REVEAL);
        h.assertTrue(locked.locked() && locked.limit()==0 && !locked.mastered(2),"unearned pattern");
        var hand=InteractionHand.MAIN_HAND; p.setItemInHand(hand,new ItemStack(Revelation.TOME.get()));
        Revelation.TOME.get().use(h.getLevel(),p,hand);
        h.assertTrue(Revelation.known(p) && p.getMainHandItem().isEmpty(),"unlock once");
        var table=WorkshopTests.table(p,Items.GLOWSTONE_DUST,2);
        h.assertTrue(table.pattern()==2 && !table.mastered(2) && table.limit()==2,"not mastered until traced");
        table.submit(Trace.REVEAL);
        h.assertTrue(table.mastered(2) && table.getSlot(4).getItem().is(Revelation.CHARM.get()),"revelation output");
        h.assertFalse(WorkshopTests.table(player(h),Items.GLOWSTONE_DUST,2).limit()>0,"shared unlock");
        h.succeed();
    }
    @GameTest(template="empty") public static void revealOnce(GameTestHelper h) {
        var w=h.getLevel(); var p=player(h); var hand=InteractionHand.MAIN_HAND;
        var charm=Revelation.CHARM.get(); p.setItemInHand(hand,new ItemStack(charm,2));
        var mob=h.spawn(Fuzhou.QING.get(),P.east());
        charm.use(w,p,hand);
        h.assertTrue(p.getMainHandItem().getCount()==2 && !p.getCooldowns().isOnCooldown(charm),"empty cast spent paper");
        mob.setInvisible(true); charm.use(w,p,hand);
        var glow=mob.getEffect(net.minecraft.world.effect.MobEffects.GLOWING);
        h.assertTrue(glow!=null && glow.getDuration()==400 && p.getMainHandItem().getCount()==1 && p.getCooldowns().isOnCooldown(charm),"reveal and cooldown");
        h.succeed();
    }
    @GameTest(template="empty") public static void coffinUpgrades(GameTestHelper h) {
        var w=h.getLevel();
        for (var base:java.util.List.of(BLACK.get(),RED.get())) {
            var slots=new java.util.ArrayList<ItemStack>();
            slots.add(new ItemStack(base));
            for (int i=0;i<4;i++) slots.add(new ItemStack(Rites.RESIDUE.get()));
            slots.add(new ItemStack(Items.COPPER_INGOT));slots.add(new ItemStack(Items.COPPER_INGOT));
            slots.add(new ItemStack(Fuzhou.SEAL.get()));slots.add(new ItemStack(Rites.CORD.get()));
            var input=net.minecraft.world.item.crafting.CraftingInput.of(3,3,slots);
            var r=w.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,input,w).orElseThrow();
            h.assertTrue(r.value().assemble(input,w.registryAccess()).is(WARD.get().asItem()),"nine slot upgrade");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void cancelledSpawn(GameTestHelper h) {
        var w=h.getLevel(); var c=place(h,BLACK.get(),true); var p=player(h); var z=recruit(h,p);
        var id=z.getUUID(); h.assertTrue(c.store(w,p),"capture before veto");
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.EntityJoinLevelEvent> veto=e->{
            if (id.equals(e.getEntity().getUUID())) e.setCanceled(true);
        };
        var bus=net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent.class,veto);
        try { w.destroyBlock(c.getBlockPos().above(),true); }
        finally { bus.unregister(veto); }
        var pending=w.getDataStorage().get(PendingReleases.FACTORY,PendingReleases.KEY);
        h.assertTrue(pending!=null && w.getEntity(id)==null,"failed spawn was not retained");
        var snapshot=pending.save(new CompoundTag(),w.registryAccess());
        PendingReleases.load(snapshot,w.registryAccess()).retry(w);
        pending.retry(w);
        h.assertTrue(w.getEntity(id) instanceof Mob && pending.save(new CompoundTag(),w.registryAccess())
                .getList("Pending",10).isEmpty(),"one retry after reload");
        h.succeed();
    }
    @GameTest(template="empty") public static void placement(GameTestHelper h) {
        var w=h.getLevel(); var p=player(h); var pos=h.absolutePos(P); var hand=InteractionHand.MAIN_HAND;
        p.setPos(pos.east(2).getCenter()); p.setYRot(180);
        for (var up:java.util.List.of(false,true)) {
            p.setShiftKeyDown(up);
            var hit=new net.minecraft.world.phys.BlockHitResult(pos.below().getCenter(),Direction.UP,pos.below(),false);
            w.setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);
            var item=new ItemStack(WOOD.get()); p.setItemInHand(hand,item);
            var context=new net.minecraft.world.item.context.BlockPlaceContext(p,hand,item,hit);
            var other=up?pos.above():pos.north();
            w.setBlock(other,Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(WOOD.get().getStateForPlacement(context)==null,"occupied second block");
            w.removeBlock(other,false);
            var result=((BlockItem)item.getItem()).place(context);
            h.assertTrue(result.consumesAction() && item.isEmpty() && pair(w.getBlockState(pos),w.getBlockState(other))
                    && w.getBlockState(pos).getValue(UP)==up,"orientation and cost");
            w.removeBlock(pos,false);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void refreshedWarning(GameTestHelper h) {
        var w=h.getLevel(); var c=place(h,WOOD.get(),false); var p=player(h); var z=recruit(h,p);
        long now=w.getGameTime(); c.store(w,p); c.seal(now); c.nail(now);
        c.until=now+Coffin.WARNING; c.checkDeadline(w);
        h.assertTrue(c.getBlockState().getValue(PAPER)==2,"half-day warning");
        h.assertTrue(c.seal(now) && c.until==now+6*Coffin.DAY && c.getBlockState().getValue(PAPER)==1,"refreshed reinforced duration");
        c.interact(w,p,InteractionHand.MAIN_HAND);
        h.assertTrue(c.getBlockState().getValue(OPEN) && c.sealed(now) && w.getEntity(z.getUUID())==null,"inspection woke occupant");
        h.succeed();
    }
}
