package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.id;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.FestiveHanging.*;
import static com.civinar.chinesefolklore.GardenDecor.FACE;
import static net.minecraft.world.InteractionHand.*;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import vazkii.patchouli.api.PatchouliAPI;

/** Verify actual wall / beam placement packets before photographing the finished eaves. */
final class HangingPreview {
    private static int ticks;
    private static BlockPos origin;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static void check(boolean ok, String message) { if (!ok) throw new IllegalStateException(message); }
    private static void run(Minecraft mc, Consumer<ServerPlayer> action) {
        pending = true;
        var id = mc.player.getUUID();
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            try { action.accept(server.getPlayerList().getPlayer(id)); }
            catch (Throwable e) { failure = e; } finally { pending = false; }
        });
    }
    private static BlockState block(String name) { return BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState(); }
    private static BlockPos wall(int x) { return origin.offset(x,2,1); }
    private static BlockPos hanging(int x) { return origin.offset(x,3,2); }
    private static void view(ServerPlayer p, double x, double y, double z, float yaw, float pitch) {
        p.connection.teleport(origin.getX()+.5+x,origin.getY()+y,origin.getZ()+.5+z,yaw,pitch);
    }
    private static void prepare(ServerPlayer p) {
        var w = p.serverLevel();
        origin = new BlockPos(p.getBlockX(),-59,p.getBlockZ());
        w.setDayTime(4200); w.setWeatherParameters(20000,0,false,false);
        p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent();
        p.getAbilities().mayfly=true; p.getAbilities().flying=true; p.getAbilities().invulnerable=true; p.onUpdateAbilities();
        for (int x=-12;x<=12;x++) {
            int a=Math.abs(x);
            for (int z=-4;z<=12;z++) w.setBlock(origin.offset(x,-1,z),block(a<=2?"polished_bluestone":"blue_bricks"),3);
            for (int y=0;y<=5;y++) {
                var back=block(y==0?"blue_bricks":"lime_wall");
                if (a==3 || a==6) back=block("vermilion_pillar");
                if (a>0 && a<=2 && y>=1 && y<=3) {
                    w.setBlock(origin.offset(x,y,-1),Blocks.BIRCH_PLANKS.defaultBlockState(),3);
                    back=block("dark_oak_meander_lattice").setValue(LatticeBlock.ALONG_X,true);
                }
                w.setBlock(origin.offset(x,y,0),back,3);
            }
            for (int z=0;z<=3;z++) w.setBlock(origin.offset(x,5,z),block("roof_tiles"),3);
            w.setBlock(origin.offset(x,4,2),block("vermilion_carved_beam"),3);
            w.setBlock(origin.offset(x,5,4),block("eave_tile").setValue(FACE,Direction.SOUTH),3);
        }
        for (int sign : new int[]{-1,1}) {
            for (int y=0;y<5;y++) w.setBlock(origin.offset(4*sign,y,2),block(y==0?"square_base":"vermilion_pillar"),3);
            w.setBlock(hanging(3*sign),HouseholdLights.RED.get().defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.BEAM),3);
            var plant=origin.offset(3*sign,1,2);
            w.setBlock(plant.below(),block("cloud_stone_bricks"),3);
            w.setBlock(plant,Pottery.PLANTER.get().defaultBlockState(),3);
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.BAMBOO));
            w.getBlockState(plant).useItemOn(p.getMainHandItem(),w,p,MAIN_HAND,GardenDecorTests.hit(plant,Direction.UP));
        }
        p.setItemInHand(MAIN_HAND,new ItemStack(KNOT.get()));
        view(p,0,1,4.24,180,1);
    }
    private static void place(Minecraft mc, int x, boolean onWall, InteractionHand hand) {
        var anchor = onWall ? wall(x).north() : hanging(x).above();
        var hit = onWall ? GardenDecorTests.hit(anchor,Direction.SOUTH) :
                new BlockHitResult(Vec3.atBottomCenterOf(anchor).add(0,3/16.0,0),Direction.DOWN,anchor,false);
        if (hand==OFF_HAND) check(!mc.gameMode.useItemOn(mc.player,MAIN_HAND,hit).consumesAction(),"offhand blocked");
        check(mc.gameMode.useItemOn(mc.player,hand,hit).consumesAction(),"place "+x);
    }
    private static void expect(Minecraft mc, BlockPos pos, Block piece, Mount mount) {
        var state=mc.level.getBlockState(pos);
        check(state.is(piece) && state.getValue(MOUNT)==mount && state.getValue(FACE)==Direction.SOUTH,"sync "+state);
    }
    private static void prepareCreative(ServerPlayer p) {
        var w=p.serverLevel();
        check(w.getBlockState(wall(0)).is(KNOT.get()) && w.getBlockState(hanging(-1)).is(SILK.get())
                && w.getBlockState(hanging(1)).is(SILK.get()) && w.getBlockState(hanging(0)).is(STREAMERS.get())
                && p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty(),"server placements");
        System.out.println("FOLKLORE_HANGINGS_PACKETS_OK wall=1 beam=3 main=2 offhand=2");
        p.setGameMode(GameType.CREATIVE);
        p.setItemInHand(OFF_HAND,new ItemStack(KNOT.get(),2));
    }
    private static void decorate(ServerPlayer p) {
        for (int x : new int[]{-2,2}) {
            var s=p.serverLevel().getBlockState(hanging(x));
            check(s.is(KNOT.get()) && s.getValue(MOUNT)==Mount.BEAM && s.getValue(FACE)==Direction.SOUTH,"creative placement "+s);
        }
        check(p.isCreative() && p.getMainHandItem().isEmpty() && ItemStack.matches(p.getOffhandItem(),new ItemStack(KNOT.get(),2)),
                "creative server inventory");
        System.out.println("FOLKLORE_HANGINGS_CREATIVE_OK offhand=2 consumed=0");
        p.setItemInHand(OFF_HAND,ItemStack.EMPTY);
        p.setGameMode(GameType.SPECTATOR); view(p,0,1.13,9.8,180,2.5f);
    }
    private static void row(ServerPlayer p) {
        var w=p.serverLevel();
        for (int x=-1;x<=1;x++) w.setBlock(hanging(x),STREAMERS.get().defaultBlockState()
                .setValue(FACE,Direction.SOUTH).setValue(MOUNT,Mount.BEAM),3);
        for (int x : new int[]{-2,2}) w.removeBlock(hanging(x),false);
        w.removeBlock(wall(0),false);
        view(p,-.82,1.50,5.96,192,-7);
    }
    private static void gallery(ServerPlayer p) {
        var w=p.serverLevel();
        var pieces=List.of(KNOT.get(),SILK.get(),STREAMERS.get());
        for (int x=-2;x<=2;x++) {
            w.removeBlock(hanging(x),false);
            for (int y=1;y<=3;y++) w.setBlock(origin.offset(x,y,0),block("lime_wall"),3);
            if (Math.abs(x)<=1) w.setBlock(wall(x),pieces.get(x+1).defaultBlockState().setValue(FACE,Direction.SOUTH),3);
        }
        view(p,.52,.93,4.72,173,1);
    }
    private static void guide(Minecraft mc, int page) {
        PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("festive_hangings"),page);
    }
    private static void spread(Minecraft mc, String name) throws Exception {
        check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"missing guide "+name);
        photo(mc,"hangings_book_"+name+".png");
    }
    static void tick(Minecraft mc) throws Exception {
        if (failure!=null) throw new IllegalStateException("Hanging preview",failure);
        if (pending) return;
        switch (++ticks) {
            case 12 -> {
                int count=0;
                for (var b : List.of(KNOT.get(),SILK.get(),STREAMERS.get())) for (var s : b.getStateDefinition().getPossibleStates()) {
                    var model=mc.getBlockRenderer().getBlockModel(s);
                    int quads=model.getQuads(s,null,mc.level.random).size();
                    check(quads>=12,"empty model "+s); count++;
                    if (s.getValue(MOUNT)==Mount.BEAM) {
                        var flat=s.setValue(MOUNT,Mount.CEILING);
                        int base=mc.getBlockRenderer().getBlockModel(flat).getQuads(flat,null,mc.level.random).size();
                        check(quads==base+12,"hook not attached "+s);
                    }
                }
                check(count==36,"wrong state count");
                System.out.println("FOLKLORE_HANGINGS_MODELS_OK states="+count+" hooks=12");
                mc.options.fov().set(46); run(mc,HangingPreview::prepare);
            }
            case 60 -> place(mc,0,true,MAIN_HAND);
            case 83 -> {
                expect(mc,wall(0),KNOT.get(),Mount.WALL); check(mc.player.getMainHandItem().isEmpty(),"knot cost");
                run(mc,p->p.setItemInHand(OFF_HAND,new ItemStack(SILK.get(),2)));
            }
            case 104 -> place(mc,-1,false,OFF_HAND);
            case 126 -> {
                expect(mc,hanging(-1),SILK.get(),Mount.BEAM); check(mc.player.getOffhandItem().getCount()==1,"first silk cost");
                place(mc,1,false,OFF_HAND);
            }
            case 148 -> {
                expect(mc,hanging(1),SILK.get(),Mount.BEAM); check(mc.player.getOffhandItem().isEmpty(),"second silk cost");
                run(mc,p->p.setItemInHand(MAIN_HAND,new ItemStack(STREAMERS.get())));
            }
            case 170 -> place(mc,0,false,MAIN_HAND);
            case 193 -> {
                expect(mc,hanging(0),STREAMERS.get(),Mount.BEAM); check(mc.player.getMainHandItem().isEmpty(),"streamer cost");
                run(mc,HangingPreview::prepareCreative);
            }
            case 215 -> {
                check(mc.player.getAbilities().instabuild && mc.player.getOffhandItem().is(KNOT.get().asItem()),"creative mode sync");
                place(mc,-2,false,OFF_HAND);
            }
            case 237 -> {
                expect(mc,hanging(-2),KNOT.get(),Mount.BEAM);
                check(mc.player.getOffhandItem().getCount()==2,"first creative cost");
                place(mc,2,false,OFF_HAND);
            }
            case 259 -> {
                expect(mc,hanging(2),KNOT.get(),Mount.BEAM);
                check(ItemStack.matches(mc.player.getOffhandItem(),new ItemStack(KNOT.get(),2)),"second creative cost");
                mc.getToasts().clear(); mc.options.fov().set(40); run(mc,HangingPreview::decorate);
            }
            case 309 -> photo(mc,"hangings_court.png");
            case 320 -> { mc.options.fov().set(30); run(mc,HangingPreview::row); }
            case 360 -> photo(mc,"hangings_row.png");
            case 371 -> run(mc,HangingPreview::gallery);
            case 412 -> photo(mc,"hangings_wall.png");
            case 424 -> { mc.options.hideGui=false; mc.getToasts().clear(); mc.options.guiScale().set(3); mc.resizeDisplay(); guide(mc,0); }
            case 467 -> { spread(mc,"knot"); guide(mc,2); }
            case 509 -> { spread(mc,"streamers"); System.out.println("FOLKLORE_HANGINGS_CLIENT_OK decorations=3 pages=4"); mc.stop(); }
        }
    }
}
