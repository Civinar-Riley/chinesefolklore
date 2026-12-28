package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.Ornament.*;
import java.util.List;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import top.theillusivec4.curios.api.CuriosApi;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class OrnamentTests {
    private static void equip(Player p,ItemStack item) {
        CuriosApi.getCuriosInventory(p).orElseThrow().setEquippedCurio(SLOT,0,item);
    }
    @GameTest(template="empty") public static void crafting(GameTestHelper h) {
        String e="minecraft:emerald",s="minecraft:string",c="copper_coin",g="minecraft:gold_ingot",a="king_armor_fragment";
        h.assertTrue(craft(h,3,c,e,s,s,e,e).is(PEACE.get()),"peace");
        h.assertTrue(craft(h,3,c,c,"peace_jade",c,g,c).is(LUCK.get()),"fortune");
        h.assertTrue(craft(h,2,"peace_jade","cinnabar","black_dog_blood","cinnabar").is(WARD.get()),"ward");
        h.assertTrue(craft(h,3,a,g,a,"cinnabar","broken_heart_mirror","red_cord",a,g,a).is(MIRROR.get()),"mirror");
        for (var item:ALL) {
            var s1=new ItemStack(item.get());h.assertTrue(s1.getMaxStackSize()==1 && !s1.isDamageableItem() && !s1.isEnchantable(),"durability or enchanting");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void bloodBottle(GameTestHelper h) {
        var w=h.getLevel();var blood=new ItemStack(Fuzhou.DOG_BLOOD.get());
        var grid=CraftingInput.of(2,2,List.of(new ItemStack(CINNABAR.get()),blood,new ItemStack(PEACE.get()),new ItemStack(CINNABAR.get())));
        var recipe=w.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,w).orElseThrow().value();
        var left=recipe.getRemainingItems(grid);
        h.assertTrue(left.get(1).is(Items.GLASS_BOTTLE) && left.get(1).getCount()==1 && left.stream().filter(s->!s.isEmpty()).count()==1,"one empty bottle");
        for (int n=1;n<=3;n++) {
            blood.set(Fuzhou.PORTIONS.get(),n);
            h.assertFalse(recipe.matches(grid,w) || w.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,w).isPresent(),"partial bottle "+n);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void separateSlots(GameTestHelper h) {
        var p=player(h);var pouch=EconomyTests.wear(h,p);var inv=CuriosApi.getCuriosInventory(p).orElseThrow();
        var slot=inv.getStacksHandler(SLOT).orElseThrow().getStacks(); var belt=inv.getStacksHandler("belt").orElseThrow().getStacks();
        h.assertTrue(slot.getSlots()==1 && !slot.isItemValid(0,pouch) && !slot.isItemValid(0,new ItemStack(RitualWeapons.MIRROR.get())),"one dedicated slot");
        for (var item:ALL) {
            var s=new ItemStack(item.get());h.assertTrue(slot.isItemValid(0,s) && !belt.isItemValid(0,s),"wrong slot "+item);
            equip(p,s);h.assertTrue(worn(p).is(item.get()) && CoinPouch.equipped(p)==pouch,"displaced belt");equip(p,ItemStack.EMPTY);
        }
        h.assertTrue(worn(p).isEmpty(),"unequip");h.succeed();
    }
    @GameTest(template="empty") public static void fortune(GameTestHelper h) {
        var z=h.spawn(Fuzhou.QING.get(),P);var cow=h.spawn(EntityType.COW,P);
        int eligible=0;for (int i=0;i<100;i++) if (lucky(z,i)) eligible++;
        h.assertTrue(eligible==15 && !lucky(cow,0),"roll");z.getPersistentData().putBoolean(Escort.SUMMON,true);
        h.assertFalse(lucky(z,0),"bonus from king's guard");h.succeed();
    }
    private static float damage(Player p,LivingEntity attacker) {
        p.setHealth(20);p.invulnerableTime=0;p.hurt(p.damageSources().mobAttack(attacker),10);return 20-p.getHealth();
    }
    @GameTest(template="empty") public static void spiritDamage(GameTestHelper h) {
        var p=player(h);var z=h.spawn(EntityType.HUSK,P);var ghost=h.spawn(WanderingGhost.TYPE.get(),P);
        var k=h.spawn(CorpseKing.TYPE.get(),P);var cow=h.spawn(EntityType.COW,P);
        equip(p,new ItemStack(WARD.get()));h.assertTrue(damage(p,z)==9 && damage(p,ghost)==10 && damage(p,k)==10,"zombie tag");
        equip(p,new ItemStack(MIRROR.get()));h.assertTrue(damage(p,z)==8.5f && damage(p,k)==8.5f && damage(p,ghost)==8.5f && damage(p,cow)==10,"spirit tag");
        Prayer.grant(p);p.addEffect(new MobEffectInstance(Charm.SHELTER,900));
        h.assertTrue(damage(p,k)==6.5f && damage(p,cow)==8.5f,"additive mitigation");equip(p,ItemStack.EMPTY);
        h.assertTrue(damage(p,z)==8,"unequip");h.succeed();
    }
    @GameTest(template="empty") public static void fatalBlow(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();equip(p,new ItemStack(MIRROR.get()));p.setHealth(6);
        p.hurt(w.damageSources().magic(),6);
        var effect=p.getEffect(MobEffects.DAMAGE_RESISTANCE);
        h.assertTrue(p.getHealth()==1 && effect!=null && effect.getDuration()==60 && effect.getAmplifier()==2
                && until(p)==w.getGameTime()+24000 && seconds(p)==1200,"life saving");
        long before=until(p);equip(p,ItemStack.EMPTY);equip(p,new ItemStack(PEACE.get()));equip(p,new ItemStack(MIRROR.get()));
        h.assertTrue(until(p)==before,"reset on re-equip");p.invulnerableTime=0;p.hurt(w.damageSources().magic(),25);
        h.assertTrue(!p.isAlive() && until(p)==before,"second rescue");h.succeed();
    }
    @GameTest(template="empty") public static void absorption(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();equip(p,new ItemStack(MIRROR.get()));p.setHealth(5);
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,100));
        h.assertTrue(p.getAbsorptionAmount()==4,"absorption missing");p.hurt(w.damageSources().magic(),7);
        h.assertTrue(p.getHealth()==2 && p.getAbsorptionAmount()==0 && until(p)==0,"early activation");
        p.invulnerableTime=0;p.setAbsorptionAmount(4);p.hurt(w.damageSources().magic(),80);
        h.assertTrue(p.getHealth()==1 && p.getAbsorptionAmount()==0 && seconds(p)==1200,"lethal with extra hearts");h.succeed();
    }
    @GameTest(template="empty") public static void individualCooldown(GameTestHelper h) {
        var p=player(h);var q=player(h);var w=h.getLevel();var mirror=new ItemStack(MIRROR.get());
        equip(p,mirror);p.hurt(w.damageSources().magic(),50);equip(p,ItemStack.EMPTY);equip(q,mirror);
        h.assertTrue(seconds(p)==1200 && seconds(q)==0,"cooldown transferred with item");
        q.hurt(w.damageSources().magic(),50);h.assertTrue(q.getHealth()==1 && seconds(q)==1200,"other player");
        Handbook.knowledge(q).putLong("heartMirrorUntil",w.getGameTime()+1);h.assertTrue(seconds(q)==1,"round up");
        h.runAfterDelay(2,()->{
            q.invulnerableTime=0;h.assertTrue(seconds(q)==0,"expiry");q.hurt(w.damageSources().magic(),60);
            h.assertTrue(q.getHealth()==1 && seconds(q)==1200,"ready again");h.succeed();
        });
    }
}
