package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.Pottery.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import vazkii.patchouli.api.PatchouliAPI;

/** Exercise both vessels through real client clicks before taking the catalogue photos. */
final class PotteryPreview {
    private static int ticks;
    private static BlockPos base;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static void check(boolean ok, String message) { if (!ok) throw new IllegalStateException(message); }
    private static void run(Minecraft mc, Consumer<ServerPlayer> action) {
        pending = true;
        var uuid = mc.player.getUUID(); var server = mc.getSingleplayerServer();
        server.execute(() -> {
            try { action.accept(server.getPlayerList().getPlayer(uuid)); }
            catch (Throwable e) { failure = e; } finally { pending = false; }
        });
    }
    private static BlockPos jar() { return base.offset(5,1,1); }
    private static BlockPos pot() { return base.offset(-5,1,1); }
    private static void view(ServerPlayer p, double x, double y, double z, float yaw, float pitch) {
        p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);
    }
    private static BlockHitResult top(BlockPos pos, double y) {
        return new BlockHitResult(Vec3.atBottomCenterOf(pos).add(0,y,0), Direction.UP, pos, false);
    }
    private static void click(Minecraft mc, BlockPos pos, double height) {
        check(mc.gameMode.useItemOn(mc.player,MAIN_HAND,top(pos,height)).consumesAction(), "unhandled click " + pos);
    }
    private static void setup(ServerPlayer p) {
        base = CourtyardPreview.garden(p);
        var w = p.serverLevel(); p.getInventory().clearContent();
        for (int side : new int[]{-1,1}) {
            var lion = side<0 ? Courtyard.LEFT.get() : Courtyard.RIGHT.get();
            w.setBlock(base.offset(side,1,0),lion.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH),3);
            w.removeBlock(base.offset(side*3,1,0),false);
        }
        var flowers = new ItemLike[]{Items.BAMBOO, SAPLING.get(), Items.ROSE_BUSH, Items.CORNFLOWER};
        for (int i=0; i<4; i++) {
            var j = jar().offset(i-2,0,0); var f = pot().offset(i-1,0,0);
            var stand = BuiltInRegistries.BLOCK.get(id("cloud_stone_bricks")).defaultBlockState();
            w.setBlock(j.below(),stand,3); w.setBlock(f.below(),stand,3);
            if (!j.equals(jar())) w.setBlock(j,JAR.get().defaultBlockState().setValue(WATER,i),3);
            if (f.equals(pot())) continue;
            w.setBlock(f,PLANTER.get().defaultBlockState(),3);
            p.setItemInHand(MAIN_HAND,new ItemStack(flowers[i]));
            w.getBlockState(f).useItemOn(p.getMainHandItem(),w,p,MAIN_HAND,top(f,.375));
            check(p.getMainHandItem().isEmpty(),"background plant " + i);
        }
        p.setItemInHand(MAIN_HAND,new ItemStack(JAR.get())); view(p,5,1.12,3.9,180,24);
    }
    private static ItemStack plant(Minecraft mc) { return ((Plant)mc.level.getBlockEntity(pot())).stack(); }
    static void tick(Minecraft mc) throws Exception {
        if (failure!=null) throw new IllegalStateException("Pottery preview failed",failure);
        if (pending) return;
        switch (++ticks) {
            case 12 -> {
                mc.options.fov().set(48);
                var empty = JAR.get().defaultBlockState(); var renderer = mc.getBlockRenderer();
                int baseQuads = renderer.getBlockModel(empty).getQuads(empty,null,mc.level.random).size();
                check(baseQuads>0,"empty jar model");
                for (int i=1; i<=3; i++) {
                    var state = empty.setValue(WATER,i);
                    check(renderer.getBlockModel(state).getQuads(state,null,mc.level.random).size()==baseQuads+1,"water surface " + i);
                }
                run(mc,PotteryPreview::setup);
            }
            case 65 -> click(mc,jar().below(),1);
            case 88 -> run(mc,p->{
                check(p.getMainHandItem().isEmpty() && p.serverLevel().getBlockState(jar()).getValue(WATER)==0,"jar placement");
                p.setItemInHand(MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
            });
            case 108 -> click(mc,jar(),.875);
            case 128 -> {
                check(mc.level.getBlockState(jar()).getValue(WATER)==3 && mc.player.getMainHandItem().is(Items.BUCKET),"bucket sync");
                run(mc,p->p.setItemInHand(MAIN_HAND,new ItemStack(Items.GLASS_BOTTLE)));
            }
            case 148 -> click(mc,jar(),.875);
            case 168 -> {
                check(mc.level.getBlockState(jar()).getValue(WATER)==2 && ItemStack.matches(mc.player.getMainHandItem(),
                        PotionContents.createItemStack(Items.POTION,Potions.WATER)),"bottle sync");
                run(mc,p->p.setItemInHand(MAIN_HAND,new ItemStack(Items.WATER_BUCKET)));
            }
            case 188 -> click(mc,jar(),.875);
            case 210 -> run(mc,p->{
                var w = p.serverLevel();
                check(p.getMainHandItem().is(Items.WATER_BUCKET) && w.getBlockState(jar()).getValue(WATER)==2 && w.isEmptyBlock(jar().above()),"bucket overflow");
                System.out.println("FOLKLORE_JAR_OK levels=0,3,2 overflow=blocked");
                p.setItemInHand(MAIN_HAND,new ItemStack(PLANTER.get())); view(p,-5,1.2,3.6,180,28);
            });
            case 235 -> click(mc,pot().below(),1);
            case 255 -> run(mc,p->{
                check(p.getMainHandItem().isEmpty() && p.serverLevel().getBlockState(pot()).is(PLANTER.get()),"planter placement");
                p.setItemInHand(MAIN_HAND,new ItemStack(Items.BAMBOO));
            });
            case 275 -> click(mc,pot(),.375);
            case 295 -> {
                check(plant(mc).is(Items.BAMBOO) && mc.player.getMainHandItem().isEmpty(),"bamboo sync");
                click(mc,pot(),.375);
            }
            case 315 -> {
                check(plant(mc).isEmpty() && mc.player.getInventory().countItem(Items.BAMBOO)==1,"plant return");
                run(mc,p->p.setItemInHand(MAIN_HAND,new ItemStack(SAPLING.get())));
            }
            case 335 -> click(mc,pot(),.375);
            case 355 -> {
                check(plant(mc).is(SAPLING.get().asItem()) && mc.player.getMainHandItem().isEmpty(),"peach sync");
                run(mc,p->{
                    check(((Plant)p.serverLevel().getBlockEntity(pot())).stack().is(SAPLING.get().asItem()),"missing server plant");
                    System.out.println("FOLKLORE_PLANTER_OK bamboo=1 take=1 peach=1");
                    p.setGameMode(GameType.SPECTATOR); view(p,-3.75,1.18,4.72,169,18);
                });
            }
            case 375 -> { mc.getToasts().clear(); mc.options.fov().set(40); }
            case 410 -> photo(mc,"pottery_plants.png");
            // Stay between the eaves and the peach canopy so all four surfaces remain visible.
            case 418 -> run(mc,p->view(p,4.5,3.8,1.4,180,84));
            case 456 -> photo(mc,"pottery_levels.png");
            case 465 -> { mc.options.fov().set(52); run(mc,p->view(p,0,1.68,9.5,180,9)); }
            case 510 -> photo(mc,"pottery_garden.png");
            case 520 -> { mc.options.hideGui=false; mc.getToasts().clear(); PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("pottery"),0); }
            case 560 -> {
                check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"pottery guide");
                photo(mc,"pottery_book.png"); System.out.println("FOLKLORE_POTTERY_CLIENT_OK water=4 plants=4 recipes=2"); mc.stop();
            }
        }
    }
}
