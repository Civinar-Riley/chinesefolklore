package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("chinese_folklore_graves")
@PrefixGameTestTemplate(false)
public class GraveEventTests {
    static GraveSites.Site site(GameTestHelper h,int event,boolean crypt) {
        var w=h.getLevel();var a=h.absolutePos(new BlockPos(4,42+event*16,4));
        for(int x=-3;x<=6;x++)for(int z=-3;z<=6;z++) {w.setBlock(a.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);for(int y=0;y<4;y++)w.setBlock(a.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}
        var s=new GraveSites.Site("test/"+a.asLong()+"/"+UUID.randomUUID(),new BoundingBox(a.getX()-3,a.getY()-1,a.getZ()-3,a.getX()+6,a.getY()+4,a.getZ()+6),a,a.south(2),true,crypt,event,event%3);
        w.setBlock(s.anchor,Gravestone.STONE.get().defaultBlockState(),3);w.setBlock(s.altar,Gravestone.STAND.get().defaultBlockState(),3);GraveSites.get(w).add(s);return s;
    }
    static FakePlayer player(GameTestHelper h,GraveSites.Site s) {
        var p=new FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),"grave_test"));h.getLevel().addNewPlayer(p);
        p.setPos(s.altar.getX()+.5,s.altar.getY(),s.altar.getZ()+1.5);p.setGameMode(GameType.SURVIVAL);return p;
    }
    static void supply(Player p,GraveSites.Site s) {GraveSites.price(s).forEach((item,n)->p.getInventory().add(new ItemStack(item,n)));}
    static int drops(GameTestHelper h,GraveSites.Site s,net.minecraft.world.level.ItemLike item) {return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(s.altar).inflate(6)).stream().map(ItemEntity::getItem).filter(i->i.is(item.asItem())).mapToInt(ItemStack::getCount).sum();}
    static void remove(Player p) {p.discard();}
    @GameTest(template="empty") public static void threeReposeRoutesThroughMenu(GameTestHelper h) {
        var w=h.getLevel();w.setDayTime(13000);
        for(int event=0;event<3;event++) {
            var s=site(h,event,true);var p=player(h,s);
            try {
                var stone=new GraveMenu(31,p.getInventory(),s,s.anchor);var altar=new GraveMenu(32,p.getInventory(),s,s.altar);
                h.assertTrue(stone.clickMenuButton(p,0) && !stone.clickMenuButton(p,1) && altar.clickMenuButton(p,1),"separate physical clues");supply(p,s);
                int incense=p.getInventory().countItem(INCENSE.get().asItem());
                h.assertTrue(altar.clickMenuButton(p,10+(event==2?0:s.variant)) && !s.done && p.getInventory().countItem(INCENSE.get().asItem())==incense,"start charged early");
                if(event==0)h.assertTrue(w.getEntity(s.target) instanceof WanderingGhost g && g.revealed() && GraveSites.calm(g),"on-site manifestation");
                s.due=w.getGameTime();GraveSites.get(w).tick(w);
                h.assertTrue(s.done && s.route==1 && p.getInventory().countItem(INCENSE.get().asItem())==0,"repose failed for "+event);
                h.assertTrue(drops(h,s,GraveRelics.memento(event,true))==1 && drops(h,s,Fuzhou.COIN.get())==32,"guaranteed reward "+event);
                h.assertTrue(drops(h,s,GraveRelics.LAMP_ITEM.get())+drops(h,s,GraveRelics.SLIPS.get())==1,"crypt relic guarantee");
                h.assertTrue(w.getBlockState(s.altar).getValue(Gravestone.RESULT)==1 && GraveSites.get(w).quiet(s.anchor),"visible and spawn outcome");
            }finally {remove(p);}
        }h.succeed();
    }
    @GameTest(template="empty") public static void threeDisturbanceRoutesRequireConfirmation(GameTestHelper h) {
        var w=h.getLevel();w.setDayTime(13000);
        for(int event=0;event<3;event++) {
            var s=site(h,event,false);var p=player(h,s);
            try {
                var menu=new GraveMenu(41,p.getInventory(),s,s.altar);
                h.assertFalse(menu.clickMenuButton(p,21),"forged confirmation");
                h.assertTrue(menu.clickMenuButton(p,20) && s.route==0 && menu.clickMenuButton(p,21),"two-step breach");
                var mob=(Mob)w.getEntity(s.target);h.assertTrue(mob!=null && mob.isAlive() && !GraveSites.calm(mob),"missing guardian");
                h.assertTrue(event==0?mob instanceof WanderingGhost:event==1?mob instanceof PaperDoll:mob instanceof QingZombie,"wrong guardian");
                mob.hurt(w.damageSources().playerAttack(p),1000);
                h.assertTrue(s.done && s.route==2 && drops(h,s,GraveRelics.memento(event,false))==1,"combat did not resolve");
                int before=drops(h,s,Fuzhou.COIN.get());GraveSites.get(w).finish(w,s);
                h.assertTrue(before==16 && drops(h,s,Fuzhou.COIN.get())==before && !menu.clickMenuButton(p,10),"duplicate core payout");
            }finally {remove(p);}
        }h.succeed();
    }
    @GameTest(template="empty") public static void wrongOfferingDaylightAndInterruptedRiteKeepInputs(GameTestHelper h) {
        var w=h.getLevel();var s=site(h,1,false);var p=player(h,s);
        try {
            var book=GraveSites.get(w);var menu=new GraveMenu(51,p.getInventory(),s,s.altar);book.investigate(p,s,1);book.investigate(p,s,2);supply(p,s);int count=p.getInventory().countItem(INCENSE.get().asItem());
            w.setDayTime(4000);h.assertFalse(menu.clickMenuButton(p,10+s.variant),"daytime encounter");w.setDayTime(13000);
            h.assertFalse(menu.clickMenuButton(p,10+(s.variant+1)%3),"wrong offering accepted");h.assertTrue(p.getInventory().countItem(INCENSE.get().asItem())==count,"wrong offering charge");
            h.assertTrue(menu.clickMenuButton(p,10+s.variant),"valid rite");p.setPos(p.position().add(100,0,0));book.tick(w);
            h.assertTrue(!s.done && s.route==0 && p.getInventory().countItem(INCENSE.get().asItem())==count,"interrupted offering lost");
            p.setPos(s.altar.getCenter().add(0,0,1));h.assertTrue(book.start(w,p,s,true),"could not change route after interruption");book.reset(w,s);
        }finally {remove(p);}h.succeed();
    }
    @GameTest(template="empty") public static void restartKeepsSiteTargetRewardsAndPersonalClaims(GameTestHelper h) {
        var w=h.getLevel();w.setDayTime(13000);var s=site(h,2,true);var a=player(h,s);var b=player(h,s);
        try {
            var book=GraveSites.get(w);book.investigate(a,s,1);book.investigate(b,s,2);h.assertTrue(book.start(w,a,s,true),"start");
            var copy=GraveSites.load(book.save(new CompoundTag(),w.registryAccess()),w.registryAccess());var restored=copy.sites.get(s.key);
            h.assertTrue(restored.target.equals(s.target) && restored.contributors.containsAll(Set.of(a.getUUID(),b.getUUID())) && restored.chamber,"active encounter snapshot");
            book.finish(w,s);int xp=a.totalExperience;book.deliver(a);book.deliver(b);
            h.assertTrue(a.totalExperience==xp+30 && b.totalExperience==30,"individual participation experience");
            copy=GraveSites.load(book.save(new CompoundTag(),w.registryAccess()),w.registryAccess());restored=copy.sites.get(s.key);int before=drops(h,s,Fuzhou.COIN.get());
            copy.finish(w,restored);copy.deliver(a);copy.deliver(b);
            h.assertTrue(restored.done && a.totalExperience==xp+30 && b.totalExperience==30 && drops(h,s,Fuzhou.COIN.get())==before,"restarted duplicate rewards");
            h.assertTrue(copy.at(s.anchor)==restored && copy.at(s.altar)==restored,"same natural place after reconstruction");
            if(w.getEntity(s.target)!=null)w.getEntity(s.target).discard();
        }finally {remove(a);remove(b);}h.succeed();
    }
    @GameTest(template="empty") public static void lotTubeChargesEachEffectiveStageOnce(GameTestHelper h) {
        var w=h.getLevel();var s=site(h,0,false);var p=player(h,s);
        try {
            p.getInventory().add(new ItemStack(INCENSE.get(),3));h.assertTrue(GraveRelics.hint(w,p,s) && GraveRelics.hint(w,p,s),"first hint");
            h.assertTrue(p.getInventory().countItem(INCENSE.get().asItem())==2,"reread charge");
            GraveSites.get(w).investigate(p,s,1);h.assertTrue(GraveRelics.hint(w,p,s),"second stage hint");
            var copy=p.getPersistentData().copy();p.getPersistentData().merge(copy);h.assertTrue(GraveRelics.hint(w,p,s) && p.getInventory().countItem(INCENSE.get().asItem())==1,"hint knowledge persistence");
            GraveSites.get(w).investigate(p,s,2);GraveRelics.hint(w,p,s);h.assertFalse(GraveRelics.hint(w,p,site(h,1,false)),"unpaid unrelated site hint");
        }finally {remove(p);}h.succeed();
    }
    @GameTest(template="empty") public static void lampUsesEitherHandAndOnlyActiveFuel(GameTestHelper h) {
        var w=h.getLevel();var s=site(h,0,false);var p=player(h,s);var other=player(h,s);
        try {
            var ghost=WanderingGhost.TYPE.get().create(w);ghost.moveTo(s.altar.getCenter().add(2,0,0));ghost.setNoAi(true);w.addFreshEntity(ghost);
            var lamp=new ItemStack(GraveRelics.LAMP_ITEM.get());p.setItemInHand(OFF_HAND,lamp);p.getInventory().add(new ItemStack(INCENSE.get()));
            h.assertFalse(GraveRelics.guide(p,lamp,ghost),"unrevealed soul");ghost.reveal(2400);
            h.assertTrue(GraveRelics.LAMP_ITEM.get().interactLivingEntity(lamp,p,ghost,OFF_HAND).consumesAction(),"offhand item entry");
            for(int i=0;i<100;i++)GraveRelics.tick(new PlayerTickEvent.Post(p));
            h.assertTrue(Handbook.knowledge(p).getInt("GraveLampFuel")==1100 && p.getInventory().countItem(INCENSE.get().asItem())==0 && !ghost.canAttack(other),"fuel or pacification");
            var second=WanderingGhost.TYPE.get().create(w);second.moveTo(ghost.position());second.reveal(2400);w.addFreshEntity(second);
            h.assertTrue(GraveRelics.guide(p,lamp,second) && !GraveRelics.guided(ghost),"single-soul replacement");
            p.setItemInHand(OFF_HAND,ItemStack.EMPTY);GraveRelics.tick(new PlayerTickEvent.Post(p));
            for(int i=0;i<50;i++)GraveRelics.tick(new PlayerTickEvent.Post(p));h.assertTrue(!GraveRelics.guided(second) && Handbook.knowledge(p).getInt("GraveLampFuel")==1100,"idle fuel drained");
            p.setItemInHand(MAIN_HAND,lamp);h.assertTrue(GraveRelics.guide(p,lamp,ghost),"main hand with saved fuel");ghost.hurt(w.damageSources().playerAttack(other),1);
            h.assertFalse(GraveRelics.guided(ghost),"attack did not interrupt");ghost.discard();second.discard();
        }finally {GraveRelics.stop(p.getUUID());remove(p);remove(other);}h.succeed();
    }
    @GameTest(template="empty") public static void ordinaryAndFestivalReservationsCannotBeStolen(GameTestHelper h) {
        var w=h.getLevel();var s=site(h,1,false);var p=player(h,s);var q=player(h,s);
        try {
            var lamp=new ItemStack(GraveRelics.LAMP_ITEM.get());p.setItemInHand(MAIN_HAND,lamp);p.getInventory().add(new ItemStack(INCENSE.get(),3));
            var ghost=WanderingGhost.TYPE.get().create(w);ghost.moveTo(s.altar.getCenter());ghost.reveal(2400);ghost.bindFestival(UUID.randomUUID(),s.anchor);w.addFreshEntity(ghost);
            h.assertFalse(GraveRelics.guide(p,lamp,ghost),"festival soul stolen");ghost.festival=null;ghost.getPersistentData().putString(GraveSites.BOUND,s.key);
            h.assertFalse(GraveRelics.guide(p,lamp,ghost),"encounter target stolen");ghost.getPersistentData().remove(GraveSites.BOUND);
            h.assertTrue(GraveRelics.guide(p,lamp,ghost),"normal soul");var qlamp=new ItemStack(GraveRelics.LAMP_ITEM.get());q.setItemInHand(MAIN_HAND,qlamp);q.getInventory().add(new ItemStack(INCENSE.get()));
            h.assertFalse(GraveRelics.guide(q,qlamp,ghost),"other player stole guided soul");GraveRelics.stop(ghost);ghost.discard();
        }finally {remove(p);remove(q);}h.succeed();
    }
    @GameTest(template="empty") public static void twoMementosChooseEitherRelic(GameTestHelper h) {
        var s=site(h,0,false);var p=player(h,s);
        try {
            p.getInventory().add(new ItemStack(GraveRelics.memento(0,true)));h.assertFalse(GraveRelics.exchange(p,true),"one memento accepted");
            p.setItemInHand(OFF_HAND,new ItemStack(GraveRelics.memento(2,false)));h.assertTrue(GraveRelics.exchange(p,true) && p.getInventory().countItem(GraveRelics.LAMP_ITEM.get())==1 && GraveRelics.collectionCount(p)==0,"mixed and offhand exchange");
            p.getInventory().add(new ItemStack(GraveRelics.memento(1,false),2));h.assertTrue(GraveRelics.exchange(p,false) && p.getInventory().countItem(GraveRelics.SLIPS.get())==1,"chosen lot tube");
            h.assertFalse(GraveRelics.exchange(p,false),"repeat unpaid exchange");
        }finally {remove(p);}h.succeed();
    }
    @GameTest(template="empty") public static void cryptTemplatesAndStairMouth(GameTestHelper h) {
        var w=h.getLevel();var c=w.getStructureManager().get(id("grave_crypt/single_chamber")).orElseThrow();var ps=new StructurePlaceSettings();
        h.assertTrue(c.filterBlocks(BlockPos.ZERO,ps,GraveRelics.CRYPT_MARKER.get()).size()==1,"crypt marker");
        h.assertTrue(c.filterBlocks(BlockPos.ZERO,ps,Blocks.JIGSAW).size()==1 && c.filterBlocks(BlockPos.ZERO,ps,CoffinBlock.WOOD.get()).size()==2,"crypt entry and coffin");
        h.assertTrue(c.filterBlocks(BlockPos.ZERO,ps,BLOCKS.getEntries().stream().filter(b->b.getId().getPath().equals("bluestone_stairs")).findFirst().orElseThrow().get()).size()==26,"nine-step stair with one solid entry landing");
        for(int n:new int[]{3,4,5}) {
            var t=w.getStructureManager().get(id("small_cemetery/"+n+"_crypt")).orElseThrow();var joints=t.filterBlocks(BlockPos.ZERO,ps,Blocks.JIGSAW);
            h.assertTrue(joints.size()==1 && joints.getFirst().nbt().getString("pool").equals(id("grave_crypt").toString()),"surface crypt connector "+n);
        }h.succeed();
    }
    @GameTest(template="empty") public static void oldNaturalGraveKeepsOneIdentityAndSelfBuiltHasNone(GameTestHelper h) {
        var w=h.getLevel();var a=h.absolutePos(new BlockPos(4,160,4));w.setBlock(a,Gravestone.STONE.get().defaultBlockState(),3);w.setBlock(a.east(2),Gravestone.STONE.get().defaultBlockState(),3);w.setBlock(a.south(),Gravestone.STAND.get().defaultBlockState(),3);
        var chunk=w.getChunkAt(a);var starts=new HashMap<>(chunk.getAllStarts());var refs=new HashMap<>(chunk.getAllReferences());var structure=w.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id("small_cemetery"));
        try {
            h.assertTrue(GraveSites.get(w).find(w,a)==null,"self-built grave got natural reward identity");
            var box=new BoundingBox(a.getX()-1,a.getY()-1,a.getZ()-1,a.getX()+4,a.getY()+3,a.getZ()+4);
            var start=new StructureStart(structure,chunk.getPos(),0,new PiecesContainer(List.of(new Room(box))));chunk.setStartForStructure(structure,start);chunk.addReferenceForStructure(structure,chunk.getPos().toLong());
            var outside=a.above(8);w.setBlock(outside,Gravestone.STONE.get().defaultBlockState(),3);
            h.assertTrue(start.getBoundingBox().isInside(outside) && GraveSites.get(w).find(w,outside)==null,"terrain blending halo acquired a natural reward identity");
            var site=GraveSites.get(w).find(w,a);h.assertTrue(site!=null && !site.chamber && GraveSites.get(w).find(w,a.east(2))==site,"legacy natural start identity");
            w.removeBlock(a,false);w.setBlock(a,Gravestone.STONE.get().defaultBlockState(),3);h.assertTrue(GraveSites.get(w).find(w,a)==site,"replacing marker reset site");
        }finally {chunk.setAllStarts(starts);chunk.setAllReferences(refs);}h.succeed();
    }
    private static final class Room extends StructurePiece {
        Room(BoundingBox b) {super(StructurePieceType.BURIED_TREASURE_PIECE,0,b);}
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag n) {}
        @Override public void postProcess(WorldGenLevel w,StructureManager m,ChunkGenerator g,RandomSource r,BoundingBox b,ChunkPos c,BlockPos p) {}
    }
    @GameTest(template="empty") public static void threeAdvancementsRequireActualMilestones(GameTestHelper h) {
        var w=h.getLevel();var s=site(h,1,false);
        var p=new FakePlayer(w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"grave_progress")) {
            private net.minecraft.server.PlayerAdvancements real;
            @Override public net.minecraft.server.PlayerAdvancements getAdvancements() {
                if(real==null)real=new net.minecraft.server.PlayerAdvancements(net.minecraft.util.datafix.DataFixers.getDataFixer(),w.getServer().getPlayerList(),w.getServer().getAdvancements(),java.nio.file.Path.of("verification-"+getUUID()+".json"),this);
                return real;
            }
        };
        w.addNewPlayer(p);p.setPos(s.altar.getCenter().add(0,0,1));
        try {
            var investigated=w.getServer().getAdvancements().get(id("grave_investigator"));var resolved=w.getServer().getAdvancements().get(id("grave_resolver"));var collection=w.getServer().getAdvancements().get(id("grave_collector"));
            h.assertTrue(investigated!=null && resolved!=null && collection!=null,"missing visible advancements");
            new GraveMenu(55,p.getInventory(),s,s.altar);
            h.assertFalse(p.getAdvancements().getOrStartProgress(investigated).isDone() || p.getAdvancements().getOrStartProgress(resolved).isDone(),"opening interface earned progress");
            GraveSites.get(w).investigate(p,s,1);h.assertTrue(p.getAdvancements().getOrStartProgress(investigated).isDone() && !p.getAdvancements().getOrStartProgress(resolved).isDone(),"investigation milestone");
            s.route=1;GraveSites.get(w).finish(w,s);GraveSites.get(w).deliver(p);h.assertTrue(p.getAdvancements().getOrStartProgress(resolved).isDone(),"resolution milestone");
            for(int event=0;event<3;event++)for(boolean rested:new boolean[]{true,false}) {
                p.getInventory().clearContent();p.getInventory().add(new ItemStack(GraveRelics.memento(event,rested)));GraveRelics.recordCollection(p);
                if(event<2 || rested)h.assertFalse(p.getAdvancements().getOrStartProgress(collection).isDone(),"incomplete collection earned milestone");
            }
            h.assertTrue(p.getAdvancements().getOrStartProgress(collection).isDone() && Handbook.knowledge(p).getInt("GraveCollection")==63,"collection history did not accumulate");
        }finally {remove(p);}h.succeed();
    }
    @GameTest(template="empty") public static void compassDiscardsCompletedGraveClue(GameTestHelper h) {
        var w=h.getLevel();var s=site(h,0,false);var p=player(h,s);
        try {
            var k=Handbook.knowledge(p);k.putString("graveClueKey",s.key);k.putLong("graveClue",s.anchor.asLong());
            h.assertTrue(Wayfinding.trail(p).kind()==6,"active grave clue ignored");s.done=true;GraveSites.get(w).setDirty();
            h.assertTrue(Wayfinding.trail(p).kind()!=6 && !k.contains("graveClueKey") && !k.contains("graveClue"),"completed grave remained targeted");
        }finally {remove(p);}h.succeed();
    }
    @GameTest(template="empty") public static void retryDoesNotReplaceUnloadedTarget(GameTestHelper h) {
        var w=h.getLevel();w.setDayTime(13000);var s=site(h,0,false);var p=player(h,s);
        try {
            var book=GraveSites.get(w);h.assertTrue(book.start(w,p,s,true),"start");var target=s.target;var data=book.save(new CompoundTag(),w.registryAccess());var restored=GraveSites.load(data,w.registryAccess());
            h.assertFalse(restored.start(w,p,restored.sites.get(s.key),true),"reloaded active target was spawned twice");
            h.assertTrue(restored.sites.get(s.key).target.equals(target),"saved target identity lost");book.reset(w,s);h.assertTrue(book.start(w,p,s,false)==false,"uninvestigated retry skipped clues");
        }finally {remove(p);}h.succeed();
    }
    @GameTest(template="empty") public static void sealedZombieCanBeReconfinedWithNail(GameTestHelper h) {
        var w=h.getLevel();w.setDayTime(13000);var s=site(h,2,false);var p=player(h,s);
        try {
            var book=GraveSites.get(w);p.getInventory().add(new ItemStack(Rites.NAIL.get()));h.assertTrue(book.start(w,p,s,true),"coffin breach");var mob=(Mob)w.getEntity(s.target);
            h.assertTrue(Sealing.bind(mob,p),"could not bind tomb zombie");book.tick(w);
            h.assertTrue(s.done && s.route==2 && mob.isRemoved() && p.getInventory().countItem(Rites.NAIL.get())==0 && drops(h,s,GraveRelics.memento(2,false))==1,"reconfinement resolution");
        }finally {remove(p);}h.succeed();
    }
    @GameTest(template="empty") public static void peacefulSupportsReposeAndRejectsDisturbance(GameTestHelper h) {
        var w=h.getLevel();var previous=w.getDifficulty();var s=site(h,0,false);var p=player(h,s);
        try {
            w.getServer().setDifficulty(Difficulty.PEACEFUL,true);w.setDayTime(13000);var book=GraveSites.get(w);book.investigate(p,s,1);book.investigate(p,s,2);supply(p,s);
            h.assertFalse(book.start(w,p,s,true),"peaceful combat route started");h.assertTrue(book.start(w,p,s,false),"peaceful repose refused");
            var soul=(WanderingGhost)w.getEntity(s.target);h.assertTrue(soul!=null && !soul.shouldDespawnInPeaceful(),"on-site soul despawns in peaceful");s.due=w.getGameTime();book.tick(w);h.assertTrue(s.done,"peaceful ritual did not finish");
        }finally {w.getServer().setDifficulty(previous,true);remove(p);}h.succeed();
    }
}
