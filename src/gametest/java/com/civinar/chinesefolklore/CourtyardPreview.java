package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Courtyard.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.*;
import vazkii.patchouli.api.PatchouliAPI;

/** Real client interactions and photos in a disposable garden. */
final class CourtyardPreview {
    private static int ticks;
    private static BlockPos base;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static void check(boolean ok,String message) {if(!ok)throw new IllegalStateException(message);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var uuid=mc.player.getUUID();var server=mc.getSingleplayerServer();
        server.execute(()->{
            try {action.accept(server.getPlayerList().getPlayer(uuid));}
            catch(Throwable e) {failure=e;} finally {pending=false;}
        });
    }
    private static BlockPos left() {return base.offset(-1,1,0);}
    private static BlockPos right() {return base.offset(1,1,0);}
    private static BlockPos table() {return base.offset(-4,0,4);}
    private static BlockPos stool() {return table().west();}
    private static BlockState block(String name) {return BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState();}
    private static BlockState south(Block b) {return b.defaultBlockState().setValue(HORIZONTAL_FACING,Direction.SOUTH);}
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);
    }
    static BlockPos garden(ServerPlayer p) {
        base=new BlockPos(p.getBlockX(),-59,p.getBlockZ());var w=p.serverLevel();w.setDayTime(3000);w.setWeatherParameters(20000,0,false,false);
        p.setGameMode(GameType.SURVIVAL);p.getAbilities().mayfly=true;p.getAbilities().invulnerable=true;p.getAbilities().flying=true;p.onUpdateAbilities();
        for(int x=-14;x<=14;x++)for(int z=-5;z<=16;z++) {
            boolean path=Math.abs(x)<=1 || z==4;
            w.setBlock(base.offset(x,-1,z),block(path?"polished_bluestone":(x+2*z)%7==0?"blue_bricks":"bluestone"),3);
        }
        for(int x=-13;x<=13;x++) {
            int ax=Math.abs(x);
            for(int y=0;y<=4;y++) {
                var s=block(y==0?"blue_bricks":y==4?"dark_oak_carved_beam":"lime_wall");
                if(y>0 && y<=2 && ax>=4 && ax<=6)s=block("dark_oak_meander_lattice").setValue(LatticeBlock.ALONG_X,true);
                if(ax==2 || ax==8) {
                    s=block("vermilion_pillar");
                    w.setBlock(base.offset(x,y,-2),block("lime_wall"),3);
                }
                if(ax<2)s=y==3?Blocks.DARK_OAK_PLANKS.defaultBlockState():Blocks.STRIPPED_MANGROVE_WOOD.defaultBlockState();
                w.setBlock(base.offset(x,y,-1),s,3);
            }
            w.setBlock(base.offset(x,5,-1),block("roof_tiles"),3);
            w.setBlock(base.offset(x,5,0),block("eave_tile").setValue(HORIZONTAL_FACING,Direction.SOUTH),3);
            w.setBlock(base.offset(x,4,-2),block("lime_wall"),3);
            if(ax>=4 && ax<=6)for(int y=1;y<=2;y++)w.setBlock(base.offset(x,y,-2),Blocks.BIRCH_PLANKS.defaultBlockState(),3);
        }
        var door=Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.SOUTH);
        w.setBlock(base.north(),door,3);w.setBlock(base.north().above(),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),3);
        w.setBlock(base.above(3),south(WallDecor.PLAQUE.get()),3);
        for(int sign:new int[]{-1,1}) {
            w.setBlock(base.offset(sign,0,0),block("cloud_stone_bricks"),3);
            w.setBlock(base.offset(sign*3,0,0),block("blue_bricks"),3);
            w.setBlock(base.offset(sign*3,1,0),south(LAMP.get()),3);
            w.setBlock(base.offset(sign*3,3,0),LANTERN.get().defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.NORTH),3);
            for(int z=0;z<15;z++) {
                w.setBlock(base.offset(sign*9,0,z),block("blue_bricks"),3);
                for(int y=1;y<=3;y++)w.setBlock(base.offset(sign*9,y,z),block("lime_wall"),3);
                w.setBlock(base.offset(sign*9,4,z),block("roof_tiles"),3);
            }
            for(int x=4;x<9;x++)w.setBlock(base.offset(sign*x,0,0),Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true),3);
            for(int z:new int[]{2,6,10}) {
                w.setBlock(base.offset(sign*7,0,z),block("polished_bluestone"),3);
                w.setBlock(base.offset(sign*7,1,z),south(LAMP.get()),3);
            }
            var tree=base.offset(sign*7,0,4);
            for(int y=0;y<5;y++)w.setBlock(tree.above(y),LOG.get().defaultBlockState(),3);
            for(int y=3;y<=5;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)if(Math.abs(x)+Math.abs(z)+y<=7 && (x!=0 || z!=0 || y==5))
                w.setBlock(tree.offset(x,y,z),LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT,true),3);
        }
        w.setBlock(table(),south(DisplayTable.STONE.get()),3);
        for(var dir:Direction.Plane.HORIZONTAL)w.setBlock(table().relative(dir),STOOL.get().defaultBlockState().setValue(HORIZONTAL_FACING,dir.getOpposite()),3);
        var contents=(DisplayTable.Contents)w.getBlockEntity(table());
        contents.items.set(1,new ItemStack(Economy.RICE_BOWL.get()));contents.items.set(2,new ItemStack(Items.APPLE));contents.items.set(3,new ItemStack(Items.CAKE));contents.sync();
        return base;
    }
    private static void setup(ServerPlayer p) {
        garden(p);
        p.getInventory().clearContent();p.setItemInHand(MAIN_HAND,new ItemStack(SET.get()));view(p,0,.1,3.4,180,7);
    }
    private static void click(Minecraft mc,BlockPos pos,double u,double y,double v) {
        mc.gameMode.useItemOn(mc.player,MAIN_HAND,new BlockHitResult(Vec3.atBottomCenterOf(pos).add(u,y,v),Direction.UP,pos,false));
    }
    private static void shift(Minecraft mc,boolean down) {
        mc.player.setShiftKeyDown(down);mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player,down?
                ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY:ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY));
    }
    private static void guide(int page) {PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("courtyard"),page);}
    private static void bookPhoto(Minecraft mc,String name) throws Exception {
        check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"courtyard book");photo(mc,name);
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Courtyard preview failed",failure);
        if(pending)return;
        switch(++ticks) {
            case 12->{
                mc.options.fov().set(49);
                for(var b:List.of(LEFT.get(),RIGHT.get(),STOOL.get(),LAMP.get(),DisplayTable.STONE.get()))
                    for(var s:b.getStateDefinition().getPossibleStates())check(!mc.getBlockRenderer().getBlockModel(s).getQuads(s,null,mc.level.random).isEmpty(),"empty model "+s);
                run(mc,CourtyardPreview::setup);
            }
            case 65->mc.gameMode.useItem(mc.player,MAIN_HAND);
            case 90->run(mc,p->{var inv=p.getInventory();check(inv.countItem(SET.get())==0 && inv.countItem(LEFT.get().asItem())==1 && inv.countItem(RIGHT.get().asItem())==1 && p.getMainHandItem().is(LEFT.get().asItem()),"kit packet");});
            case 105->click(mc,left().below(),0,1,0);
            case 125->run(mc,p->{
                check(p.serverLevel().getBlockState(left())==south(LEFT.get()) && p.getMainHandItem().isEmpty(),"left placement");
                p.setItemInHand(MAIN_HAND,p.getInventory().removeItem(1,1));check(p.getMainHandItem().is(RIGHT.get().asItem()),"missing right lion");
            });
            case 145->click(mc,right().below(),0,1,0);
            case 165->run(mc,p->{
                check(p.serverLevel().getBlockState(right())==south(RIGHT.get()) && p.getMainHandItem().isEmpty(),"right placement");
                view(p,0,.31,3.95,180,5);System.out.println("FOLKLORE_LIONS_OK kit=1 left=1 right=1 placed=2");
            });
            case 190->{mc.getToasts().clear();mc.options.fov().set(36);}
            case 215->photo(mc,"court_lions.png");
            case 225->{mc.options.fov().set(49);run(mc,p->{p.setItemInHand(MAIN_HAND,new ItemStack(Rites.BELL.get()));view(p,-4,0,6.7,180,18);});}
            case 250->click(mc,table(),.24,.875,-.24);
            case 275->{
                var c=(DisplayTable.Contents)mc.level.getBlockEntity(table());check(c.items.get(0).is(Rites.BELL.get()),"missing bell sync");
                run(mc,p->{check(p.getMainHandItem().isEmpty(),"table cost");p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK));});
            }
            case 300->{shift(mc,true);click(mc,table(),.24,.875,-.24);shift(mc,false);}
            case 325->run(mc,p->{var c=(DisplayTable.Contents)p.serverLevel().getBlockEntity(table());check(c.angles[0]==1 && p.getMainHandItem().is(Items.STICK),"rotation packet");p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);});
            case 345->click(mc,table(),.24,.875,-.24);
            case 370->run(mc,p->{
                var c=(DisplayTable.Contents)p.serverLevel().getBlockEntity(table());check(c.items.get(0).isEmpty() && p.getInventory().countItem(Rites.BELL.get())==1,"retrieve packet");
                p.getInventory().clearContent();c.items.set(0,new ItemStack(Items.PUMPKIN_PIE));c.sync();view(p,-5,0,6.7,180,24);
            });
            case 395->click(mc,stool(),0,.5,0);
            case 420->{check(mc.player.getVehicle() instanceof Seating.Seat,"seat tracking");run(mc,p->check(p.isPassenger() && p.getVehicle().blockPosition().equals(stool()),"server seat"));}
            // Hold the actual key across client ticks so the next movement update cannot cancel the dismount.
            case 435->mc.options.keyShift.setDown(true);
            case 465->{
                mc.options.keyShift.setDown(false);check(!mc.player.isPassenger(),"stool dismount");run(mc,p->{
                    check(!p.isPassenger() && p.serverLevel().getEntitiesOfClass(Seating.Seat.class,new AABB(stool()).inflate(4)).isEmpty(),"seat cleanup");
                    System.out.println("FOLKLORE_STONE_SEAT_OK insert=1 turn=1 retrieval=1 seat=1 dismount=1 cleanup=ok");
                    p.setGameMode(GameType.SPECTATOR);view(p,-2.45,.89,6.9,152,29);
                });
            }
            case 500->photo(mc,"court_table.png");
            case 510->{mc.options.fov().set(58);run(mc,p->view(p,2.75,2.14,9.45,151,13));}
            case 550->photo(mc,"court_day.png");
            case 560->{mc.options.fov().set(32);run(mc,p->{p.serverLevel().setDayTime(14800);view(p,4.58,.49,2.55,146,12);});}
            case 615->photo(mc,"court_light.png");
            case 625->{mc.options.fov().set(57);run(mc,p->{view(p,0,1.05,9.2,180,3);});}
            case 670->photo(mc,"court_night.png");
            case 680->{mc.options.hideGui=false;mc.getToasts().clear();guide(0);}
            case 720->{bookPhoto(mc,"court_lion_book.png");guide(2);}
            case 760->{bookPhoto(mc,"court_table_book.png");System.out.println("FOLKLORE_COURTYARD_CLIENT_OK stonework_states=20 guide=4");mc.stop();}
        }
    }
}
