package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.CandleStand.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.InteractionHand.*;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import vazkii.patchouli.api.PatchouliAPI;

/** Survival placement, two-hand interaction and handbook verification in an integrated client. */
final class CandleStandPreview {
    private static int ticks;
    private static BlockPos origin;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static void check(boolean ok, String message) { if (!ok) throw new IllegalStateException(message); }
    private static void run(Minecraft mc, Consumer<ServerPlayer> action) {
        pending=true;
        var id=mc.player.getUUID(); var server=mc.getSingleplayerServer();
        server.execute(()->{
            try { action.accept(server.getPlayerList().getPlayer(id)); }
            catch (Throwable e) { failure=e; } finally { pending=false; }
        });
    }
    private static BlockPos piece(int x) { return origin.offset(x,1,2); }
    private static BlockState block(String key) { return BuiltInRegistries.BLOCK.get(id(key)).defaultBlockState(); }
    private static BlockState south(Block b) { return b.defaultBlockState().setValue(FACE,Direction.SOUTH); }
    private static void view(ServerPlayer p, double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(origin.getX()+.5+x,origin.getY()+y,origin.getZ()+.5+z,yaw,pitch);
    }
    private static void prepare(ServerPlayer p) {
        origin=new BlockPos(p.getBlockX(),-59,p.getBlockZ());
        var w=p.serverLevel(); w.setDayTime(3500); w.setWeatherParameters(20000,0,false,false);
        p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent();
        p.getAbilities().mayfly=true; p.getAbilities().flying=true; p.getAbilities().invulnerable=true; p.onUpdateAbilities();
        for (int x=-10;x<=10;x++) {
            int ax=Math.abs(x);
            for (int z=-4;z<=10;z++) w.setBlock(origin.offset(x,-1,z),block(ax<=2?"polished_bluestone":"blue_bricks"),3);
            for (int y=0;y<=4;y++) {
                var wall=block(y==0?"blue_bricks":"lime_wall");
                if (ax==3 || ax==5) wall=block("vermilion_pillar");
                if (ax>=1 && ax<=2 && y>0 && y<4) {
                    w.setBlock(origin.offset(x,y,-1),Blocks.BIRCH_PLANKS.defaultBlockState(),3);
                    wall=block("dark_oak_meander_lattice").setValue(LatticeBlock.ALONG_X,true);
                }
                w.setBlock(origin.offset(x,y,0),wall,3);
            }
            for (int z=0;z<=3;z++) w.setBlock(origin.offset(x,5,z),block("roof_tiles"),3);
            w.setBlock(origin.offset(x,4,2),block("dark_oak_carved_beam"),3);
        }
        for (int sign:new int[]{-1,1}) {
            for (int y=0;y<=4;y++) w.setBlock(origin.offset(4*sign,y,2),block(y==0?"square_base":"vermilion_pillar"),3);
            w.setBlock(origin.offset(3*sign,3,1),HouseholdLights.WHITE.get().defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.NORTH),3);
            var pos=piece(2*sign);
            w.setBlock(pos.below(),block("cloud_stone_bricks"),3);
            w.setBlock(pos,Pottery.PLANTER.get().defaultBlockState(),3);
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.BAMBOO));
            w.getBlockState(pos).useItemOn(p.getMainHandItem(),w,p,MAIN_HAND,GardenDecorTests.hit(pos,Direction.UP));
        }
        for (int x=-1;x<=1;x++) w.setBlock(piece(x).below(),south(DisplayTable.DARK.get()),3);
        w.setBlock(origin.offset(0,2,1),south(WallDecor.SCROLL.get()),3);
        p.setItemInHand(MAIN_HAND,new ItemStack(TABLET.get()));
        view(p,0,.15,4.8,180,16);
    }
    private static void sneak(Minecraft mc, boolean down) {
        mc.player.setShiftKeyDown(down);
        mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player,down?
                ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY:ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY));
    }
    private static void mount(Minecraft mc,int x) {
        var pos=piece(x).below();
        var target=new BlockHitResult(Vec3.atBottomCenterOf(pos).add(0,.875,0),Direction.UP,pos,false);
        sneak(mc,true);
        try { check(mc.gameMode.useItemOn(mc.player,MAIN_HAND,target).consumesAction(),"placement "+x); }
        finally { sneak(mc,false); }
    }
    private static void click(Minecraft mc,int x,InteractionHand hand) {
        var pos=piece(x);
        var target=new BlockHitResult(Vec3.atBottomCenterOf(pos).add(0,.35,.3),Direction.SOUTH,pos,false);
        if (hand==OFF_HAND) check(!mc.gameMode.useItemOn(mc.player,MAIN_HAND,target).consumesAction(),"offhand masked");
        check(mc.gameMode.useItemOn(mc.player,hand,target).consumesAction(),"unhandled "+hand);
    }
    private static void expect(Minecraft mc,int x,int stage) {
        var s=mc.level.getBlockState(piece(x));
        check(s.is(STAND.get()) && s.getValue(TABLE) && s.getValue(STAGE)==stage,"unexpected stand "+x+" "+s);
    }
    private static void book(Minecraft mc,int page) {
        PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("candle_stand"),page);
    }
    private static void spread(Minecraft mc,String key) throws Exception {
        check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"missing guide "+key);
        photo(mc,"memorial_book_"+key+".png");
    }
    static void tick(Minecraft mc) throws Exception {
        if (failure!=null) throw new IllegalStateException("Memorial preview",failure);
        if (pending) return;
        switch (++ticks) {
            case 12 -> {
                int n=0;
                for (var b : List.of(STAND.get(),TABLET.get())) for (var s:b.getStateDefinition().getPossibleStates()) {
                    var model=mc.getBlockRenderer().getBlockModel(s);
                    check(!model.getQuads(s,null,mc.level.random).isEmpty(),"empty model "+s); n++;
                }
                check(n==32,"stand and tablet states "+n);
                System.out.println("FOLKLORE_MEMORIAL_MODELS_OK nonempty="+n);
                mc.options.fov().set(48); run(mc,CandleStandPreview::prepare);
            }
            case 55 -> mount(mc,0);
            case 72 -> {
                var state=mc.level.getBlockState(piece(0));
                check(state.is(TABLET.get()) && state.getValue(TABLE) && state.getValue(FACE)==Direction.SOUTH
                        && mc.player.getMainHandItem().isEmpty(),"tablet placement "+state);
                run(mc,p->p.setItemInHand(MAIN_HAND,new ItemStack(STAND.get(),2)));
            }
            case 90 -> mount(mc,-1);
            case 107 -> { expect(mc,-1,EMPTY); check(mc.player.getMainHandItem().getCount()==1,"stand cost"); mount(mc,1); }
            case 125 -> {
                expect(mc,1,EMPTY); check(mc.player.getMainHandItem().isEmpty(),"second stand");
                run(mc,p->p.setItemInHand(OFF_HAND,new ItemStack(Rites.CANDLE.get(),2)));
            }
            case 143 -> click(mc,-1,OFF_HAND);
            case 162 -> { expect(mc,-1,READY); check(mc.player.getOffhandItem().getCount()==1,"red candle count"); click(mc,1,OFF_HAND); }
            case 181 -> {
                expect(mc,1,READY); check(mc.player.getOffhandItem().isEmpty(),"candle cost");
                run(mc,p->p.setItemInHand(OFF_HAND,new ItemStack(Items.FLINT_AND_STEEL)));
            }
            case 199 -> click(mc,-1,OFF_HAND);
            case 217 -> {
                expect(mc,-1,LIT); check(mc.player.getOffhandItem().getDamageValue()==1,"offhand ignition");
                run(mc,p->{p.setItemInHand(OFF_HAND,ItemStack.EMPTY); p.setItemInHand(MAIN_HAND,new ItemStack(Items.FIRE_CHARGE));});
            }
            case 235 -> click(mc,1,MAIN_HAND);
            case 254 -> { expect(mc,1,LIT); check(mc.player.getMainHandItem().isEmpty(),"charge cost"); click(mc,-1,MAIN_HAND); }
            case 272 -> { expect(mc,-1,READY); expect(mc,1,LIT); click(mc,-1,MAIN_HAND); }
            case 290 -> {
                expect(mc,-1,EMPTY);
                check(mc.player.getMainHandItem().is(Rites.CANDLE.get().asItem()),"candle return");
                click(mc,-1,MAIN_HAND);
            }
            case 307 -> { expect(mc,-1,READY); run(mc,p->p.setItemInHand(MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL))); }
            case 325 -> click(mc,-1,MAIN_HAND);
            case 345 -> {
                expect(mc,-1,LIT); expect(mc,1,LIT);
                check(mc.player.getMainHandItem().getDamageValue()==1,"relight");
                mc.getToasts().clear(); mc.options.fov().set(42);
                run(mc,p->{
                    var w=p.serverLevel();
                    check(w.getBlockState(piece(0)).is(TABLET.get()) && Rites.litCandles(w.getBlockState(piece(-1)))
                            + Rites.litCandles(w.getBlockState(piece(1)))==2,"server mismatch");
                    System.out.println("FOLKLORE_MEMORIAL_PACKETS_OK tablet=placed stands=2 candles=2 flint=offhand charge=main snuff=1 return=1 relight=1");
                    p.getInventory().clearContent(); p.setGameMode(GameType.SPECTATOR); view(p,0,.55,7.3,180,5);
                });
            }
            case 391 -> photo(mc,"memorial_hall.png");
            case 399 -> { mc.options.fov().set(32); run(mc,p->view(p,-.64,.10,5.02,190,8)); }
            case 438 -> photo(mc,"memorial_pair.png");
            case 445 -> { mc.options.fov().set(33); run(mc,p->view(p,.57,.18,4.11,176,13)); }
            case 487 -> photo(mc,"memorial_detail.png");
            case 498 -> { mc.options.hideGui=false; mc.getToasts().clear(); mc.options.guiScale().set(3); mc.resizeDisplay(); book(mc,0); }
            case 540 -> { spread(mc,"stand"); book(mc,2); }
            case 577 -> {
                spread(mc,"tablet"); System.out.println("FOLKLORE_CANDLE_STAND_CLIENT_OK fittings=2 recipes=4 pages=4"); mc.stop();
            }
        }
    }
}
