package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.*;
import vazkii.patchouli.api.PatchouliAPI;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class WorkshopTests {
    static final BlockPos P = new BlockPos(4,2,4);
    static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    static FuzhouMenu table(Player player, Item catalyst, int count) {
        FuzhouMenu m = new FuzhouMenu(1, player.getInventory());
        m.inputs.setItem(0,new ItemStack(PAPER.get(),20));
        m.inputs.setItem(1,new ItemStack(INK.get(),20));
        m.inputs.setItem(2,new ItemStack(catalyst,count));
        m.inputs.setItem(3,new ItemStack(BRUSH.get()));
        return m;
    }
    static void take(FuzhouMenu m, Player p) { m.clicked(4,0,ClickType.QUICK_MOVE,p); }
    @GameTest(template="empty") public static void materials(GameTestHelper h) {
        var level = h.getLevel();
        var grid = CraftingInput.of(2,2,List.of(new ItemStack(CINNABAR.get()),new ItemStack(CINNABAR.get()),
                new ItemStack(Items.CHARCOAL),new ItemStack(CHICKEN_BLOOD.get())));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,level).orElseThrow().value();
        var result = recipe.assemble(grid,level.registryAccess());
        h.assertTrue(result.is(INK.get()) && result.getCount()==2,"ink recipe");
        h.assertTrue(recipe.getRemainingItems(grid).stream().filter(s -> s.is(Items.GLASS_BOTTLE)).count()==1,"ink bottle");
        var pen = new ItemStack(BRUSH.get());
        h.assertTrue(pen.getMaxDamage()==200 && !pen.isEnchantable() && BRUSH.get().isValidRepairItem(pen,new ItemStack(Items.INK_SAC)),"brush");
        h.succeed();
    }
    @GameTest(template="empty") public static void grantWhenFree(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        var inventory=p.getInventory();
        for (int i=0;i<36;i++) inventory.setItem(i,new ItemStack(Items.STONE,64));
        Handbook.knowledge(p).putBoolean("pending",true);
        h.assertFalse(Handbook.deliver(p),"full inventory");
        inventory.setItem(7,ItemStack.EMPTY);
        h.assertTrue(Handbook.deliver(p),"pending book");
        var gift=inventory.getItem(7);
        var output=h.getLevel().getRecipeManager().byKey(id("minsu_zhiguai")).orElseThrow().value().getResultItem(h.getLevel().registryAccess());
        h.assertTrue(!gift.isEmpty() && ItemStack.matches(output,gift) && ItemStack.matches(gift,PatchouliAPI.get().getBookStack(Handbook.BOOK)),"book components");
        inventory.setItem(7,ItemStack.EMPTY);
        h.assertFalse(Handbook.deliver(p),"repeat grant");
        h.succeed();
    }
    @GameTest(template="empty") public static void animalBottles(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        var dog=h.spawn(DOG.get(),P);
        var chicken=h.spawn(EntityType.CHICKEN,P.east());
        p.setItemInHand(HAND,new ItemStack(Items.GLASS_BOTTLE,4));
        var now=h.getLevel().getGameTime();
        dog.setBaby(true);
        h.assertFalse(BloodCollection.collect(p,HAND,dog),"pup");
        dog.setBaby(false); dog.setHealth(6);
        h.assertFalse(BloodCollection.collect(p,HAND,dog),"health boundary");
        dog.tame(h.makeMockPlayer(GameType.SURVIVAL));
        h.assertFalse(BloodCollection.collect(p,HAND,dog),"other owner");
        dog.tame(p);
        h.assertTrue(BloodCollection.collect(p,HAND,dog) && dog.getHealth()==18 && dog.getTarget()==null,"owner");
        h.assertFalse(BloodCollection.collect(p,HAND,dog),"dog cooldown");
        h.assertTrue(BloodCollection.collect(p,HAND,chicken) && chicken.getHealth()==4,"chicken");
        h.assertFalse(BloodCollection.collect(p,HAND,chicken),"chicken cooldown");
        h.assertTrue(dog.getPersistentData().getLong(BloodCollection.NEXT)==now+600
                && chicken.getPersistentData().getLong(BloodCollection.NEXT)==now+1200,"timers");
        h.assertTrue(p.getMainHandItem().getCount()==2 && p.getInventory().countItem(DOG_BLOOD.get())==1
                && p.getInventory().countItem(CHICKEN_BLOOD.get())==1,"bottles");
        h.succeed();
    }
    @GameTest(template="empty") public static void tracing(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        var m=table(p,DOG_BLOOD.get(),1);
        var flood=new BitSet(); flood.set(0,Trace.W*Trace.H);
        h.assertFalse(m.clickMenuButton(p,9),"premature assist");
        for(int i=0;i<3;i++) m.submit(flood);
        h.assertTrue(m.mayAssist() && !m.mastered(0) && m.clickMenuButton(p,9) && m.tolerance()==5,"failed strokes");
        h.assertTrue(m.inputs.getItem(0).getCount()==20 && m.inputs.getItem(3).getDamageValue()==0 && !m.getSlot(4).hasItem(),"fail cost");
        m.submit(Trace.SEAL);
        h.assertTrue(m.mastered(0) && !m.mastered(1) && m.getSlot(4).hasItem(),"independent mastery");
        m.inputs.removeItem(1,20); take(m,p);
        h.assertTrue(p.getInventory().countItem(SEAL.get())==0 && m.inputs.getItem(0).getCount()==20,"stale output");
        var other=table(h.makeMockPlayer(GameType.SURVIVAL),DOG_BLOOD.get(),1);
        h.assertFalse(other.mastered(0),"leaked mastery");
        h.assertTrue(table(p,DOG_BLOOD.get(),1).mastered(0),"lost mastery");
        h.succeed();
    }
    @GameTest(template="empty") public static void quarterBottle(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        var m=table(p,DOG_BLOOD.get(),1);
        m.submit(Trace.SEAL);
        for (int i=3;i>=0;i--) {
            take(m,p);
            var rest=m.inputs.getItem(2);
            h.assertTrue(i==0 ? rest.isEmpty() : portions(rest)==i && rest.getMaxStackSize()==1,"quarter "+i);
            h.assertTrue(p.getInventory().countItem(Items.GLASS_BOTTLE)==(i==0 ? 1 : 0),"bottle "+i);
        }
        take(m,p);
        h.assertTrue(m.inputs.getItem(0).getCount()==16 && m.inputs.getItem(1).getCount()==16
                && m.inputs.getItem(3).getDamageValue()==4 && p.getInventory().countItem(SEAL.get())==4,"conservation");
        h.succeed();
    }
    @GameTest(template="empty") public static void bulk(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        var m=table(p,DOG_BLOOD.get(),3);
        m.submit(Trace.SEAL);
        for (int n:new int[]{1,4,8,0}) {
            h.assertTrue(m.clickMenuButton(p,n) && m.getSlot(4).getItem().getCount()==(n==0?12:n),"preview "+n);
            h.assertTrue(m.inputs.getItem(0).getCount()==20,"preview cost");
        }
        m.clickMenuButton(p,8); take(m,p);
        h.assertTrue(m.limit()==4 && p.getInventory().countItem(Items.GLASS_BOTTLE)==2,"multi bottle");
        m.inputs.getItem(3).setDamageValue(199);m.inputs.setChanged();
        h.assertTrue(m.limit()==1 && !m.clickMenuButton(p,4),"last durability");
        m.clickMenuButton(p,0);take(m,p);
        h.assertTrue(m.inputs.getItem(3).isEmpty() && portions(m.inputs.getItem(2))==3 && p.getInventory().countItem(SEAL.get())==9,"last use");
        h.succeed();
    }
    @GameTest(template="empty") public static void blockedOutput(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        var m=table(p,Items.GUNPOWDER,20);
        m.submit(Trace.BLAST);
        h.assertTrue(m.mastered(1) && m.clickMenuButton(p,0) && m.amount()==16,"blast cap");
        for(int i=0;i<36;i++) p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        take(m,p); m.clicked(4,0,ClickType.THROW,p); m.clicked(4,2,ClickType.SWAP,p);
        h.assertTrue(m.inputs.getItem(2).getCount()==20,"blocked output charged");
        m.clicked(4,0,ClickType.PICKUP,p);
        h.assertTrue(m.getCarried().is(BLAST.get()) && m.getCarried().getCount()==16 && m.inputs.getItem(2).getCount()==4,"cursor");
        m.clickMenuButton(p,4); m.clicked(4,0,ClickType.PICKUP,p);
        h.assertTrue(m.inputs.getItem(2).getCount()==4,"cursor overflow");
        h.succeed();
    }
    @GameTest(template="empty") public static void binding(GameTestHelper h) {
        var dog=h.spawn(DOG.get(),P.east());
        var z=h.spawn(EntityType.HUSK,P);
        h.assertFalse(Sealing.bind(dog),"dog sealed");
        h.assertTrue(Sealing.bind(z) && z.getEffect(Sealing.SEALED).getDuration()==400,"duration");
        h.assertFalse(dog.doHurtTarget(z),"dog attacked sealed mob");
        z.setTarget(dog);
        h.assertTrue(z.getTarget()==null && !z.isNoAi(),"target or AI");
        h.runAfterDelay(6,()->{
            h.assertTrue(z.getEffect(Sealing.SEALED).getDuration()<400 && Sealing.bind(z) && z.getEffect(Sealing.SEALED).getDuration()==400,"refresh");
            z.removeEffect(Sealing.SEALED);
            h.assertTrue(dog.canAttack(z) && !z.isNoAi(),"release");
            h.succeed();
        });
    }
    @GameTest(template="empty") public static void qing(GameTestHelper h) {
        var q=h.spawn(QING.get(),P);
        h.assertTrue(q.getMaxHealth()==40 && q.getArmorValue()==4 && Sealing.zombie(q),"qing attributes");
        h.assertTrue(Sealing.bind(q) && q.getEffect(Sealing.SEALED).getDuration()==300 && Sealing.marked(q),"qing seal");
        q.removeEffect(Sealing.SEALED);
        h.assertFalse(Sealing.marked(q),"mark remained");
        q.hurt(q.damageSources().genericKill(),200);
        var coins=h.getLevel().getEntitiesOfClass(ItemEntity.class,q.getBoundingBox().inflate(2)).stream()
                .map(ItemEntity::getItem).filter(s -> s.is(COIN.get())).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(coins>=1 && coins<=3,"coin count "+coins);
        h.succeed();
    }
    @GameTest(template="empty") public static void thrownSeal(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        var world=h.getLevel(); var center=h.absolutePos(P).getCenter();
        var shot=new TalismanFlight(world,p,new ItemStack(SEAL.get(),10));
        shot.resolve(null,center); shot.resolve(null,center);
        var drops=world.getEntitiesOfClass(ItemEntity.class,new AABB(center,center).inflate(2));
        h.assertTrue(drops.size()==1 && drops.getFirst().getItem().getCount()==1,"duplicated miss");
        var z=h.spawn(EntityType.HUSK,P);
        new TalismanFlight(world,p,new ItemStack(SEAL.get())).resolve(z,center);
        h.assertTrue(z.hasEffect(Sealing.SEALED) && world.getEntitiesOfClass(ItemEntity.class,new AABB(center,center).inflate(2)).size()==1,"throw hit");
        h.succeed();
    }
    @GameTest(template="empty") public static void explosion(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        var dog=h.spawn(DOG.get(),P.east());dog.tame(p);
        var z=h.spawn(EntityType.HUSK,P);
        var cow=h.spawn(EntityType.COW,P.west());
        h.setBlock(P.below(),Blocks.GLASS);
        new TalismanFlight(h.getLevel(),p,new ItemStack(BLAST.get())).resolve(z,z.position());
        h.assertTrue(dog.getHealth()==20 && cow.getHealth()==4 && z.hasEffect(Sealing.FEAR) && z.getHealth()<14,"blast targets");
        h.assertTrue(h.getBlockState(P.below()).is(Blocks.GLASS),"terrain damage");
        h.succeed();
    }
}
