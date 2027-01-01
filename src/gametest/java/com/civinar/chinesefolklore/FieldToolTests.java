package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.FieldTools.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class FieldToolTests {
    private static Player wielder(GameTestHelper h) {var p=player(h);p.setItemInHand(MAIN_HAND,new ItemStack(WHISK.get()));p.setYRot(0);p.setXRot(0);return p;}
    private static Player navigator(GameTestHelper h,int layer) {
        var p=player(h);p.setPos(p.position().add(0,100+80*layer,0));p.setItemInHand(MAIN_HAND,new ItemStack(Wayfinding.COMPASS.get()));return p;
    }
    private static <T extends Mob> T mob(GameTestHelper h,EntityType<T> type,Player p,double x,double y,double z) {
        h.getLevel().getChunkAt(BlockPos.containing(p.position().add(x,y,z)));
        var m=h.spawn(type,P);m.setNoAi(true);m.setPos(p.position().add(x,y,z));m.setDeltaMovement(Vec3.ZERO);return m;
    }
    @GameTest(template="empty") public static void recipesAndRepair(GameTestHelper h) {
        var whisk=craft(h,3,"minecraft:stick","minecraft:string","minecraft:string","minecraft:string","minecraft:white_wool","minecraft:string","minecraft:string");
        String p="peach_planks",c="minecraft:copper_ingot";var dial=craft(h,3,p,c,p,c,"minecraft:compass",c,p,c,p);
        h.assertTrue(whisk.is(WHISK.get()) && whisk.getMaxDamage()==200 && dial.is(Wayfinding.COMPASS.get()) && dial.getMaxDamage()==320,"survival recipes and durability");
        var owner=player(h);
        for(var stack:List.of(whisk,dial)) {
            stack.setDamageValue(100);var menu=new AnvilMenu(0,owner.getInventory());menu.getSlot(0).set(stack);
            menu.getSlot(1).set(new ItemStack(stack.is(WHISK.get())?Items.WHITE_WOOL:Items.COPPER_INGOT));
            var result=menu.getSlot(2).getItem();h.assertTrue(!result.isEmpty() && result.getDamageValue()==100-stack.getMaxDamage()/4,"anvil repair");
            h.assertFalse(RitualWeapons.blessed(result),"unnecessary consecration");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void sweepGeometry(GameTestHelper h) {
        var look=new Vec3(0,0,1);double side=Math.sqrt(3)*2;
        h.assertTrue(cone(look,new Vec3(side,0,2)) && cone(look,new Vec3(0,0,4)),"120 degrees and four blocks inclusive");
        h.assertFalse(cone(look,new Vec3(side+.01,0,2)) || cone(look,new Vec3(0,0,4.01)) || cone(look,new Vec3(0,0,-1)),"cone exceeded");h.succeed();
    }
    @GameTest(template="empty") public static void sweepProtectedAndCooldown(GameTestHelper h) {
        var p=wielder(h);var w=h.getLevel();var front=mob(h,EntityType.HUSK,p,0,0,2);var back=mob(h,EntityType.HUSK,p,0,0,-2);
        var cow=mob(h,EntityType.COW,p,1,0,2);var bound=mob(h,EntityType.HUSK,p,-1,0,2);Sealing.bind(bound);
        var king=mob(h,CorpseKing.TYPE.get(),p,1,0,3);var sword=p.getMainHandItem();
        h.assertTrue(useWhisk(w,p,MAIN_HAND) && front.getDeltaMovement().z>.4 && front.getHealth()==20,"non-damaging repulsion");
        h.assertTrue(back.getDeltaMovement().equals(Vec3.ZERO) && cow.getDeltaMovement().equals(Vec3.ZERO) && bound.getDeltaMovement().equals(Vec3.ZERO) && king.getDeltaMovement().equals(Vec3.ZERO),"friendly, sealed, boss or rear target hit");
        h.assertTrue(sword.getDamageValue()==1 && !useWhisk(w,p,MAIN_HAND),"sweep wear or duplicate use");
        for(int i=0;i<119;i++)p.getCooldowns().tick();h.assertFalse(useWhisk(w,p,MAIN_HAND),"short cooldown");
        p.getCooldowns().tick();h.assertTrue(useWhisk(w,p,MAIN_HAND) && sword.getDamageValue()==2,"six-second cooldown");h.succeed();
    }
    @GameTest(template="empty") public static void sweepWall(GameTestHelper h) {
        var p=wielder(h);var m=mob(h,EntityType.HUSK,p,0,0,3);
        for(int x=3;x<=5;x++)for(int y=1;y<=5;y++)h.setBlock(new BlockPos(x,y,6),Blocks.STONE);
        h.assertTrue(useWhisk(h.getLevel(),p,MAIN_HAND) && m.getDeltaMovement().equals(Vec3.ZERO),"whisk through wall");h.succeed();
    }
    @GameTest(template="empty") public static void sweepTeamAndCuring(GameTestHelper h) {
        var p=wielder(h);var other=player(h);var team=mob(h,EntityType.HUSK,p,0,0,2);Sealing.bind(team);new Escort().add(other,team,h.getLevel().getGameTime());
        var curing=mob(h,EntityType.ZOMBIE_VILLAGER,p,1,0,2);var n=curing.saveWithoutId(new CompoundTag());n.putInt("ConversionTime",300);curing.load(n);
        h.assertTrue(curing.isConverting() && useWhisk(h.getLevel(),p,MAIN_HAND) && team.getDeltaMovement().equals(Vec3.ZERO) && curing.getDeltaMovement().equals(Vec3.ZERO),"team or curing protection");h.succeed();
    }
    @GameTest(template="empty") public static void sweepDoesNotReveal(GameTestHelper h) {
        var p=wielder(h);var ghost=mob(h,WanderingGhost.TYPE.get(),p,0,0,2);
        h.assertTrue(useWhisk(h.getLevel(),p,MAIN_HAND) && ghost.getDeltaMovement().z>0 && !ghost.revealed(),"whisk incorrectly reveals ghosts");h.succeed();
    }
    @GameTest(template="empty") public static void cleanseSpiritOnly(GameTestHelper h) {
        var p=wielder(h);var spirit=mob(h,Fuzhou.QING.get(),p,0,0,2);
        for(var effect:List.of(MobEffects.MOVEMENT_SLOWDOWN,MobEffects.WEAKNESS,Sealing.FEAR))p.addEffect(new MobEffectInstance(effect,200),spirit);
        p.addEffect(new MobEffectInstance(MobEffects.POISON,200));CorpsePoison.infect(p);p.setShiftKeyDown(true);
        h.assertTrue(useWhisk(h.getLevel(),p,MAIN_HAND) && !p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !p.hasEffect(MobEffects.WEAKNESS) && !p.hasEffect(Sealing.FEAR),"spirit cleanse");
        h.assertTrue(p.hasEffect(MobEffects.POISON) && p.hasEffect(CorpsePoison.POISON) && p.getMainHandItem().getDamageValue()==2,"poison or wear changed");
        for(int i=0;i<299;i++)p.getCooldowns().tick();h.assertTrue(p.getCooldowns().isOnCooldown(WHISK.get()),"short cleanse cooldown");p.getCooldowns().tick();
        h.assertFalse(p.getCooldowns().isOnCooldown(WHISK.get()),"fifteen-second cooldown");h.succeed();
    }
    @GameTest(template="empty") public static void cleanseLeavesOrdinarySources(GameTestHelper h) {
        var p=wielder(h);p.setShiftKeyDown(true);var skeleton=mob(h,EntityType.SKELETON,p,0,0,2);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,200));p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,200),skeleton);p.addEffect(new MobEffectInstance(Sealing.FEAR,200));
        h.assertFalse(useWhisk(h.getLevel(),p,MAIN_HAND),"non-spirit cleanse");
        h.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && p.hasEffect(MobEffects.WEAKNESS) && p.hasEffect(Sealing.FEAR) && p.getMainHandItem().getDamageValue()==0 && !p.getCooldowns().isOnCooldown(WHISK.get()),"ordinary status erased or charged");h.succeed();
    }
    @GameTest(template="empty") public static void cleanseRestoresEarlierPotion(GameTestHelper h) {
        var p=wielder(h);var spirit=mob(h,Fuzhou.QING.get(),p,0,0,2);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,600,0));p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,100,2),spirit);
        p.setShiftKeyDown(true);h.assertTrue(useWhisk(h.getLevel(),p,MAIN_HAND),"mixed source cleanse");var effect=p.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        h.assertTrue(effect!=null && effect.getAmplifier()==0 && effect.getDuration()==600,"ordinary potion not restored");h.succeed();
    }
    @GameTest(template="empty") public static void cleanseRetainsLaterPotion(GameTestHelper h) {
        var p=wielder(h);var spirit=mob(h,Fuzhou.QING.get(),p,0,0,2);
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,100,3),spirit);p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,900,1));p.setShiftKeyDown(true);
        h.assertTrue(useWhisk(h.getLevel(),p,MAIN_HAND) && p.getEffect(MobEffects.WEAKNESS).getAmplifier()==1 && p.getEffect(MobEffects.WEAKNESS).getDuration()==900,"later ordinary source lost");h.succeed();
    }
    @GameTest(template="empty") public static void ineffectiveSpiritDoesNotEnableCleanse(GameTestHelper h) {
        var p=wielder(h);var spirit=mob(h,Fuzhou.QING.get(),p,0,0,2);p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,900,3));p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,100,0),spirit);p.setShiftKeyDown(true);
        h.assertFalse(useWhisk(h.getLevel(),p,MAIN_HAND),"ineffective spirit cast removed a potion");h.assertTrue(p.getEffect(MobEffects.WEAKNESS).getAmplifier()==3 && p.getMainHandItem().getDamageValue()==0,"ineffective cleanse charged");h.succeed();
    }
    @GameTest(template="empty") public static void backupAgesHiddenAndInfinite(GameTestHelper h) {
        var top=new MobEffectInstance(MobEffects.WEAKNESS,100,0);top.update(new MobEffectInstance(MobEffects.WEAKNESS,20,2));
        var aged=MobEffectInstance.load(MalignEffects.age((CompoundTag)top.save(),30));
        h.assertTrue(aged!=null && aged.getAmplifier()==0 && aged.getDuration()==70,"hidden potion duration");
        var infinite=new MobEffectInstance(MobEffects.WEAKNESS,-1,0);var saved=(CompoundTag)infinite.save();
        h.assertTrue(MobEffectInstance.load(MalignEffects.age(saved,999)).isInfiniteDuration(),"infinite effect expired");h.succeed();
    }
    @GameTest(template="empty") public static void provenanceSurvivesSavedPlayerData(GameTestHelper h) {
        var p=wielder(h);var spirit=mob(h,Fuzhou.QING.get(),p,0,0,2);p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,600));p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,100,2),spirit);
        var saved=p.getPersistentData().getCompound(MalignEffects.DATA).copy();var restored=wielder(h);restored.addEffect(MobEffectInstance.load((CompoundTag)p.getEffect(MobEffects.WEAKNESS).save()));restored.getPersistentData().put(MalignEffects.DATA,saved);restored.setShiftKeyDown(true);
        h.assertTrue(useWhisk(h.getLevel(),restored,MAIN_HAND) && restored.getEffect(MobEffects.WEAKNESS).getAmplifier()==0 && restored.getEffect(MobEffects.WEAKNESS).getDuration()==600,"provenance round trip");h.succeed();
    }
    @GameTest(template="empty") public static void removedProvenanceCannotClearNewPotion(GameTestHelper h) {
        var p=wielder(h);var spirit=mob(h,Fuzhou.QING.get(),p,0,0,2);p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,100),spirit);p.removeEffect(MobEffects.WEAKNESS);p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,600));p.setShiftKeyDown(true);
        h.assertFalse(useWhisk(h.getLevel(),p,MAIN_HAND),"stale provenance");h.assertTrue(p.hasEffect(MobEffects.WEAKNESS),"new potion cleared");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100) public static void compassRadiusAndNearest(GameTestHelper h) {
        var p=navigator(h,1);var w=h.getLevel();var far=mob(h,Fuzhou.QING.get(),p,0,0,32);far.setNoGravity(true);
        System.out.println("FOLKLORE_COMPASS_BOUNDARY_SETUP entityVisible="+(w.getEntity(far.getUUID())==far));
        // Chunk data can be present before its entities become queryable. Wait for that test precondition.
        h.startSequence().thenWaitUntil(()->h.assertTrue(w.getEntity(far.getUUID())==far,"boundary entity not tracked yet"))
                .thenExecute(()->{
                    var boundary=Wayfinding.evil(w,p);h.assertTrue(boundary.kind()==1 && boundary.bearing()==4,"32-block boundary: "+boundary+" distance="+p.distanceToSqr(far));
                    far.setPos(p.position().add(0,0,32.01));h.assertFalse(Wayfinding.evil(w,p).found(),"outside radius");
                    var cow=mob(h,EntityType.COW,p,0,0,1);var a=mob(h,Fuzhou.QING.get(),p,5,0,0);
                    var b=mob(h,Fuzhou.QING.get(),p,-8,0,0);h.assertTrue(Wayfinding.evil(w,p).bearing()==2 && cow.getHealth()==cow.getMaxHealth() && a.getHealth()==a.getMaxHealth() && b.getHealth()==b.getMaxHealth(),"nearest spirit selection");
                }).thenSucceed();
    }
    @GameTest(template="empty") public static void compassUsesThreeDimensionalRadius(GameTestHelper h) {
        var p=navigator(h,2);var m=mob(h,Fuzhou.QING.get(),p,24,24,0);
        h.assertFalse(Wayfinding.evil(h.getLevel(),p).found(),"cube corners outside sphere");m.setPos(p.position().add(0,32,0));h.assertTrue(Wayfinding.evil(h.getLevel(),p).found(),"vertical radius boundary");h.succeed();
    }
    @GameTest(template="empty") public static void compassSuccessCostAndCooldown(GameTestHelper h) {
        var p=navigator(h,3);mob(h,Fuzhou.QING.get(),p,1,0,0);var stack=p.getMainHandItem();
        h.assertTrue(Wayfinding.probe(h.getLevel(),p,MAIN_HAND) && stack.getDamageValue()==1 && !Wayfinding.probe(h.getLevel(),p,MAIN_HAND),"successful probe payment");
        for(int i=0;i<99;i++)p.getCooldowns().tick();h.assertFalse(Wayfinding.probe(h.getLevel(),p,MAIN_HAND),"short compass cooldown");p.getCooldowns().tick();
        h.assertTrue(Wayfinding.probe(h.getLevel(),p,MAIN_HAND) && stack.getDamageValue()==2,"five-second cooldown");h.succeed();
    }
    @GameTest(template="empty") public static void compassMissAndSwitchAreFree(GameTestHelper h) {
        var p=navigator(h,4);var s=p.getMainHandItem();var tool=Wayfinding.COMPASS.get();
        h.assertFalse(Wayfinding.probe(h.getLevel(),p,MAIN_HAND),"unknown target found");p.setShiftKeyDown(true);tool.use(h.getLevel(),p,MAIN_HAND);
        h.assertTrue(s.getOrDefault(Wayfinding.TRAIL.get(),false) && s.getDamageValue()==0 && !p.getCooldowns().isOnCooldown(tool),"switch searched or cost wear");
        tool.use(h.getLevel(),p,MAIN_HAND);h.assertFalse(s.getOrDefault(Wayfinding.TRAIL.get(),false),"switch back");h.succeed();
    }
    @GameTest(template="empty") public static void compassModePersistsOnStack(GameTestHelper h) {
        var s=new ItemStack(Wayfinding.COMPASS.get());s.set(Wayfinding.TRAIL.get(),true);s.setDamageValue(12);
        var loaded=ItemStack.parseOptional(h.getLevel().registryAccess(),(CompoundTag)s.save(h.getLevel().registryAccess()));
        h.assertTrue(loaded.getOrDefault(Wayfinding.TRAIL.get(),false) && loaded.getDamageValue()==12,"mode lost on item save");h.succeed();
    }
    @GameTest(template="empty") public static void compassUsesCluesWithoutLoading(GameTestHelper h) {
        var p=navigator(h,5);var w=h.getLevel();var destination=p.blockPosition().offset(200000,0,0);var chunk=new ChunkPos(destination);
        h.assertFalse(Wayfinding.trail(p).found(),"unexplored building located");Handbook.knowledge(p).putLong("templeClue",destination.asLong());
        var result=Wayfinding.trail(p);h.assertTrue(result.kind()==2 && result.bearing()==2 && w.getChunkSource().getChunkNow(chunk.x,chunk.z)==null,"clue query loaded distant terrain");
        Handbook.knowledge(p).putLong("mortuaryClue",p.blockPosition().west(100).asLong());h.assertTrue(Wayfinding.trail(p).kind()==3 && Wayfinding.trail(p).bearing()==6,"nearest known clue");h.succeed();
    }
    @GameTest(template="empty") public static void landmarksBoundedAndDeduplicated(GameTestHelper h) {
        var p=navigator(h,6);for(int i=0;i<140;i++)Wayfinding.remember(p,2,new BlockPos(i*1000,64,0));
        for(int i=0;i<10;i++)Wayfinding.remember(p,2,new BlockPos(139000,64,0));
        var list=Handbook.knowledge(p).getList(Wayfinding.LANDMARKS,Tag.TAG_COMPOUND);
        h.assertTrue(list.size()==128 && ((CompoundTag)list.get(0)).getLong("position")==new BlockPos(12000,64,0).asLong(),"unbounded or duplicated discoveries");h.succeed();
    }
    @GameTest(template="empty") public static void landmarksRespectDimension(GameTestHelper h) {
        var p=navigator(h,7);var list=new ListTag();var n=new CompoundTag();n.putString("dimension",Level.NETHER.location().toString());n.putInt("kind",2);n.putLong("position",p.blockPosition().asLong());list.add(n);Handbook.knowledge(p).put(Wayfinding.LANDMARKS,list);
        h.assertFalse(Wayfinding.trail(p).found(),"another dimension's landmark used");Wayfinding.remember(p,3,p.blockPosition());
        h.assertTrue(Wayfinding.trail(p).kind()==3 && Wayfinding.trail(p).bearing()==8,"local landmark or same-position hint");h.succeed();
    }
    @GameTest(template="empty") public static void discoversLoadedStructure(GameTestHelper h) {
        var w=h.getLevel();var p=navigator(h,8);var chunk=w.getChunkAt(p.blockPosition());
        var at=new BlockPos(chunk.getPos().getMinBlockX()+8,p.getBlockY(),chunk.getPos().getMinBlockZ()+8);
        var structure=w.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id("taoist_temple"));
        var starts=new HashMap<>(chunk.getAllStarts());
        var refs=new HashMap<Structure,it.unimi.dsi.fastutil.longs.LongSet>();
        chunk.getAllReferences().forEach((type,positions)->refs.put(type,new it.unimi.dsi.fastutil.longs.LongOpenHashSet(positions)));
        try {
            var box=new BoundingBox(at.getX()-4,at.getY()-4,at.getZ()-4,at.getX()+4,at.getY()+4,at.getZ()+4);
            var start=new StructureStart(structure,chunk.getPos(),0,new PiecesContainer(List.of(new Room(box))));
            chunk.setStartForStructure(structure,start);chunk.addReferenceForStructure(structure,chunk.getPos().toLong());
            p.setPos(at.getCenter());Wayfinding.discover(w,p);
            h.assertTrue(Wayfinding.trail(p).kind()==2,"entered loaded building not recorded");
        } finally {chunk.setAllStarts(starts);chunk.setAllReferences(refs);}
        h.succeed();
    }
    private static final class Room extends StructurePiece {
        Room(BoundingBox box) {super(StructurePieceType.BURIED_TREASURE_PIECE,0,box);}
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) {}
        @Override public void postProcess(WorldGenLevel w,StructureManager m,ChunkGenerator g,RandomSource r,BoundingBox b,ChunkPos c,BlockPos p) {}
    }
    @GameTest(template="empty") public static void idleCompassDoesNotSearch(GameTestHelper h) {
        var p=navigator(h,9);var s=p.getMainHandItem();for(int i=0;i<200;i++)s.inventoryTick(h.getLevel(),p,0,true);
        h.assertTrue(s.getDamageValue()==0 && !p.getCooldowns().isOnCooldown(Wayfinding.COMPASS.get()) && !Handbook.knowledge(p).contains(Wayfinding.LANDMARKS),"idle compass queried or consumed");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=50) public static void sweepPhysicalDistance(GameTestHelper h) {
        var p=wielder(h);p.setPos(p.position().add(0,40,0));
        for(int x=-2;x<=2;x++)for(int z=-2;z<=12;z++)h.getLevel().setBlock(p.blockPosition().offset(x,-1,z),Blocks.STONE.defaultBlockState(),3);
        var target=mob(h,EntityType.HUSK,p,0,0,2);target.setNoAi(false);target.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);target.setPersistenceRequired();
        target.setPos(target.getX(),p.blockPosition().getY(),target.getZ());target.setOnGround(true);var start=target.position();
        h.assertTrue(useWhisk(h.getLevel(),p,MAIN_HAND),"physical sweep");
        h.assertTrue(target.getDeltaMovement().z>.4,"initial impulse; los="+p.hasLineOfSight(target)+" valid="+repels(p,target)+" cone="+cone(p.getLookAngle(),target.position().subtract(p.position()))+" nearby="+h.getLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(4)).size());
        h.runAfterDelay(25,()->{double distance=Math.sqrt(Math.pow(target.getX()-start.x,2)+Math.pow(target.getZ()-start.z,2));System.out.println("FOLKLORE_WHISK_DISTANCE="+distance);h.assertTrue(distance>=2.6 && distance<=3.4,"expected about three blocks, got "+distance);h.succeed();});
    }
}
