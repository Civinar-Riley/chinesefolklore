package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.CanopyBed.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class CanopyBedTests {
    static void floor(GameTestHelper h,BlockState s) {for(int i=0;i<6;i++)h.getLevel().setBlock(section(h.absolutePos(P),s,i).below(),Blocks.STONE.defaultBlockState(),3);}
    static BlockState place(GameTestHelper h,int index,Direction face) {
        var b=ALL.get(index).get();var s=b.defaultBlockState().setValue(FACE,face);floor(h,s);
        h.getLevel().setBlock(h.absolutePos(P),s,3);b.setPlacedBy(h.getLevel(),h.absolutePos(P),s,player(h),new ItemStack(b));return s;
    }
    static void clear(GameTestHelper h) {h.getLevel().removeBlock(h.absolutePos(P),false);h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(5)).forEach(Entity::discard);}
    static InteractionResult use(GameTestHelper h,Player p,BlockPos at) {var s=h.getLevel().getBlockState(at);return s.useWithoutItem(h.getLevel(),p,new BlockHitResult(at.getCenter(),Direction.UP,at,false));}
    static BlockPlaceContext context(GameTestHelper h,Player p) {var pos=h.absolutePos(P);return new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),new BlockHitResult(Vec3.atBottomCenterOf(pos),Direction.UP,pos.below(),false));}
    @GameTest(template="empty") public static void sixMatchingBedRecipes(GameTestHelper h) {
        int n=0;for(String wood:List.of("peach","dark_oak"))for(String color:List.of("red","blue","white")) {
            var in=new ArrayList<String>();in.addAll(Collections.nCopies(2,"minecraft:"+color+"_bed"));in.addAll(Collections.nCopies(4,wood.equals("peach")?"peach_planks":"minecraft:dark_oak_planks"));in.addAll(Collections.nCopies(3,"minecraft:"+color+"_wool"));Collections.reverse(in);
            var result=FolkloreTests.craft(h,3,in.toArray(String[]::new));h.assertTrue(result.is(ALL.get(n++).get().asItem()) && result.getCount()==1,"matching colour recipe");
        }h.succeed();
    }
    @GameTest(template="empty") public static void rejectMixedBedColours(GameTestHelper h) {
        var items=List.of(Items.RED_BED,Items.BLUE_BED,PLANKS.get().asItem(),PLANKS.get().asItem(),PLANKS.get().asItem(),PLANKS.get().asItem(),Items.RED_WOOL,Items.RED_WOOL,Items.RED_WOOL);
        var input=net.minecraft.world.item.crafting.CraftingInput.of(3,3,items.stream().map(ItemStack::new).toList());
        h.assertTrue(h.getLevel().getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING).stream().noneMatch(r->r.value().matches(input,h.getLevel())),"mixed bed colours crafted");h.succeed();
    }
    @GameTest(template="empty") public static void allWoodsColoursAndFacingsPlace(GameTestHelper h) {
        var p=player(h);p.setPos(h.absolutePos(P).getCenter().add(5,0,5));
        for(var entry:ALL)for(var face:Direction.Plane.HORIZONTAL) {
            var s=entry.get().defaultBlockState().setValue(FACE,face);floor(h,s);p.setYRot(face.toYRot());p.setItemInHand(MAIN_HAND,new ItemStack(entry.get()));
            h.assertTrue(((BlockItem)entry.get().asItem()).place(context(h,p)).consumesAction() && p.getMainHandItem().isEmpty() && complete(h.getLevel(),h.absolutePos(P),s),"placement, consumption or direction");
            for(int i=0;i<18;i++)h.assertTrue(h.getLevel().getBlockEntity(section(h.absolutePos(P),s,i))==null,"bed created an idle entity");clear(h);
        }h.succeed();
    }
    @GameTest(template="empty") public static void anyBlockedSectionPreservesFurniture(GameTestHelper h) {
        var p=player(h);p.setPos(h.absolutePos(P).getCenter().add(5,0,5));p.setYRot(180);var b=ALL.get(0).get();var s=b.defaultBlockState().setValue(FACE,Direction.NORTH);floor(h,s);
        for(int i=1;i<18;i++) {
            var at=section(h.absolutePos(P),s,i);h.getLevel().setBlock(at,Blocks.STONE.defaultBlockState(),3);p.setItemInHand(MAIN_HAND,new ItemStack(b));
            h.assertTrue(!((BlockItem)b.asItem()).place(context(h,p)).consumesAction() && p.getMainHandItem().getCount()==1 && h.getLevel().getBlockState(at).is(Blocks.STONE) && h.getLevel().isEmptyBlock(h.absolutePos(P)),"obstruction lost or bed consumed: "+i);h.getLevel().removeBlock(at,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void sixSupportsRequired(GameTestHelper h) {
        var p=player(h);p.setPos(h.absolutePos(P).getCenter().add(5,0,5));p.setYRot(180);var b=ALL.get(5).get();var s=b.defaultBlockState().setValue(FACE,Direction.NORTH);
        for(int i=0;i<6;i++) {floor(h,s);h.getLevel().removeBlock(section(h.absolutePos(P),s,i).below(),false);p.setItemInHand(MAIN_HAND,new ItemStack(b));h.assertTrue(!((BlockItem)b.asItem()).place(context(h,p)).consumesAction() && p.getMainHandItem().getCount()==1,"missing floor accepted");}h.succeed();
    }
    @GameTest(template="empty") public static void everySectionReturnsOneBed(GameTestHelper h) {
        for(int index=0;index<6;index++)for(int i=0;i<18;i++) {
            var s=place(h,index,Direction.NORTH);h.getLevel().destroyBlock(section(h.absolutePos(P),s,i),true);
            var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(5));
            h.assertTrue(drops.stream().filter(e->e.getItem().is(s.getBlock().asItem())).mapToInt(e->e.getItem().getCount()).sum()==1,"bed drop lost or duplicated");
            for(int j=0;j<18;j++)h.assertTrue(!h.getLevel().getBlockState(section(h.absolutePos(P),s,j)).is(s.getBlock()),"orphaned section");drops.forEach(Entity::discard);
        }h.succeed();
    }
    @GameTest(template="empty") public static void removedSupportReturnsOneBed(GameTestHelper h) {
        for(var face:Direction.Plane.HORIZONTAL)for(int i=0;i<6;i++) {var s=place(h,1,face);h.getLevel().destroyBlock(section(h.absolutePos(P),s,i).below(),true);
            var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(5));h.assertTrue(drops.stream().filter(e->e.getItem().is(s.getBlock().asItem())).mapToInt(e->e.getItem().getCount()).sum()==1,"support drop duplicated");clear(h);
        }h.succeed();
    }
    @GameTest(template="empty") public static void twoIndependentSleepingPositions(GameTestHelper h) {
        var s=place(h,0,Direction.NORTH);var root=h.absolutePos(P);var a=h.spawn(EntityType.VILLAGER,P);var b=h.spawn(EntityType.VILLAGER,P);
        var left=section(root,s,4);var right=section(root,s,5);a.startSleeping(left);b.startSleeping(right);
        h.assertTrue(a.isSleeping() && b.isSleeping() && occupied(h.getLevel(),left) && occupied(h.getLevel(),right),"two sleepers could not share bed");a.stopSleeping();
        h.assertTrue(!occupied(h.getLevel(),left) && occupied(h.getLevel(),right) && b.isSleeping(),"one wake disturbed other side");b.stopSleeping();h.succeed();
    }
    @GameTest(template="empty") public static void twoServerPlayersWakeIndependently(GameTestHelper h) {
        var s=place(h,5,Direction.SOUTH);var root=h.absolutePos(P);
        var a=new net.neoforged.neoforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),"bed_left"));
        var b=new net.neoforged.neoforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),"bed_right"));
        h.getLevel().addNewPlayer(a);h.getLevel().addNewPlayer(b);
        try {
            a.startSleeping(section(root,s,4));b.startSleeping(section(root,s,5));
            h.assertTrue(a.isSleeping() && b.isSleeping() && occupied(h.getLevel(),section(root,s,4)) && occupied(h.getLevel(),section(root,s,5)),"two server players could not occupy separate pillows");
            a.stopSleepInBed(true,true);h.assertTrue(!a.isSleeping() && b.isSleeping() && !occupied(h.getLevel(),section(root,s,4)),"one player waking disturbed other");
            h.getLevel().destroyBlock(section(root,s,16),true);h.assertTrue(!b.isSleeping() && !occupied(h.getLevel(),section(root,s,5)),"dismantling did not wake server player");
        }finally {
            if(a.isSleeping())a.stopSleepInBed(true,true);if(b.isSleeping())b.stopSleepInBed(true,true);
            h.getLevel().removePlayerImmediately(a,Entity.RemovalReason.DISCARDED);h.getLevel().removePlayerImmediately(b,Entity.RemovalReason.DISCARDED);
        }h.succeed();
    }
    @GameTest(template="empty") public static void occupiedSideRejectsThirdSleeper(GameTestHelper h) {
        var s=place(h,0,Direction.NORTH);var root=h.absolutePos(P);var v=h.spawn(EntityType.VILLAGER,P);v.startSleeping(section(root,s,4));var p=player(h);
        use(h,p,section(root,s,12));h.assertTrue(!p.isSleeping() && v.isSleeping(),"occupied side reused");use(h,p,section(root,s,13));
        h.assertTrue(p.isSleeping() && p.getSleepingPos().filter(section(root,s,5)::equals).isPresent(),"opposite canopy did not choose other pillow");p.stopSleepInBed(true,true);v.stopSleeping();h.succeed();
    }
    @GameTest(template="empty") public static void everyPartSelectsItsOwnSide(GameTestHelper h) {
        for(var face:Direction.Plane.HORIZONTAL) {var s=place(h,2,face);var root=h.absolutePos(P);var p=player(h);
            for(int i=0;i<18;i++) {use(h,p,section(root,s,i));h.assertTrue(p.getSleepingPos().filter(section(root,s,4+i%2)::equals).isPresent(),"wrong pillow from section "+i);p.stopSleepInBed(true,true);}clear(h);
        }h.succeed();
    }
    @GameTest(template="empty") public static void dismantlingWakesBothSleepers(GameTestHelper h) {
        var s=place(h,4,Direction.NORTH);var a=h.spawn(EntityType.VILLAGER,P);var b=h.spawn(EntityType.VILLAGER,P);a.startSleeping(section(h.absolutePos(P),s,4));b.startSleeping(section(h.absolutePos(P),s,5));
        h.getLevel().destroyBlock(section(h.absolutePos(P),s,17),true);h.assertTrue(!a.isSleeping() && !b.isSleeping(),"dismantling left sleepers");h.succeed();
    }
    @GameTest(template="empty") public static void departureLeavesNoOccupancy(GameTestHelper h) {
        var s=place(h,3,Direction.NORTH);var at=section(h.absolutePos(P),s,4);var a=h.spawn(EntityType.VILLAGER,P);a.startSleeping(at);a.discard();
        h.assertTrue(!occupied(h.getLevel(),at) && !h.getLevel().getBlockState(at).hasProperty(BedBlock.OCCUPIED),"stale saved occupancy");var p=player(h);use(h,p,at);h.assertTrue(p.isSleeping(),"departed sleeper still occupied");p.stopSleepInBed(true,true);h.succeed();
    }
    @GameTest(template="empty") public static void spectatorAndIncompleteBedCannotSleep(GameTestHelper h) {
        var s=place(h,0,Direction.NORTH);var root=h.absolutePos(P);var spec=h.makeMockPlayer(GameType.SPECTATOR);h.assertTrue(use(h,spec,root)==InteractionResult.FAIL && !spec.isSleeping(),"spectator slept");
        var part=section(root,s,17);h.getLevel().setBlock(part,Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
        h.assertTrue(!complete(h.getLevel(),root,s),"incomplete bed accepted");h.succeed();
    }
    @GameTest(template="empty") public static void safeRespawnBothSidesAllDirections(GameTestHelper h) {
        for(var face:Direction.Plane.HORIZONTAL) {var s=place(h,0,face);var root=h.absolutePos(P);
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)h.getLevel().setBlock(root.offset(x,-1,z),Blocks.STONE.defaultBlockState(),3);
            for(int i=4;i<=5;i++) {var head=section(root,s,i);var hs=h.getLevel().getBlockState(head);var result=hs.getRespawnPosition(EntityType.PLAYER,h.getLevel(),head,0);
                h.assertTrue(result.isPresent() && h.getLevel().noCollision(EntityType.PLAYER.getDimensions().makeBoundingBox(result.orElseThrow().position())),"unsafe or missing respawn");
                int side=(int)Math.round(result.orElseThrow().position().subtract(root.getX()+.5,root.getY(),root.getZ()+.5).dot(Vec3.atLowerCornerOf(face.getClockWise().getNormal())));h.assertTrue(side==(i==4?-1:2),"wrong preferred side");
            }clear(h);
        }h.succeed();
    }
    @GameTest(template="empty") public static void blockedRespawnRejected(GameTestHelper h) {
        var s=place(h,0,Direction.NORTH);var root=h.absolutePos(P);
        for(int x=-1;x<=2;x++)for(int z=-3;z<=1;z++)if(x==-1 || x==2 || z==-3 || z==1)for(int y=0;y<3;y++)h.getLevel().setBlock(root.offset(x,y,z),Blocks.STONE.defaultBlockState(),3);
        var head=section(root,s,4);h.assertTrue(h.getLevel().getBlockState(head).getRespawnPosition(EntityType.PLAYER,h.getLevel(),head,0).isEmpty(),"respawn inside blocked surroundings");h.succeed();
    }
    @GameTest(template="empty") public static void pendingCleanupPersistsAllEighteenParts(GameTestHelper h) {
        var data=new PendingStorageRemoval();var s=place(h,5,Direction.EAST);var root=h.absolutePos(P);for(int i=0;i<18;i++)data.keep(section(root,s,i),s.setValue(PART,i));
        var copy=PendingStorageRemoval.load(data.save(new CompoundTag(),h.getLevel().registryAccess()),h.getLevel().registryAccess());for(int i=0;i<18;i++)h.assertTrue(copy.contains(section(root,s,i),s.setValue(PART,i)),"pending section lost");
        h.getLevel().setBlock(section(root,s,17),Blocks.DIAMOND_BLOCK.defaultBlockState(),3);copy.retry(h.getLevel());h.assertTrue(h.getLevel().getBlockState(section(root,s,17)).is(Blocks.DIAMOND_BLOCK),"cleanup removed unrelated replacement");h.succeed();
    }
    @GameTest(template="empty") public static void pendingSectionDoesNotDropSecondBed(GameTestHelper h) {
        var s=place(h,0,Direction.NORTH);var root=h.absolutePos(P);var at=section(root,s,17);PendingStorageRemoval.keep(h.getLevel(),at,s.setValue(PART,17));h.getLevel().destroyBlock(at,true);
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(root).inflate(5)).stream().noneMatch(e->e.getItem().is(s.getBlock().asItem())),"pending bed dropped twice");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=200) public static void dangerousDimensionExplodesWholeBed(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(Level.NETHER);var pos=new BlockPos(12064,72,12064);var b=ALL.get(0).get();var s=b.defaultBlockState().setValue(FACE,Direction.NORTH);
        for(int i=0;i<18;i++)w.getChunkAt(section(pos,s,i));
        for(int i=0;i<6;i++)w.setBlock(section(pos,s,i).below(),Blocks.STONE.defaultBlockState(),3);
        w.setBlock(pos,s,3);b.setPlacedBy(w,pos,s,null,new ItemStack(b));
        var p=new net.neoforged.neoforge.common.util.FakePlayer(w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"bed_dimension"));p.setPos(pos.getCenter());
        s.useWithoutItem(w,p,new BlockHitResult(pos.getCenter(),Direction.UP,pos,false));
        for(int i=0;i<18;i++)h.assertTrue(!w.getBlockState(section(pos,s,i)).is(b),"dangerous dimension left a bed section");
        h.assertTrue(p.getRespawnPosition()==null,"dangerous bed set spawn");h.succeed();
    }
    @GameTest(template="empty") public static void staticCollisionAndTransforms(GameTestHelper h) {
        for(var entry:ALL)for(var face:Direction.Plane.HORIZONTAL) {var s=entry.get().defaultBlockState().setValue(FACE,face);
            h.assertTrue(s.getPistonPushReaction()==PushReaction.BLOCK && !s.isRandomlyTicking() && !s.hasBlockEntity(),"idle ticking or movable bed");
            for(int i=0;i<18;i++) {var part=s.setValue(PART,i);var at=section(h.absolutePos(P),s,i);h.assertTrue(!part.isSuffocating(h.getLevel(),at) && part.getShape(h.getLevel(),at).bounds().maxY<=1,"bad shape");
                h.assertTrue(part.mirror(Mirror.LEFT_RIGHT).mirror(Mirror.LEFT_RIGHT)==part && part.rotate(Rotation.CLOCKWISE_90).rotate(Rotation.COUNTERCLOCKWISE_90)==part,"transform round trip");}
        }h.succeed();
    }
}
