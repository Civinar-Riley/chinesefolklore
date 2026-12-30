package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.StorageFurniture.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class StorageFurnitureTests {
    static BlockState place(GameTestHelper h,int index,Direction face) {
        var b=ALL.get(index).get();var s=b.defaultBlockState().setValue(FACE,face);var pos=h.absolutePos(P);
        for(int i=0;i<2;i++)h.getLevel().setBlock(section(pos,s,i).below(),Blocks.STONE.defaultBlockState(),3);
        h.getLevel().setBlock(pos,s,3);b.setPlacedBy(h.getLevel(),pos,s,player(h),new ItemStack(b));return s;
    }
    static Contents contents(GameTestHelper h) {return (Contents)h.getLevel().getBlockEntity(h.absolutePos(P));}
    static MedicineMenu menu(GameTestHelper h,Player p) {var c=contents(h);return new MedicineMenu(1,p.getInventory(),c,c.filters);}
    private static BlockPlaceContext context(GameTestHelper h,Player p) {
        var pos=h.absolutePos(P);return new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),new BlockHitResult(Vec3.atBottomCenterOf(pos),Direction.UP,pos.below(),false));
    }
    private static void cleanup(GameTestHelper h,BlockState s) {
        var pos=h.absolutePos(P);h.getLevel().removeBlock(pos,false);
        for(int i=0;i<2;i++)h.getLevel().setBlock(section(pos,s,i).below(),Blocks.STONE.defaultBlockState(),3);
        h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(4)).forEach(Entity::discard);
    }
    @GameTest(template="empty") public static void survivalRecipes(GameTestHelper h) {
        for(int i=0;i<4;i++) {
            String wood=i<2?"peach_planks":"minecraft:dark_oak_planks";var in=new ArrayList<String>();
            if(i%2==0) {in.addAll(Collections.nCopies(2,"minecraft:chest"));in.addAll(Collections.nCopies(6,wood));in.add("minecraft:iron_nugget");}
            else {in.add(i<2?"peach_cabinet":"dark_oak_cabinet");in.addAll(Collections.nCopies(4,wood));in.addAll(Collections.nCopies(4,"minecraft:glass_pane"));}
            Collections.reverse(in);var out=FolkloreTests.craft(h,3,in.toArray(String[]::new));h.assertTrue(out.is(ALL.get(i).get().asItem()) && out.getCount()==1,"cabinet survival recipe "+i);
        }h.succeed();
    }
    @GameTest(template="empty") public static void refuseNonemptyCraftingContainers(GameTestHelper h) {
        for(int i=0;i<4;i++) {
            var recipe=h.getLevel().getRecipeManager().byKey(id((i<2?"peach":"dark_oak")+(i%2==0?"_cabinet":"_medicine_cabinet"))).orElseThrow().value();
            var in=new ArrayList<ItemStack>();for(var ingredient:recipe.getIngredients())in.add(ingredient.getItems()[0].copy());
            var input=CraftingInput.of(3,3,in);var crafting=(CraftingRecipe)recipe;h.assertTrue(crafting.matches(input,h.getLevel()),"empty container refused");
            in.get(0).set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(WeaponRackTests.heirloom(h))));
            h.assertFalse(crafting.matches(CraftingInput.of(3,3,in),h.getLevel()),"nonempty component consumed");
            in.get(0).remove(DataComponents.CONTAINER);var data=new CompoundTag();var items=new net.minecraft.nbt.ListTag();var item=new CompoundTag();item.putString("id","minecraft:diamond");item.putInt("count",1);items.add(item);data.put("Items",items);
            in.get(0).set(DataComponents.BLOCK_ENTITY_DATA,CustomData.of(data));h.assertFalse(crafting.matches(CraftingInput.of(3,3,in),h.getLevel()),"nonempty legacy block data consumed");
        }h.succeed();
    }
    @GameTest(template="empty") public static void supportedPlacementAllDirections(GameTestHelper h) {
        var p=player(h);p.setPos(h.absolutePos(P).getCenter().add(4,0,4));
        for(var entry:ALL)for(var face:Direction.Plane.HORIZONTAL) {
            var b=entry.get();var s=b.defaultBlockState().setValue(FACE,face);p.setYRot(face.getOpposite().toYRot());
            for(int i=0;i<2;i++)h.getLevel().setBlock(section(h.absolutePos(P),s,i).below(),Blocks.STONE.defaultBlockState(),3);
            p.setItemInHand(MAIN_HAND,new ItemStack(b));var result=((BlockItem)b.asItem()).place(context(h,p));
            h.assertTrue(result.consumesAction() && p.getMainHandItem().isEmpty() && complete(h.getLevel(),h.absolutePos(P),s),"cabinet placement or facing");
            for(int i=0;i<4;i++)h.assertTrue((h.getLevel().getBlockEntity(section(h.absolutePos(P),s,i))!=null)==(i==0),"extra inventory owner");cleanup(h,s);
        }h.succeed();
    }
    @GameTest(template="empty") public static void everyBlockedSectionPreservesItem(GameTestHelper h) {
        var p=player(h);p.setPos(h.absolutePos(P).getCenter().add(4,0,4));p.setYRot(180);
        for(var entry:ALL)for(int part=1;part<4;part++) {
            var b=entry.get();var s=b.defaultBlockState().setValue(FACE,p.getDirection().getOpposite());var pos=h.absolutePos(P);
            for(int i=0;i<2;i++)h.getLevel().setBlock(section(pos,s,i).below(),Blocks.STONE.defaultBlockState(),3);
            var at=section(pos,s,part);h.getLevel().setBlock(at,Blocks.STONE.defaultBlockState(),3);p.setItemInHand(MAIN_HAND,new ItemStack(b));
            h.assertTrue(!((BlockItem)b.asItem()).place(context(h,p)).consumesAction() && p.getMainHandItem().getCount()==1 && h.getLevel().isEmptyBlock(pos) && h.getLevel().getBlockState(at).is(Blocks.STONE),"obstruction replaced or item lost");h.getLevel().removeBlock(at,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void eitherMissingFloorRefusesPlacement(GameTestHelper h) {
        var p=player(h);p.setPos(h.absolutePos(P).getCenter().add(4,0,4));
        for(var entry:ALL)for(int missing=0;missing<2;missing++) {
            var b=entry.get();var s=b.defaultBlockState().setValue(FACE,p.getDirection().getOpposite());var pos=h.absolutePos(P);
            for(int i=0;i<2;i++)h.getLevel().setBlock(section(pos,s,i).below(),(i==missing?Blocks.AIR:Blocks.STONE).defaultBlockState(),3);p.setItemInHand(MAIN_HAND,new ItemStack(b));
            // Direct placement-state query checks an absent anchor floor without redirecting the click.
            var ctx=new BlockPlaceContext(h.getLevel(),p,MAIN_HAND,p.getMainHandItem(),new BlockHitResult(pos.getCenter(),Direction.UP,pos,false));
            h.assertTrue(b.getStateForPlacement(ctx)==null && p.getMainHandItem().getCount()==1,"unsupported placement consumed");
        }h.succeed();
    }
    @GameTest(template="empty") public static void allSectionsShareOneInventory(GameTestHelper h) {
        for(int index=0;index<4;index++)for(var face:Direction.Plane.HORIZONTAL) {
            var s=place(h,index,face);var c=contents(h);h.assertTrue(c.getContainerSize()==(index%2==0?54:36),"wrong capacity");
            for(int i=0;i<4;i++)h.assertTrue(StorageFurniture.contents(h.getLevel(),section(h.absolutePos(P),s,i),s.setValue(PART,i))==c,"section owns a second inventory");cleanup(h,s);
        }h.succeed();
    }
    @GameTest(template="empty") public static void componentSafeStorageAndReload(GameTestHelper h) {
        for(int index=0;index<4;index++) {
            var s=place(h,index,Direction.NORTH);var c=contents(h);var original=WeaponRackTests.heirloom(h);for(int i=0;i<c.getContainerSize();i++)c.setItem(i,original.copy());
            var r=h.getLevel().registryAccess();var loaded=(Contents)BlockEntity.loadStatic(c.getBlockPos(),s,c.saveWithFullMetadata(r),r);
            h.assertTrue(loaded!=null && loaded.getContainerSize()==c.getContainerSize(),"capacity lost");
            for(int i=0;i<c.getContainerSize();i++)h.assertTrue(ItemStack.matches(original,loaded.getItem(i)),"components lost in saved cabinet");
            loaded.loadWithComponents(new CompoundTag(),r);h.assertTrue(loaded.isEmpty(),"empty load retained inventory");c.clearContent();cleanup(h,s);
        }h.succeed();
    }
    @GameTest(template="empty") public static void samplesPersistAndAreCopied(GameTestHelper h) {
        for(int index:new int[]{1,3}) {
            var s=place(h,index,Direction.EAST);var c=contents(h);var original=WeaponRackTests.heirloom(h);c.filter(0,original);original.setDamageValue(90);
            h.assertTrue(c.filters.getItem(0).getDamageValue()==37 && c.filters.getItem(0).getCount()==1,"sample aliased or count wrong");
            for(int i=1;i<36;i++)c.filter(i,new ItemStack(CINNABAR.get(),32));var r=h.getLevel().registryAccess();var copy=(Contents)BlockEntity.loadStatic(c.getBlockPos(),s,c.saveWithFullMetadata(r),r);
            h.assertTrue(copy!=null && copy.filters.getItem(0).getDamageValue()==37 && copy.filters.getItem(35).is(CINNABAR.get()) && copy.filters.getItem(35).getCount()==1,"samples did not persist");
            copy.loadWithComponents(new CompoundTag(),r);h.assertTrue(copy.filters.isEmpty(),"empty load retained samples");cleanup(h,s);
        }h.succeed();
    }
    @GameTest(template="empty") public static void occupiedDrawerCannotChangeToOtherMaterial(GameTestHelper h) {
        place(h,1,Direction.NORTH);var c=contents(h);c.setItem(4,new ItemStack(CINNABAR.get(),12));
        h.assertTrue(!c.filter(4,new ItemStack(Items.DIAMOND)) && c.filters.getItem(4).isEmpty(),"conflicting sample accepted");
        h.assertTrue(c.filter(4,new ItemStack(CINNABAR.get())) && c.canPlaceItem(4,new ItemStack(CINNABAR.get())) && !c.canPlaceItem(4,new ItemStack(Items.DIAMOND)),"matching sample failed");
        h.assertTrue(c.filter(4,ItemStack.EMPTY) && c.getItem(4).getCount()==12 && c.canPlaceItem(4,new ItemStack(Items.DIAMOND)),"clear altered inventory");
        h.assertTrue(!c.filter(-1,ItemStack.EMPTY) && !c.filter(36,ItemStack.EMPTY),"invalid sample index");h.succeed();
    }
    @GameTest(template="empty") public static void potionSamplesDistinguishComponents(GameTestHelper h) {
        place(h,1,Direction.NORTH);var c=contents(h);var healing=PotionContents.createItemStack(Items.POTION,Potions.HEALING);var water=PotionContents.createItemStack(Items.POTION,Potions.WATER);
        c.filter(0,healing);h.assertTrue(c.canPlaceItem(0,healing) && !c.canPlaceItem(0,water) && !c.canPlaceItem(0,new ItemStack(Items.POTION)),"potion components ignored");h.succeed();
    }
    @GameTest(template="empty") public static void quickMovePrefersAssignedDrawer(GameTestHelper h) {
        place(h,1,Direction.NORTH);var c=contents(h);var p=player(h);var m=menu(h,p);c.filter(20,new ItemStack(CINNABAR.get()));p.getInventory().setItem(9,new ItemStack(CINNABAR.get(),48));
        h.assertTrue(m.quickMoveStack(p,36).getCount()==48 && c.getItem(20).getCount()==48 && c.getItem(0).isEmpty() && p.getInventory().getItem(9).isEmpty(),"did not prefer designated drawer");
        c.setItem(20,new ItemStack(CINNABAR.get(),60));p.getInventory().setItem(9,new ItemStack(CINNABAR.get(),10));m.quickMoveStack(p,36);
        h.assertTrue(c.getItem(20).getCount()==64 && c.getItem(0).getCount()==6,"overflow or stack limit");h.succeed();
    }
    @GameTest(template="empty") public static void fullFilteredCabinetRejectsWrongQuickMove(GameTestHelper h) {
        place(h,3,Direction.NORTH);var c=contents(h);var p=player(h);var m=menu(h,p);for(int i=0;i<36;i++)c.filter(i,new ItemStack(CINNABAR.get()));p.getInventory().setItem(9,new ItemStack(Items.DIAMOND,16));
        h.assertTrue(m.quickMoveStack(p,36).isEmpty() && p.getInventory().getItem(9).getCount()==16 && c.isEmpty(),"wrong material lost");h.succeed();
    }
    @GameTest(template="empty") public static void ordinaryClicksAndHotbarRespectFilters(GameTestHelper h) {
        place(h,1,Direction.NORTH);var c=contents(h);var p=player(h);var m=menu(h,p);c.filter(0,new ItemStack(CINNABAR.get()));m.setCarried(new ItemStack(Items.DIAMOND,5));m.clicked(0,0,ClickType.PICKUP,p);
        h.assertTrue(c.getItem(0).isEmpty() && m.getCarried().getCount()==5,"pickup bypassed filter");m.setCarried(ItemStack.EMPTY);p.getInventory().setItem(0,new ItemStack(Items.DIAMOND,8));m.clicked(0,0,ClickType.SWAP,p);
        h.assertTrue(c.getItem(0).isEmpty() && p.getInventory().getItem(0).getCount()==8,"hotbar bypassed filter");
        m.setCarried(new ItemStack(CINNABAR.get(),5));m.clicked(0,0,ClickType.PICKUP,p);h.assertTrue(c.getItem(0).getCount()==5 && m.getCarried().isEmpty(),"matching pickup rejected");h.succeed();
    }
    @GameTest(template="empty") public static void ghostSlotsCannotYieldOrConsumeItems(GameTestHelper h) {
        place(h,1,Direction.NORTH);var c=contents(h);var p=player(h);var m=menu(h,p);c.filter(0,new ItemStack(Items.DIAMOND));
        for(var type:ClickType.values())m.clicked(72,0,type,p);h.assertTrue(m.getCarried().isEmpty() && p.getInventory().isEmpty() && c.filters.getItem(0).is(Items.DIAMOND),"sample turned into item");
        m.setCarried(new ItemStack(Items.EMERALD,7));m.clicked(72,0,ClickType.PICKUP,p);h.assertTrue(m.getCarried().getCount()==7 && m.quickMoveStack(p,72).isEmpty(),"sample consumed carried items");h.succeed();
    }
    @GameTest(template="empty") public static void assigningDoesNotConsumeCursorAndEmptyClears(GameTestHelper h) {
        place(h,1,Direction.NORTH);var c=contents(h);var p=player(h);var m=menu(h,p);m.setCarried(new ItemStack(CINNABAR.get(),27));
        h.assertTrue(m.clickMenuButton(p,7) && m.getCarried().getCount()==27 && c.filters.getItem(7).getCount()==1 && c.getItem(7).isEmpty(),"assignment spent sample");
        m.setCarried(ItemStack.EMPTY);h.assertTrue(m.clickMenuButton(p,7) && c.filters.getItem(7).isEmpty() && !m.clickMenuButton(p,36),"clear or invalid button");h.succeed();
    }
    @GameTest(template="empty") public static void sharedWithdrawalSettlesOnce(GameTestHelper h) {
        for(int index=0;index<4;index++) {
            var s=place(h,index,Direction.NORTH);var c=contents(h);var a=player(h);var b=player(h);c.setItem(0,WeaponRackTests.heirloom(h));
            var first=c.createMenu(1,a.getInventory());var second=c.createMenu(2,b.getInventory());
            h.assertTrue(!first.quickMoveStack(a,0).isEmpty() && second.quickMoveStack(b,0).isEmpty() && a.getInventory().countItem(RitualWeapons.PEACH.get())==1 && b.getInventory().countItem(RitualWeapons.PEACH.get())==0,"shared withdrawal duplicated");cleanup(h,s);
        }h.succeed();
    }
    @GameTest(template="empty") public static void staleMenuAndSpectatorRejectMutation(GameTestHelper h) {
        var s=place(h,1,Direction.NORTH);var c=contents(h);var p=player(h);var m=menu(h,p);m.setCarried(new ItemStack(Items.DIAMOND));
        p.setPos(p.position().add(20,0,0));h.assertTrue(!m.stillValid(p) && !m.clickMenuButton(p,0),"distant filter accepted");m.clicked(0,0,ClickType.PICKUP,p);h.assertTrue(c.isEmpty() && m.getCarried().is(Items.DIAMOND),"distant click mutated");
        var spec=h.makeMockPlayer(GameType.SPECTATOR);spec.setPos(h.absolutePos(P).getCenter());var sm=menu(h,spec);sm.setCarried(new ItemStack(Items.DIAMOND));h.assertTrue(!sm.stillValid(spec) && !sm.clickMenuButton(spec,0),"spectator assigned");
        p.setPos(h.absolutePos(P).getCenter());h.getLevel().removeBlock(section(h.absolutePos(P),s,3),false);h.assertTrue(!m.stillValid(p) && !m.clickMenuButton(p,0),"removed cabinet menu active");h.succeed();
    }
    private static void dismantle(GameTestHelper h,int index,int part,boolean support) {
        var s=place(h,index,Direction.NORTH);var c=contents(h);var b=s.getBlock();var pos=h.absolutePos(P);var original=WeaponRackTests.heirloom(h);c.setItem(0,original.copy());c.setItem(c.getContainerSize()-1,new ItemStack(Items.DIAMOND,17));if(c.medicine)c.filter(8,new ItemStack(Items.EMERALD));
        var at=section(pos,s,part);h.getLevel().destroyBlock(support?at.below():at,true);
        var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(4));
        h.assertTrue(drops.stream().filter(e->e.getItem().is(b.asItem())).mapToInt(e->e.getItem().getCount()).sum()==1,"furniture drop count");
        h.assertTrue(drops.stream().filter(e->ItemStack.matches(e.getItem(),original)).count()==1 && drops.stream().filter(e->e.getItem().is(Items.DIAMOND)).mapToInt(e->e.getItem().getCount()).sum()==17 && drops.stream().noneMatch(e->e.getItem().is(Items.EMERALD)),"inventory or sample drops");
        for(int i=0;i<4;i++)h.assertTrue(h.getLevel().isEmptyBlock(section(pos,s,i)) && h.getLevel().getBlockEntity(section(pos,s,i))==null,"orphan cabinet section");drops.forEach(Entity::discard);
    }
    @GameTest(template="empty") public static void anySectionReturnsInventoryExactlyOnce(GameTestHelper h) {for(int index=0;index<4;index++)for(int part=0;part<4;part++)dismantle(h,index,part,false);h.succeed();}
    @GameTest(template="empty") public static void eitherFloorReturnsInventoryExactlyOnce(GameTestHelper h) {for(int index=0;index<4;index++)for(int part=0;part<2;part++)dismantle(h,index,part,true);h.succeed();}
    @GameTest(template="empty") public static void rootAutomationRespectsSamples(GameTestHelper h) {
        place(h,1,Direction.NORTH);var c=contents(h);c.filter(0,new ItemStack(CINNABAR.get()));var cap=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,h.absolutePos(P),Direction.NORTH);
        h.assertTrue(cap!=null && cap.getSlots()==36 && cap.insertItem(0,new ItemStack(Items.DIAMOND),false).is(Items.DIAMOND) && c.isEmpty(),"automation ignored filter");
        h.assertTrue(cap.insertItem(0,new ItemStack(CINNABAR.get(),9),true).isEmpty() && c.isEmpty(),"simulation inserted");cap.insertItem(0,new ItemStack(CINNABAR.get(),9),false);
        h.assertTrue(cap.extractItem(0,9,false).getCount()==9 && c.isEmpty() && c.filters.getItem(0).is(CINNABAR.get()),"automation clear lost sample");h.succeed();
    }
    @GameTest(template="empty") public static void comparatorAndIdlePrivacy(GameTestHelper h) {
        for(int index=0;index<4;index++) {
            var s=place(h,index,Direction.NORTH);var b=(StorageFurniture)s.getBlock();var c=contents(h);var pos=h.absolutePos(P);
            h.assertTrue(b.getTicker(h.getLevel(),s,CONTENTS.get())==null && !s.isRandomlyTicking() && s.getPistonPushReaction()==PushReaction.BLOCK && c.getUpdateTag(h.getLevel().registryAccess()).isEmpty(),"idle work or world inventory broadcast");
            if(c.medicine)c.filter(0,new ItemStack(Items.DIAMOND));h.assertTrue(s.getAnalogOutputSignal(h.getLevel(),pos)==0,"sample counted as stock");
            for(int i=0;i<c.getContainerSize();i++)c.setItem(i,new ItemStack(Items.DIAMOND,64));
            for(int i=0;i<4;i++){var at=section(pos,s,i);h.assertTrue(h.getLevel().getBlockState(at).getAnalogOutputSignal(h.getLevel(),at)==15,"comparator split inventory");}c.clearContent();cleanup(h,s);
        }h.succeed();
    }
    @GameTest(template="empty") public static void deferredRemovalSurvivesSavedData(GameTestHelper h) {
        var data=new PendingStorageRemoval();var s=ALL.get(1).get().defaultBlockState().setValue(FACE,Direction.WEST).setValue(PART,3);var p=h.absolutePos(P);data.keep(p,s);
        var copy=PendingStorageRemoval.load(data.save(new CompoundTag(),h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(copy.contains(p,s) && !copy.contains(p,s.setValue(PART,0)) && !copy.contains(p,s.setValue(FACE,Direction.NORTH)),"deferred section identity lost");h.succeed();
    }
    @GameTest(template="empty") public static void deferredCleanupReturnsStockWithoutSecondFurniture(GameTestHelper h) {
        var s=place(h,1,Direction.NORTH);var c=contents(h);var pos=h.absolutePos(P);var original=WeaponRackTests.heirloom(h);c.setItem(0,original.copy());c.filter(8,new ItemStack(Items.EMERALD));PendingStorageRemoval.keep(h.getLevel(),pos,s);
        h.assertTrue(Block.getDrops(s,h.getLevel(),pos,c).isEmpty(),"pending section had furniture loot");
        var data=h.getLevel().getDataStorage().get(PendingStorageRemoval.FACTORY,PendingStorageRemoval.KEY);data.retry(h.getLevel());data.retry(h.getLevel());
        var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(4));
        h.assertTrue(drops.size()==1 && ItemStack.matches(drops.getFirst().getItem(),original) && !data.contains(pos,s),"deferred stock duplicated or sample dropped");
        for(int i=0;i<4;i++)h.assertTrue(h.getLevel().isEmptyBlock(section(pos,s,i)),"deferred section remained");drops.forEach(Entity::discard);h.succeed();
    }
    @GameTest(template="empty") public static void pendingSectionBrokenBeforeCleanupDoesNotDuplicate(GameTestHelper h) {
        var w=h.getLevel();var pos=h.absolutePos(P);
        for (int amount : new int[]{13,64}) {
            var s=place(h,0,Direction.NORTH);
            contents(h).setItem(0,new ItemStack(Items.DIAMOND,amount));
            PendingStorageRemoval.keep(w,pos,s);
            w.destroyBlock(pos,true);
            var data=w.getDataStorage().get(PendingStorageRemoval.FACTORY,PendingStorageRemoval.KEY);
            data.retry(w);
            var drops=w.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(4));
            // Containers.dropItemStack splits a stack into random batches of 10–30 items.
            h.assertTrue(drops.stream().allMatch(e->e.getItem().is(Items.DIAMOND))
                    && drops.stream().mapToInt(e->e.getItem().getCount()).sum()==amount,
                    "pending break expected only "+amount+" diamonds, got "+drops.stream().map(ItemEntity::getItem).toList());
            h.assertFalse(data.contains(pos,s),"pending marker survived cleanup");
            for(int i=0;i<4;i++)h.assertTrue(w.isEmptyBlock(section(pos,s,i)),"cabinet section remained "+i);
            drops.forEach(Entity::discard);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void deferredCleanupKeepsUnrelatedReplacement(GameTestHelper h) {
        var s=place(h,2,Direction.NORTH);var pos=h.absolutePos(P);PendingStorageRemoval.keep(h.getLevel(),pos,s);h.getLevel().removeBlock(pos,false);h.setBlock(P,Blocks.DIAMOND_BLOCK);
        var data=h.getLevel().getDataStorage().get(PendingStorageRemoval.FACTORY,PendingStorageRemoval.KEY);data.retry(h.getLevel());h.assertTrue(h.getLevel().getBlockState(pos).is(Blocks.DIAMOND_BLOCK) && !data.contains(pos,s),"cleanup removed unrelated replacement");h.succeed();
    }
    @GameTest(template="empty") public static void deferredRemovalDoesNotLoadDistantChunk(GameTestHelper h) {
        var p=new BlockPos(6123456,64,-7345985);var s=ALL.get(0).get().defaultBlockState();var data=new PendingStorageRemoval();h.assertFalse(h.getLevel().hasChunkAt(p),"distant chunk unexpectedly loaded");
        data.keep(p,s);data.retry(h.getLevel());h.assertTrue(data.contains(p,s) && !h.getLevel().hasChunkAt(p),"deferred cleanup loaded a distant chunk or forgot its marker");h.succeed();
    }
}
