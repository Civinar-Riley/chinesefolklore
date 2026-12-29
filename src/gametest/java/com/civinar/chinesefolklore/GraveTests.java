package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.TaoistMenu.*;
import static com.civinar.chinesefolklore.TempleTests.order;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class GraveTests {
    @GameTest(template="empty") public static void completeSites(GameTestHelper h) {
        var manager=h.getLevel().getStructureManager();
        for (int n:new int[]{1,3,4,5}) for (int mask=0;mask<4;mask++) {
            boolean wood=(mask&1)!=0, loot=(mask&2)!=0;
            String path=(n==1 ? "lonely_grave/" : "small_cemetery/")+n+(wood ? "_coffin" : "")+(loot ? "_barrel" : "");
            var site=manager.get(id(path)).orElseThrow();
            var settings=new StructurePlaceSettings();
            var markers=site.filterBlocks(BlockPos.ZERO,settings,Gravestone.STONE.get());
            var stands=site.filterBlocks(BlockPos.ZERO,settings,Gravestone.STAND.get());
            var coffins=site.filterBlocks(BlockPos.ZERO,settings,CoffinBlock.WOOD.get());
            var barrels=site.filterBlocks(BlockPos.ZERO,settings,Blocks.BARREL);
            h.assertTrue(markers.size()==n && stands.size()==n && site.filterBlocks(BlockPos.ZERO,settings,Gravestone.SOIL.get()).size()==2*n,path);
            h.assertTrue(coffins.size()==(wood ? 2 : 0) && barrels.size()==(loot ? 1 : 0)
                    && site.filterBlocks(BlockPos.ZERO,settings,Blocks.SPAWNER).isEmpty(),"site roll "+path);
            if (wood) h.assertTrue(CoffinBlock.pair(coffins.getFirst().state(),coffins.getLast().state())
                    && coffins.stream().noneMatch(b -> b.nbt()!=null && b.nbt().contains("OldSeal")),"coffin "+path);
            if (loot) h.assertTrue(barrels.getFirst().nbt().getString("LootTable").equals(id("chests/grave").toString()),"barrel "+path);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void candidateDensity(GameTestHelper h) {
        var w=h.getLevel();
        var sets=w.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET);
        var graves=sets.get(id("graves")).placement();
        var chunks=w.getChunkSource();
        // Isolate spacing and exclusion from biome eligibility. Do not generate any survey chunks.
        int candidates=0;
        for (long seed=271228;seed<=271235;seed++) {
            var state=net.minecraft.world.level.chunk.ChunkGeneratorStructureState.createForFlat(chunks.randomState(),seed,
                    chunks.getGenerator().getBiomeSource(),sets.holders().map(ref -> ref));
            for (int x=-125;x<125;x++) for (int z=-125;z<125;z++)
                if (graves.isStructureChunk(state,x,z)) candidates++;
        }
        System.out.println("FOLKLORE_GRAVE_CANDIDATES count="+candidates+" perMillion="+candidates/128.0);
        h.assertTrue(candidates>=6*128 && candidates<=10*128,"candidate density");
        h.succeed();
    }
    @GameTest(template="empty") public static void offerings(GameTestHelper h) {
        var w=h.getLevel();
        var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,id("chests/grave"));
        var table=w.getServer().reloadableRegistries().getLootTable(key);
        var params=new net.minecraft.world.level.storage.loot.LootParams.Builder(w)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,h.absolutePos(P).getCenter())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        Set<Integer> paper=new HashSet<>(), incense=new HashSet<>();
        var seeds=new Random(271228L);
        for (int i=0;i<512;i++) {
            var rolls=table.getRandomItems(params,seeds.nextLong());
            h.assertTrue(rolls.size()==1,"multiple offerings");
            var stack=rolls.getFirst();
            if (stack.is(Gravestone.MONEY.get())) paper.add(stack.getCount());
            else if (stack.is(INCENSE.get().asItem())) incense.add(stack.getCount());
            else h.fail("unexpected offering");
        }
        h.assertTrue(paper.equals(Set.of(2,3,4,5,6,7,8)) && incense.equals(Set.of(1,2,3,4)),"offering ranges: paper="+paper+", incense="+incense);
        h.succeed();
    }
    static void craft(GameTestHelper h, int width, Item output, int count, Item... input) {
        var w=h.getLevel();
        var grid=CraftingInput.of(width,input.length/width,Arrays.stream(input).map(ItemStack::new).toList());
        var result=w.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,w).orElseThrow().value().assemble(grid,w.registryAccess());
        h.assertTrue(result.is(output) && result.getCount()==count,"recipe "+output);
    }
    @GameTest(template="empty") public static void graveRecipes(GameTestHelper h) {
        var s=Items.STONE; var b=Items.STONE_BRICKS;
        craft(h,1,Gravestone.MONEY.get(),8,Items.PAPER,Items.YELLOW_DYE,Items.PAPER);
        craft(h,3,Gravestone.SOIL.get().asItem(),2,Items.DIRT,Items.BONE_MEAL,Items.DIRT);
        craft(h,2,Gravestone.STAND.get().asItem(),1,Items.STONE_SLAB,Items.STONE_SLAB,b,b,b,b);
        craft(h,3,Gravestone.STONE.get().asItem(),1,s,s,s,s,Items.STONE_SLAB,Items.AIR);
        h.succeed();
    }
    private static TaoistMenu menu(GameTestHelper h, Player p, boolean elder) {
        return new TaoistMenu(1,p.getInventory(),h.spawn((elder ? Taoist.ELDER : Taoist.YOUNG).get(),P.east()));
    }
    @GameTest(template="empty") public static void scrollStock(GameTestHelper h) {
        var p=player(h); var q=player(h);
        p.getInventory().setItem(0,new ItemStack(Fuzhou.COIN.get(),64));
        p.getInventory().setItem(1,new ItemStack(Fuzhou.COIN.get(),64));
        q.getInventory().setItem(0,new ItemStack(Fuzhou.COIN.get(),32));
        int row=Trade.CLEANSE.ordinal();
        var shop=menu(h,p,true);
        h.assertFalse(menu(h,p,false).clickMenuButton(p,order(row,1)) || shop.clickMenuButton(p,order(row,5)),"wrong seller or stock");
        h.assertTrue(shop.clickMenuButton(p,order(row,4)) && CoinPouch.balance(p)==0 && p.getInventory().countItem(Pattern.CLEANSE.scroll.get())==4,"four scrolls");
        var second=menu(h,p,true);
        h.assertTrue(second.data.get(STOCK+row)==0 && second.data.get(STOCK+Trade.WARD.ordinal())==4
                && menu(h,q,true).clickMenuButton(q,order(row,1)),"personal stock per item");
        h.succeed();
    }
    @GameTest(template="empty") public static void gatedThunder(GameTestHelper h) {
        var p=player(h); var menu=menu(h,p,true);
        for (int i=0;i<3;i++) p.getInventory().setItem(i,new ItemStack(Fuzhou.COIN.get(),64));
        int buy=order(Trade.THUNDER.ordinal(),1);
        h.assertFalse(menu.clickMenuButton(p,buy) || menu.clickMenuButton(p,LEARN+3),"skipped commission");
        menu.clickMenuButton(p,ACCEPT+1); Commission.returned(p,3);
        h.assertFalse(menu.clickMenuButton(p,buy) || CoinPouch.balance(p)!=192,"paid before claiming");
        h.assertTrue(menu.clickMenuButton(p,CLAIM+1) && !menu.clickMenuButton(p,CLAIM+1)
                && p.getInventory().countItem(Pattern.WARD.scroll.get())==1,"gift duplicated");
        h.assertTrue(menu.clickMenuButton(p,LEARN+3) && Pattern.GUARD.known(p) && !menu.clickMenuButton(p,LEARN+2),"wrong lesson");
        h.assertTrue(menu.clickMenuButton(p,buy) && !menu.clickMenuButton(p,buy) && CoinPouch.balance(p)==120
                && p.getInventory().countItem(Pattern.THUNDER.scroll.get())==1,"price or limit");
        h.succeed();
    }
    @GameTest(template="empty") public static void roomForBothRewards(GameTestHelper h) {
        var p=player(h); var menu=menu(h,p,true);
        menu.clickMenuButton(p,ACCEPT+1); Commission.returned(p,3);
        for (int i=0;i<35;i++) p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        h.assertFalse(menu.clickMenuButton(p,CLAIM+1) || CoinPouch.balance(p)!=0 || p.totalExperience!=0,"partial payment");
        p.getInventory().setItem(0,new ItemStack(Fuzhou.COIN.get(),40));
        h.assertTrue(menu.clickMenuButton(p,CLAIM+1) && CoinPouch.balance(p)==64 && p.getInventory().countItem(Pattern.WARD.scroll.get())==1,"stacking payout");
        h.succeed();
    }
    @GameTest(template="empty") public static void scrollsAndTraces(GameTestHelper h) {
        var p=player(h);
        for (var design:Pattern.ALL) {
            if (design.scroll==null) continue;
            int n=design.ordinal(); var tome=design.scroll.get();
            var menu=WorkshopTests.table(p,design.ingredient.get(),16);
            menu.submit(Trace.guide(n));
            h.assertTrue(menu.pattern()==n && menu.locked() && !menu.mastered(n),"locked "+design);
            var stack=new ItemStack(tome,2);
            p.setItemInHand(MAIN_HAND,stack);
            tome.use(h.getLevel(),p,MAIN_HAND); tome.use(h.getLevel(),p,MAIN_HAND);
            h.assertTrue(stack.getCount()==1 && design.known(p) && !menu.mastered(n),"duplicate "+design);
            menu.submit(Trace.guide(n));
            int size=design==Pattern.THUNDER ? 8 : 16;
            h.assertTrue(menu.mastered(n) && menu.limit()==size && menu.clickMenuButton(p,0),"batch "+design);
            WorkshopTests.take(menu,p);
            h.assertTrue(p.getInventory().countItem(design.charm.get())==size && menu.inputs.getItem(2).getCount()==16-size
                    && menu.inputs.getItem(3).getDamageValue()==size,"settlement "+design);
        }
        var copy=player(h); copy.getPersistentData().merge(p.getPersistentData().copy());
        h.assertTrue(Handbook.knowledge(copy).getInt("patterns")==252 && Pattern.THUNDER.known(copy)
                && !Pattern.THUNDER.known(player(h)),"knowledge scope"); h.succeed();
    }
    @GameTest(template="empty") public static void cleanseSelective(GameTestHelper h) {
        var p=player(h); var q=player(h); var item=Charm.CLEANSE.get();
        var stack=new ItemStack(item,5); p.setItemInHand(MAIN_HAND,stack);
        q.addEffect(new MobEffectInstance(MobEffects.POISON,200));
        q.addEffect(new MobEffectInstance(MobEffects.WITHER,200));
        q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,200));
        item.interactLivingEntity(stack,p,q,MAIN_HAND);
        h.assertTrue(stack.getCount()==5 && !p.getCooldowns().isOnCooldown(item),"unrelated effects");
        for (int i=1;i<=3;i++) {
            for (int k=0;k<i;k++) CorpsePoison.infect(q);
            q.addEffect(new MobEffectInstance(Sealing.FEAR,60));
            item.interactLivingEntity(stack,p,q,MAIN_HAND);
            h.assertTrue(!q.hasEffect(CorpsePoison.POISON) && !q.hasEffect(Sealing.FEAR) && q.hasEffect(MobEffects.POISON)
                    && q.hasEffect(MobEffects.WITHER) && q.hasEffect(MobEffects.WEAKNESS) && p.getCooldowns().isOnCooldown(item),"stage "+i);
            p.getCooldowns().removeCooldown(item);
        }
        CorpsePoison.infect(p); item.use(h.getLevel(),p,MAIN_HAND);
        h.assertTrue(stack.getCount()==1 && !p.hasEffect(CorpsePoison.POISON),"self cleanse"); h.succeed();
    }
    @GameTest(template="empty") public static void guardAndPrayer(GameTestHelper h) {
        var p=player(h); var q=player(h); var item=Charm.GUARD.get();
        var stack=new ItemStack(item,3); p.setItemInHand(MAIN_HAND,stack);
        item.interactLivingEntity(stack,p,q,MAIN_HAND); item.use(h.getLevel(),p,MAIN_HAND);
        h.assertTrue(!p.hasEffect(Charm.SHELTER) && q.getEffect(Charm.SHELTER).getDuration()==900 && stack.getCount()==2,"guard cooldown");
        q.getEffect(Charm.SHELTER).tick(q,() -> {}); p.getCooldowns().removeCooldown(item);
        item.interactLivingEntity(stack,p,q,MAIN_HAND);
        q.hurt(q.damageSources().generic(),10);
        h.assertTrue(q.getEffect(Charm.SHELTER).getDuration()==900 && Math.abs(q.getHealth()-11.5f)<.01f,"15 percent");
        Prayer.grant(q); q.invulnerableTime=0; q.setHealth(20);
        q.hurt(q.damageSources().mobAttack(h.spawn(EntityType.ZOMBIE,P.west())),10);
        h.assertTrue(Math.abs(q.getHealth()-12)<.01f,"20 percent"); h.succeed();
    }
    private static Player aim(GameTestHelper h) {
        var p=player(h);
        p.setPos(h.absolutePos(P.north(3)).getBottomCenter()); p.setYRot(0); p.setXRot(0);
        p.setItemInHand(MAIN_HAND,new ItemStack(Charm.THUNDER.get(),3));
        return p;
    }
    @GameTest(template="empty") public static void noLightningThroughWalls(GameTestHelper h) {
        var p=aim(h); var item=Charm.THUNDER.get();
        item.use(h.getLevel(),p,MAIN_HAND);
        var z=h.spawn(EntityType.HUSK,P); z.setBaby(false);
        h.setBlock(P.north().above(),Blocks.STONE); item.use(h.getLevel(),p,MAIN_HAND);
        h.setBlock(P.north().above(),Blocks.AIR); Sealing.bind(z); item.use(h.getLevel(),p,MAIN_HAND);
        h.assertTrue(p.getMainHandItem().getCount()==3 && !p.getCooldowns().isOnCooldown(item) && z.getHealth()==20,"miss, cover or sealed");
        h.succeed();
    }
    @GameTest(template="empty") public static void indoorThunder(GameTestHelper h) {
        var p=aim(h); var item=Charm.THUNDER.get();
        var target=h.spawn(EntityType.IRON_GOLEM,P); var enemy=h.spawn(EntityType.HUSK,P.east(2));
        var other=h.spawn(EntityType.PIG,P.west(2)); var safe=h.spawn(EntityType.ZOMBIE,P.south(2));
        Sealing.bind(safe);
        var pet=h.spawn(EntityType.WOLF,P.south()); pet.tame(p);
        h.setBlock(P.above(3),Blocks.OAK_PLANKS);
        float before=target.getHealth(); item.use(h.getLevel(),p,MAIN_HAND); item.use(h.getLevel(),p,MAIN_HAND);
        h.assertTrue(target.getHealth()==before-12 && enemy.getHealth()==10 && other.getHealth()==other.getMaxHealth()
                && safe.getHealth()==20 && !Charm.valid(p,pet) && !Charm.valid(p,player(h)),"primary, splash or protection");
        h.assertTrue(p.getMainHandItem().getCount()==2 && p.getCooldowns().isOnCooldown(item)
                && h.getBlockState(P.above(3)).is(Blocks.OAK_PLANKS) && !target.isOnFire(),"thunder cost, fire or terrain");
        h.succeed();
    }
    @GameTest(template="empty") public static void spiritThunder(GameTestHelper h) {
        var p=aim(h); var target=h.spawn(EntityType.HUSK,P); target.setBaby(false);
        Charm.THUNDER.get().use(h.getLevel(),p,MAIN_HAND);
        h.assertTrue(!target.isAlive() && p.getMainHandItem().getCount()==2,"spirit damage"); h.succeed();
    }
}
