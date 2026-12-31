package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Opt-in temporary courtyard, model checks and client/server lighting synchronization. */
final class LightsPreview {
    private static int ticks;
    private static BlockPos base;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static void require(boolean ok,String what) { if(!ok)throw new IllegalStateException(what); }
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();
        server.execute(()->{try{action.accept(server.getPlayerList().getPlayer(uuid));}catch(Throwable e){failure=e;}finally{pending=false;}});
    }
    private static Block block(String name) { return BuiltInRegistries.BLOCK.get(id(name)); }
    private static void put(ServerLevel w,int x,int y,int z,Block b) { put(w,x,y,z,b.defaultBlockState()); }
    private static void put(ServerLevel w,int x,int y,int z,BlockState s) { w.setBlock(base.offset(x,y,z),s,3); }
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);
    }
    private static void court(ServerPlayer p) {
        var w=p.serverLevel();p.setGameMode(GameType.SPECTATOR);w.setDayTime(4000);w.setWeatherParameters(20000,0,false,false);
        base=new BlockPos(p.getBlockX(),-55,p.getBlockZ());
        for(int x=-11;x<=11;x++)for(int z=-5;z<=11;z++) {
            put(w,x,-2,z,Blocks.STONE);put(w,x,-1,z,block(x%3==0?"polished_bluestone":"bluestone"));
        }
        for(int x=-9;x<=9;x++) {
            for(int y=0;y<=4;y++) {
                put(w,x,y,-3,block(x%4==0?"vermilion_pillar":y==0?"blue_bricks":y==4?"dark_oak_carved_beam":"lime_wall"));
                if(x==-7 || x==7)put(w,x,y,0,block("vermilion_pillar"));
            }
            put(w,x,5,-3,block("roof_tiles"));put(w,x,4,-2,block("eave_tile").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
            if(x>=-7 && x<=7)put(w,x,3,0,Blocks.DARK_OAK_PLANKS);
        }
        var lamps=LightsTests.lamps();
        for(int i=0;i<6;i++)put(w,-5+i*2,2,0,lamps.get(i));
        for(int x:new int[]{-8,8}) { put(w,x,0,1,Blocks.POLISHED_ANDESITE);put(w,x,1,1,Blocks.POTTED_BAMBOO); }
        for(int i=0;i<4;i++) {
            int x=-3+i*2;
            put(w,x,1,-3,Blocks.GLASS);put(w,x,1,-2,block(HouseholdLights.CUTS.get(i)).defaultBlockState().setValue(PaperCut.FACE,Direction.SOUTH));
        }
        for(int x=-4;x<=4;x++)for(int z=4;z<=8;z++)put(w,x,-1,z,Blocks.WATER);
        for(int[] at:new int[][]{{-2,5},{1,5},{3,7}})put(w,at[0],0,at[1],HouseholdLights.RIVER.get());
        view(p,0,1.1,8.3,180,-1);
    }
    private static void checkMounts(Minecraft mc) {
        int states=0;
        for (var lamp : BeamLanternTests.lanterns()) for (var state : lamp.getStateDefinition().getPossibleStates()) {
            var flat=state.setValue(PeachLantern.SUPPORT,PeachLantern.Mount.UP);
            var body=mc.getBlockRenderer().getBlockModel(flat).getQuads(flat,null,mc.level.random);
            var quads=mc.getBlockRenderer().getBlockModel(state).getQuads(state,null,mc.level.random);
            if (state.is(Nian.LANTERN.get())) {
                // The sculpted lantern has four reliefs in addition to the frame and tassels.
                var face=id("block/nian_lantern_"+(PeachLantern.isLit(state)?"on":"off"));
                var sides=EnumSet.noneOf(Direction.class);
                int panels=0;
                for (var quad : quads) if (quad.getSprite().contents().name().equals(face)) {
                    sides.add(quad.getDirection());
                    panels++;
                }
                require(body.size()==180 && panels==4 && sides.equals(EnumSet.of(Direction.NORTH,Direction.EAST,
                        Direction.SOUTH,Direction.WEST)),"incomplete Nian lantern "+state+" panels="+panels+" sides="+sides);
            } else {
                require(body.size()>=24 && body.size()<=60,"unexpected lantern body "+state+" faces="+body.size());
            }
            require(quads.size()-body.size()==(state==flat?0:12),"missing or duplicate bracket "+state);
            states++;
        }
        require(states==168,"lantern states "+states);
        System.out.println("FOLKLORE_LANTERN_MODELS_OK states="+states+" beam=28 wall=112 ceiling=28");
    }
    private static void prepareBeams(ServerPlayer p) {
        var w=p.serverLevel();
        w.setDayTime(12300);
        for (int x=-7;x<=7;x++) {
            put(w,x,2,0,Blocks.AIR);
            put(w,x,3,0,block("vermilion_carved_beam"));
            for (int z=-2;z<=1;z++) put(w,x,4,z,block("roof_tiles"));
            if (Math.abs(x)==4) for (int y=0;y<4;y++) put(w,x,y,0,block(y==0?"square_base":"vermilion_pillar"));
            if (Math.abs(x)==3) {
                put(w,x,0,0,block("cloud_stone_bricks"));
                put(w,x,1,0,Blocks.POTTED_BAMBOO);
            }
        }
        // The recessed pillar at the centre of this courtyard has no solid wall face.
        for (int y=1;y<=3;y++) put(w,0,y,-3,block("lime_wall"));
        var row=List.of(HouseholdLights.STRING.get(),HouseholdLights.WHITE.get(),HouseholdLights.PALACE.get(),
                Nian.LANTERN.get(),HouseholdLights.SHADOW.get(),HouseholdLights.RED.get(),LANTERN.get());
        for (int x=-3;x<=3;x++) if (x!=0) put(w,x,2,0,row.get(x+3).defaultBlockState()
                .setValue(PeachLantern.SUPPORT,PeachLantern.Mount.BEAM));
        p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent();
        p.getAbilities().mayfly=true; p.getAbilities().flying=true; p.getAbilities().invulnerable=true; p.onUpdateAbilities();
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Nian.LANTERN.get(),2));
        view(p,0,.25,2.1,180,-36);
    }
    private static void click(Minecraft mc, BlockHitResult hit) {
        require(mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,hit).consumesAction(),"no interaction with "+mc.level.getBlockState(hit.getBlockPos())+" from "+hit.getDirection());
    }
    private static void checkNian(Minecraft mc,BlockPos pos,PeachLantern.Mount mount,int count) {
        var state=mc.level.getBlockState(pos);
        require(state.is(Nian.LANTERN.get()) && state.getValue(PeachLantern.SUPPORT)==mount && PeachLantern.isLit(state),"client "+state);
        require(mc.player.getMainHandItem().getCount()==count,"placement cost "+count);
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Lighting preview failed",failure);
        if(pending)return;
        int n=++ticks;
        switch(n) {
            case 12 -> { checkMounts(mc); mc.options.fov().set(50);run(mc,LightsPreview::court); }
            case 100 -> photo(mc,"lights_six.png");
            case 105 -> run(mc,p->{
                var w=p.serverLevel();var at=base.offset(-3,2,0);p.setGameMode(GameType.CREATIVE);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                HouseholdLights.RED.get().useWithoutItem(w.getBlockState(at),w,at,p,new BlockHitResult(at.getCenter(),Direction.SOUTH,at,false));
                require(!PeachLantern.isLit(w.getBlockState(at)),"server switch");
            });
            case 120 -> {
                require(!PeachLantern.isLit(mc.level.getBlockState(base.offset(-3,2,0))),"client manual off");
                run(mc,p->put(p.serverLevel(),-2,2,0,Blocks.REDSTONE_BLOCK));
            }
            case 135 -> {
                require(PeachLantern.isLit(mc.level.getBlockState(base.offset(-3,2,0))),"client power override");
                run(mc,p->put(p.serverLevel(),-2,2,0,Blocks.AIR));
            }
            case 150 -> {
                require(!PeachLantern.isLit(mc.level.getBlockState(base.offset(-3,2,0))),"client restore");
                System.out.println("FOLKLORE_LIGHT_SYNC_OK manual=off powered=on restored=off");
                run(mc,p->{p.setGameMode(GameType.SPECTATOR);put(p.serverLevel(),-3,2,0,HouseholdLights.RED.get());view(p,0,.05,2.6,180,0);});
                mc.options.fov().set(58);
            }
            case 210 -> photo(mc,"lights_cuts.png");
            case 215 -> {
                mc.options.fov().set(64);
                run(mc,p->{p.serverLevel().setDayTime(13200);view(p,6.7,3,10.2,143,25);});
            }
            case 300 -> {
                for(int[] at:new int[][]{{-2,5},{1,5},{3,7}})require(mc.level.getBlockState(base.offset(at[0],0,at[1])).is(HouseholdLights.RIVER.get()),"river block sync");
                photo(mc,"lights_pond.png");
                mc.options.fov().set(42); run(mc,LightsPreview::prepareBeams);
            }
            case 330 -> {
                var beam=base.offset(0,3,0);
                click(mc,new BlockHitResult(net.minecraft.world.phys.Vec3.atBottomCenterOf(beam).add(0,3/16.0,0),Direction.DOWN,beam,false));
            }
            case 350 -> {
                checkNian(mc,base.offset(0,2,0),PeachLantern.Mount.BEAM,1);
                run(mc,p->{
                    require(p.serverLevel().getBlockState(base.offset(0,2,0)).getValue(PeachLantern.SUPPORT)==PeachLantern.Mount.BEAM
                            && p.getMainHandItem().getCount()==1,"server beam and cost");
                    view(p,0,.05,-.7,180,-18);
                });
            }
            case 370 -> click(mc,GardenDecorTests.hit(base.offset(0,2,-3),Direction.SOUTH));
            case 390 -> {
                checkNian(mc,base.offset(0,2,-2),PeachLantern.Mount.NORTH,0);
                run(mc,p->{
                    var wall=p.serverLevel().getBlockState(base.offset(0,2,-2));
                    require(wall.is(Nian.LANTERN.get()) && wall.getValue(PeachLantern.SUPPORT)==PeachLantern.Mount.NORTH
                            && p.getMainHandItem().isEmpty(),"server wall and cost");
                    System.out.println("FOLKLORE_LANTERN_PACKETS_OK survival=2 consumed=2");
                    p.setGameMode(GameType.SPECTATOR); view(p,1.85,1.24,-.74,124,7);
                });
                mc.getToasts().clear(); mc.options.fov().set(38);
            }
            case 425 -> photo(mc,"lights_wall.png");
            case 430 -> {
                mc.options.fov().set(39);
                run(mc,p->{put(p.serverLevel(),0,2,-2,Blocks.AIR);view(p,0,.35,8.2,180,-1);});
            }
            case 480 -> photo(mc,"lights_beams.png");
            case 485 -> {
                mc.options.fov().set(32);
                run(mc,p->view(p,-.56,.92,4.35,187,-2));
            }
            case 535 -> photo(mc,"lights_detail.png");
            case 550 -> {
                mc.options.hideGui=false; mc.getToasts().clear(); mc.options.guiScale().set(3); mc.resizeDisplay();
                vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("household_lights"),0);
            }
            case 572 -> {
                require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"intro page");
                photo(mc,"lights_intro.png");
            }
            case 574 -> vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("household_lights"),2);
            case 594 -> require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"first recipe page");
            case 596 -> vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("household_lights"),4);
            case 616 -> {require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"cut-paper recipe page");photo(mc,"lights_book.png");}
            case 618 -> vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("household_lights"),5);
            case 639 -> {
                require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"river instructions");
                System.out.println("FOLKLORE_LIGHTS_OK lanterns=6 cuts=4 river=3 book=6");
                System.out.println("FOLKLORE_LIGHTS_CLIENT_OK lanterns=7 beam=1 wall=1 book=6");mc.stop();
            }
        }
    }
}
