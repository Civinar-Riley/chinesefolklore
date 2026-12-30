package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.OfferingTable.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class LongTableTests {
    static OfferingTable block(boolean dark) {return (dark?Rites.DARK_BENCH:Rites.PEACH_BENCH).get();}
    static BlockState place(GameTestHelper h,boolean dark,Direction face) {
        var b=block(dark);var s=b.defaultBlockState().setValue(FACE,face);var w=h.getLevel();var pos=h.absolutePos(P);
        for(int i=1;i<=2;i++)w.setBlock(section(pos,s,i).below(),Blocks.STONE.defaultBlockState(),3);
        w.setBlock(pos,s,3);b.setPlacedBy(w,pos,s,player(h),new ItemStack(b));return s;
    }
    static Offerings tray(GameTestHelper h,BlockState s,int part) {return (Offerings)h.getLevel().getBlockEntity(section(h.absolutePos(P),s,part));}
    static Vec3 hit(BlockPos at,BlockState s,int slot) {return Vec3.atBottomCenterOf(at).add(s.getValue(FACE).getClockWise().getStepX()*(slot-1)/3.,.875,s.getValue(FACE).getClockWise().getStepZ()*(slot-1)/3.);}
    static ItemInteractionResult use(GameTestHelper h,Player p,BlockState s,int part,int slot,InteractionHand hand) {
        var at=section(h.absolutePos(P),s,part);return h.getLevel().getBlockState(at).useItemOn(p.getItemInHand(hand),h.getLevel(),p,hand,new BlockHitResult(hit(at,s,slot),Direction.UP,at,false));
    }
    static BlockPlaceContext context(GameTestHelper h,Player p) {var at=h.absolutePos(P);return new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),new BlockHitResult(Vec3.atBottomCenterOf(at),Direction.UP,at.below(),false));}
    static List<ItemEntity> drops(GameTestHelper h) {return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(4));}
    static void clear(GameTestHelper h) {h.getLevel().removeBlock(h.absolutePos(P),false);drops(h).forEach(Entity::discard);}
    @GameTest(template="empty") public static void twoTablesAndTwoAltarUpgrades(GameTestHelper h) {
        for(String wood:List.of("peach","dark_oak")) {
            String planks=wood.equals("peach")?"peach_planks":"minecraft:dark_oak_planks";
            var out=FolkloreTests.craft(h,3,planks,planks,planks,planks,planks,planks,"minecraft:stick","","minecraft:stick");
            h.assertTrue(out.is(block(wood.equals("dark_oak")).asItem()) && out.getCount()==1,"long table recipe");
            out=FolkloreTests.craft(h,2,"minecraft:red_carpet",planks,planks,wood+"_long_table");
            h.assertTrue(out.is((wood.equals("peach")?Rites.PEACH_ALTAR:Rites.DARK_ALTAR).get().asItem()) && out.getCount()==1,"altar upgrade");
        }h.succeed();
    }
    @GameTest(template="empty") public static void upgradesRejectStoredDisplays(GameTestHelper h) {
        for(String wood:List.of("peach","dark_oak")) {
            var recipe=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(id(wood+"_altar")).orElseThrow().value();
            var input=new ArrayList<ItemStack>();for(var ingredient:recipe.getIngredients())input.add(ingredient.getItems()[0].copy());
            h.assertTrue(recipe.matches(CraftingInput.of(2,2,input),h.getLevel()),"empty upgrade refused");
            var table=input.stream().filter(s->s.getItem() instanceof BlockItem b && b.getBlock() instanceof OfferingTable).findFirst().orElseThrow();
            table.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(WeaponRackTests.heirloom(h))));
            h.assertFalse(recipe.matches(CraftingInput.of(2,2,input),h.getLevel()),"container upgrade swallowed display");
            table.remove(DataComponents.CONTAINER);var data=new CompoundTag();var items=new ListTag();items.add(new CompoundTag());data.put("Items",items);table.set(DataComponents.BLOCK_ENTITY_DATA,CustomData.of(data));
            h.assertFalse(recipe.matches(CraftingInput.of(2,2,input),h.getLevel()),"legacy upgrade swallowed display");
        }h.succeed();
    }
    @GameTest(template="empty") public static void supportedPlacementAllDirections(GameTestHelper h) {
        var p=player(h);p.setPos(h.absolutePos(P).getCenter().add(4,0,4));
        for(boolean dark:new boolean[]{false,true})for(var face:Direction.Plane.HORIZONTAL) {
            var b=block(dark);var s=b.defaultBlockState().setValue(FACE,face);p.setYRot(face.getOpposite().toYRot());
            for(int i=1;i<=2;i++)h.getLevel().setBlock(section(h.absolutePos(P),s,i).below(),Blocks.STONE.defaultBlockState(),3);
            p.setItemInHand(MAIN_HAND,new ItemStack(b));
            h.assertTrue(((BlockItem)b.asItem()).place(context(h,p)).consumesAction() && p.getMainHandItem().isEmpty() && b.complete(h.getLevel(),h.absolutePos(P),s),"placement/facing/consumption");clear(h);
        }h.succeed();
    }
    @GameTest(template="empty") public static void blockedCompanionPreservesItem(GameTestHelper h) {
        var p=player(h);p.setPos(h.absolutePos(P).getCenter().add(4,0,4));
        for(boolean dark:new boolean[]{false,true}) {
            var b=block(dark);var s=b.defaultBlockState().setValue(FACE,p.getDirection().getOpposite());var at=section(h.absolutePos(P),s,2);
            h.setBlock(P.below(),Blocks.STONE);h.getLevel().setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);h.getLevel().setBlock(at,Blocks.STONE.defaultBlockState(),3);p.setItemInHand(MAIN_HAND,new ItemStack(b));
            h.assertTrue(!((BlockItem)b.asItem()).place(context(h,p)).consumesAction() && p.getMainHandItem().getCount()==1 && h.getLevel().isEmptyBlock(h.absolutePos(P)),"blocked table consumed item");h.getLevel().removeBlock(at,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void eitherMissingFloorRefusesPlacement(GameTestHelper h) {
        var p=player(h);
        for(boolean dark:new boolean[]{false,true})for(int missing=1;missing<=2;missing++) {
            var b=block(dark);var s=b.defaultBlockState().setValue(FACE,p.getDirection().getOpposite());
            for(int i=1;i<=2;i++)h.getLevel().setBlock(section(h.absolutePos(P),s,i).below(),(i==missing?Blocks.AIR:Blocks.STONE).defaultBlockState(),3);
            p.setItemInHand(MAIN_HAND,new ItemStack(b));var at=h.absolutePos(P);var ctx=new BlockPlaceContext(h.getLevel(),p,MAIN_HAND,p.getMainHandItem(),new BlockHitResult(at.getCenter(),Direction.UP,at,false));
            h.assertTrue(b.getStateForPlacement(ctx)==null && p.getMainHandItem().getCount()==1,"unsupported table accepted");
        }h.succeed();
    }
    @GameTest(template="empty") public static void outsideHeightRefusesPlacement(GameTestHelper h) {
        var p=player(h);var b=block(false);var at=new BlockPos(h.absolutePos(P).getX(),h.getLevel().getMaxBuildHeight(),h.absolutePos(P).getZ());p.setItemInHand(MAIN_HAND,new ItemStack(b));
        var ctx=new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),new BlockHitResult(Vec3.atBottomCenterOf(at),Direction.UP,at.below(),false));
        h.assertTrue(b.getStateForPlacement(ctx)==null && p.getMainHandItem().getCount()==1,"outside build height");h.succeed();
    }
    @GameTest(template="empty") public static void sixPositionsAllDirectionsPreserveComponents(GameTestHelper h) {
        var p=player(h);var original=WeaponRackTests.heirloom(h);
        for(boolean dark:new boolean[]{false,true})for(var face:Direction.Plane.HORIZONTAL) {
            var s=place(h,dark,face);
            for(int part=1;part<=2;part++)for(int i=0;i<3;i++) {p.setItemInHand(MAIN_HAND,original.copy());use(h,p,s,part,i,MAIN_HAND);h.assertTrue(p.getMainHandItem().isEmpty() && ItemStack.matches(tray(h,s,part).items.get(i),original),"wrong position/data");}
            for(int part=2;part>=1;part--)for(int i=2;i>=0;i--) {use(h,p,s,part,i,MAIN_HAND);h.assertTrue(tray(h,s,part).items.get(i).isEmpty() && p.getInventory().items.stream().anyMatch(it->ItemStack.matches(it,original)),"wrong retrieval/data");p.getInventory().clearContent();}
            clear(h);
        }h.succeed();
    }
    @GameTest(template="empty") public static void sharedOccupiedAndOffhand(GameTestHelper h) {
        var s=place(h,false,Direction.WEST);var a=player(h);var b=player(h);a.setItemInHand(OFF_HAND,new ItemStack(Items.APPLE,4));a.setItemInHand(MAIN_HAND,new ItemStack(Items.DIRT,9));use(h,a,s,2,0,OFF_HAND);
        b.setItemInHand(MAIN_HAND,new ItemStack(Items.DIAMOND));h.assertTrue(use(h,b,s,2,0,MAIN_HAND)==ItemInteractionResult.FAIL && a.getOffhandItem().getCount()==3 && a.getMainHandItem().getCount()==9 && b.getMainHandItem().getCount()==1,"overwrite or wrong hand");
        b.setItemInHand(MAIN_HAND,ItemStack.EMPTY);use(h,b,s,2,0,MAIN_HAND);var third=player(h);use(h,third,s,2,0,MAIN_HAND);h.assertTrue(b.getInventory().countItem(Items.APPLE)==1 && third.getInventory().isEmpty(),"double retrieval");h.succeed();
    }
    @GameTest(template="empty") public static void rotationWrapsOnlySelectedDisplay(GameTestHelper h) {
        var s=place(h,true,Direction.EAST);var p=player(h);var original=WeaponRackTests.heirloom(h);tray(h,s,2).items.set(1,original.copy());p.setShiftKeyDown(true);p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK,3));
        for(int i=0;i<9;i++)use(h,p,s,2,1,MAIN_HAND);h.assertTrue(tray(h,s,2).rotation[1]==1 && tray(h,s,1).rotation[1]==0 && ItemStack.matches(tray(h,s,2).items.get(1),original) && p.getMainHandItem().getCount()==3,"rotation/data/count");
        h.assertTrue(use(h,p,s,1,0,MAIN_HAND)==ItemInteractionResult.FAIL && tray(h,s,1).items.get(0).isEmpty(),"rotated empty position");
        p.setItemInHand(MAIN_HAND,new ItemStack(Fuzhou.SEAL.get()));use(h,p,s,2,1,MAIN_HAND);h.assertTrue(tray(h,s,2).rotation[1]==1 && p.getMainHandItem().getCount()==1,"talisman rotated display");h.succeed();
    }
    @GameTest(template="empty") public static void rotationRoutingRespectsDeniedEvents(GameTestHelper h) {
        var s=place(h,false,Direction.NORTH);var p=player(h);var at=h.absolutePos(P);tray(h,s,1).items.set(0,new ItemStack(Items.APPLE));p.setShiftKeyDown(true);p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK));var hit=new BlockHitResult(hit(at,s,0),Direction.UP,at,false);
        var allowed=new PlayerInteractEvent.RightClickBlock(p,MAIN_HAND,at,hit);NeoForge.EVENT_BUS.post(allowed);h.assertTrue(allowed.getUseBlock().isTrue() && allowed.getUseItem().isFalse() && tray(h,s,1).rotation[0]==0,"routing mutated directly");
        var denied=new PlayerInteractEvent.RightClickBlock(p,MAIN_HAND,at,hit);denied.setUseBlock(TriState.FALSE);NeoForge.EVENT_BUS.post(denied);h.assertTrue(denied.getUseBlock().isFalse() && denied.getUseItem().isDefault(),"overrode deny");
        var canceled=new PlayerInteractEvent.RightClickBlock(p,MAIN_HAND,at,hit);canceled.setCanceled(true);NeoForge.EVENT_BUS.post(canceled);h.assertTrue(canceled.isCanceled() && canceled.getUseBlock().isFalse() && tray(h,s,1).rotation[0]==0,"overrode cancellation");h.succeed();
    }
    @GameTest(template="empty") public static void creativeAndSpectatorRules(GameTestHelper h) {
        var s=place(h,false,Direction.NORTH);var creative=h.makeMockPlayer(GameType.CREATIVE);creative.getAbilities().instabuild=true;creative.setItemInHand(MAIN_HAND,new ItemStack(Items.APPLE,3));use(h,creative,s,1,0,MAIN_HAND);var spec=h.makeMockPlayer(GameType.SPECTATOR);
        h.assertTrue(creative.getMainHandItem().getCount()==3 && use(h,spec,s,1,0,MAIN_HAND)==ItemInteractionResult.FAIL && tray(h,s,1).items.get(0).is(Items.APPLE),"creative/spectator changed wrong contents");h.succeed();
    }
    @GameTest(template="empty") public static void legacySaveAndNetworkKeepBothHalves(GameTestHelper h) {
        var s=place(h,false,Direction.NORTH);var original=WeaponRackTests.heirloom(h);
        for(int part=1;part<=2;part++) {
            var old=tray(h,s,part);old.items.set(2,original.copy());old.rotation[2]=7;old.donors[2]=UUID.randomUUID();var saved=old.saveWithFullMetadata(h.getLevel().registryAccess());saved.remove("Version");
            var copy=new Offerings(old.getBlockPos(),old.getBlockState());copy.loadWithComponents(saved,h.getLevel().registryAccess());
            var client=new Offerings(old.getBlockPos(),old.getBlockState());client.loadWithComponents(old.getUpdateTag(h.getLevel().registryAccess()),h.getLevel().registryAccess());
            h.assertTrue(ItemStack.matches(copy.items.get(2),original) && copy.rotation[2]==7 && copy.donors[2].equals(old.donors[2]) && ItemStack.matches(client.items.get(2),original),"legacy save/update lost data");
        }h.succeed();
    }
    @GameTest(template="empty") public static void truncatedAnglesResetOldValues(GameTestHelper h) {
        var s=place(h,false,Direction.NORTH);var c=tray(h,s,1);Arrays.fill(c.rotation,(byte)6);var tag=new CompoundTag();tag.putByteArray("Angles",new byte[]{-1,10});c.loadWithComponents(tag,h.getLevel().registryAccess());
        h.assertTrue(c.rotation[0]==7 && c.rotation[1]==2 && c.rotation[2]==0,"malformed angles leaked across load");h.succeed();
    }
    private static void dismantle(GameTestHelper h,boolean dark,Direction face,int part,boolean support) {
        var s=place(h,dark,face);var original=WeaponRackTests.heirloom(h);for(int j=1;j<=2;j++)for(int i=0;i<3;i++)tray(h,s,j).items.set(i,original.copy());var at=section(h.absolutePos(P),s,part);h.getLevel().destroyBlock(support?at.below():at,true);
        var out=drops(h);h.assertTrue(out.stream().filter(e->e.getItem().is(s.getBlock().asItem())).mapToInt(e->e.getItem().getCount()).sum()==1 && out.stream().filter(e->ItemStack.matches(e.getItem(),original)).count()==6,"furniture or display count");
        for(int i=1;i<=2;i++)h.assertTrue(h.getLevel().isEmptyBlock(section(h.absolutePos(P),s,i)),"orphan half");out.forEach(Entity::discard);
    }
    @GameTest(template="empty") public static void eitherHalfReturnsAllSixExactlyOnce(GameTestHelper h) {for(boolean dark:new boolean[]{false,true})for(var face:Direction.Plane.HORIZONTAL)for(int part=1;part<=2;part++)dismantle(h,dark,face,part,false);h.succeed();}
    @GameTest(template="empty") public static void eitherFloorReturnsAllSixExactlyOnce(GameTestHelper h) {for(boolean dark:new boolean[]{false,true})for(var face:Direction.Plane.HORIZONTAL)for(int part=1;part<=2;part++)dismantle(h,dark,face,part,true);h.succeed();}
    @GameTest(template="empty") public static void replacementPreservedAndNeighbourTableIndependent(GameTestHelper h) {
        var s=place(h,false,Direction.NORTH);var pos=h.absolutePos(P);var next=pos.east(2);h.getLevel().setBlock(next.below(),Blocks.STONE.defaultBlockState(),3);h.getLevel().setBlock(next.east().below(),Blocks.STONE.defaultBlockState(),3);h.getLevel().setBlock(next,s,3);block(false).setPlacedBy(h.getLevel(),next,s,player(h),new ItemStack(block(false)));
        h.getLevel().setBlock(pos.east(),Blocks.DIAMOND_BLOCK.defaultBlockState(),3);h.assertTrue(h.getLevel().isEmptyBlock(pos) && h.getLevel().getBlockState(pos.east()).is(Blocks.DIAMOND_BLOCK) && block(false).complete(h.getLevel(),next,s),"unrelated replacement/neighbour removed");h.succeed();
    }
    @GameTest(template="empty") public static void deferredCleanupAndEarlyBreakDoNotDuplicate(GameTestHelper h) {
        for(boolean early:new boolean[]{false,true}) {
            var s=place(h,false,Direction.NORTH);var at=section(h.absolutePos(P),s,2);tray(h,s,2).items.set(1,WeaponRackTests.heirloom(h));PendingStorageRemoval.keep(h.getLevel(),at,s.setValue(PART,2));
            h.assertTrue(Block.getDrops(s.setValue(PART,2),h.getLevel(),at,tray(h,s,2)).isEmpty(),"pending furniture loot");
            var data=h.getLevel().getDataStorage().get(PendingStorageRemoval.FACTORY,PendingStorageRemoval.KEY);if(early)h.getLevel().destroyBlock(at,true);data.retry(h.getLevel());data.retry(h.getLevel());
            var out=drops(h);h.assertTrue(out.size()==1 && ItemStack.matches(out.getFirst().getItem(),WeaponRackTests.heirloom(h)) && h.getLevel().isEmptyBlock(h.absolutePos(P)) && !data.contains(at,s.setValue(PART,2)),"deferred cleanup duplicated or forgot displays");out.forEach(Entity::discard);
        }h.succeed();
    }
    @GameTest(template="empty") public static void deferredSaveKeepsIdentityAndDoesNotLoadChunks(GameTestHelper h) {
        var at=new BlockPos(6123456,64,-7345985);var s=block(true).defaultBlockState().setValue(FACE,Direction.WEST).setValue(PART,2);var data=new PendingStorageRemoval();data.keep(at,s);var copy=PendingStorageRemoval.load(data.save(new CompoundTag(),h.getLevel().registryAccess()),h.getLevel().registryAccess());copy.retry(h.getLevel());
        h.assertTrue(copy.contains(at,s) && !copy.contains(at,s.setValue(PART,1)) && !h.getLevel().hasChunkAt(at),"identity lost or distant chunk loaded");h.succeed();
    }
    @GameTest(template="empty") public static void transformsAndIdleWork(GameTestHelper h) {
        for(boolean dark:new boolean[]{false,true}) {var b=block(dark);var s=place(h,dark,Direction.NORTH);for(int part=1;part<=2;part++) {
            var state=s.setValue(PART,part);h.assertTrue(state.rotate(Rotation.CLOCKWISE_90).getValue(FACE)==Direction.EAST && state.mirror(Mirror.LEFT_RIGHT).getValue(PART)==3-part && state.mirror(Mirror.FRONT_BACK).mirror(Mirror.FRONT_BACK)==state,"mirror/rotation");
            h.assertTrue(b.getTicker(h.getLevel(),state,Rites.OFFERINGS.get())==null && !state.isRandomlyTicking() && state.getPistonPushReaction()==PushReaction.BLOCK,"idle work or piston moves half");
        }clear(h);}h.succeed();
    }
}
