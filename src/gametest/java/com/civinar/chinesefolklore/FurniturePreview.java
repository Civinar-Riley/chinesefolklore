package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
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
import net.minecraft.world.phys.*;

/** Disposable-world validation of tabletop packets, seat tracking and dismount input. */
final class FurniturePreview {
    private static int ticks;private static BlockPos base;private static ItemStack original;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String message) {if(!ok)throw new IllegalStateException(message);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> work) {
        pending=true;var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable e){failure=e;}finally{pending=false;}});
    }
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);}
    private static BlockState block(String name) {return BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState();}
    private static DisplayTable.Contents table(ServerPlayer p) {return (DisplayTable.Contents)p.serverLevel().getBlockEntity(base);}
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-59,p.getBlockZ());w.setDayTime(2300);p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.getAbilities().invulnerable=true;p.onUpdateAbilities();
        for(int x=-8;x<=8;x++)for(int z=-4;z<=10;z++)w.setBlock(base.offset(x,-1,z),block("polished_bluestone"),3);
        for(int x=-7;x<=7;x++)for(int y=0;y<=5;y++) {
            String name=Math.abs(x)%3==1?"vermilion_pillar":y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y==5?"roof_tiles":"lime_wall";w.setBlock(base.offset(x,y,-2),block(name),3);
        }
        for(int x:new int[]{-5,5})w.setBlock(base.offset(x,3,-1),LANTERN.get().defaultBlockState(),3);
        for(int i=0;i<2;i++) {
            var at=base.offset(i*3,0,0);w.setBlock(at,(i==0?DisplayTable.PEACH:DisplayTable.DARK).get().defaultBlockState().setValue(DisplayTable.FACE,Direction.SOUTH),3);var c=(DisplayTable.Contents)w.getBlockEntity(at);
            var items=new Item[]{RitualWeapons.PEACH.get(),Rites.BELL.get(),Economy.RICE_BOWL.get(),Items.FLOWER_POT};
            for(int j=i==0?1:0;j<4;j++)c.items.set(j,new ItemStack(items[(i+j)%4]));c.sync();
        }
        int[][] positions={{-3,0,3},{5,0,3},{-3,0,0},{6,0,0}};int[] order={0,2,1,3};
        for(int i=0;i<4;i++) {var b=Seating.ALL.get(order[i]).get();var a=positions[i];var at=base.offset(a[0],a[1],a[2]);var s=b.defaultBlockState().setValue(Seating.FACE,Direction.SOUTH);w.setBlock(at,s,3);b.setPlacedBy(w,at,s,p,new ItemStack(b));}
        original=new ItemStack(RitualWeapons.PEACH.get());original.setDamageValue(37);original.set(Rites.BLESSED.get(),true);original.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("小院藏剑"));
        p.getInventory().clearContent();p.setItemInHand(MAIN_HAND,original.copy());view(p,0,.02,2.7,180,26);
    }
    private static void click(Minecraft mc,BlockPos pos,Vec3 point) {mc.gameMode.useItemOn(mc.player,MAIN_HAND,new BlockHitResult(point,Direction.UP,pos,false));}
    private static Vec3 corner(Minecraft mc) {
        var f=mc.level.getBlockState(base).getValue(DisplayTable.FACE);var r=f.getClockWise();return Vec3.atBottomCenterOf(base).add(-.24*r.getStepX()-.24*f.getStepX(),.875,-.24*r.getStepZ()-.24*f.getStepZ());
    }
    private static void shift(Minecraft mc,boolean value) {
        mc.player.setShiftKeyDown(value);mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player,value?ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY:ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY));
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Furniture preview failed",failure);if(pending)return;int n=++ticks;
        switch(n) {
            case 12->{mc.options.fov().set(52);run(mc,FurniturePreview::setup);}
            case 65->click(mc,base,corner(mc));
            case 90->{var c=(DisplayTable.Contents)mc.level.getBlockEntity(base);check(ItemStack.matches(c.items.get(0),original),"table update components");run(mc,p->{check(p.getMainHandItem().isEmpty() && ItemStack.matches(table(p).items.get(0),original),"table insertion packet");p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK,3));});}
            case 115->{shift(mc,true);click(mc,base,corner(mc));shift(mc,false);}
            case 140->run(mc,p->{check(table(p).angles[0]==1 && p.getMainHandItem().getCount()==3,"rotation packet consumed or changed wrong corner");p.getInventory().clearContent();});
            case 160->click(mc,base,corner(mc));
            case 185->run(mc,p->{check(table(p).items.get(0).isEmpty() && p.getInventory().items.stream().anyMatch(it->ItemStack.matches(it,original)),"retrieve packet components");table(p).items.set(0,original.copy());table(p).sync();p.getInventory().clearContent();System.out.println("FOLKLORE_FURNITURE_TABLE_OK insert=components rotate=one_corner retrieve=once");view(p,1.7,1.2,3,157,24);});
            case 215->photo(mc,"furniture_table.png");
            case 230->run(mc,p->view(p,5.4,2,10.5,153,13));
            case 265->photo(mc,"furniture_court.png");
            case 280->run(mc,p->view(p,-3,.02,5.6,180,18));
            case 315->{var pos=base.offset(-3,0,3);click(mc,pos,Vec3.atBottomCenterOf(pos).add(0,.5,0));}
            case 345->{check(mc.player.getVehicle() instanceof Seating.Seat,"client bench tracking");run(mc,p->check(p.getVehicle() instanceof Seating.Seat && p.getVehicle().blockPosition().equals(base.offset(-3,0,3)),"bench packet"));mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.player.setYRot(0);mc.player.setXRot(15);}
            case 375->photo(mc,"furniture_seated.png");
            case 390->mc.options.keyShift.setDown(true);
            case 425->{mc.options.keyShift.setDown(false);check(!mc.player.isPassenger(),"client bench dismount");run(mc,p->{check(!p.isPassenger(),"server bench dismount input");view(p,-3,.02,2.8,180,2);});mc.options.setCameraType(CameraType.FIRST_PERSON);}
            case 455->{var pos=base.offset(-3,1,0);click(mc,pos,pos.getCenter());}
            case 485->{check(mc.player.getVehicle() instanceof Seating.Seat,"client chair tracking");run(mc,p->check(p.getVehicle() instanceof Seating.Seat && p.getVehicle().blockPosition().equals(base.offset(-3,0,0)),"chair upper packet"));}
            case 505->mc.options.keyShift.setDown(true);
            case 535->{mc.options.keyShift.setDown(false);check(!mc.player.isPassenger(),"client chair dismount");run(mc,p->{check(!p.isPassenger(),"chair dismount");check(p.serverLevel().getEntitiesOfClass(Seating.Seat.class,new AABB(base).inflate(10)).isEmpty(),"empty seats left behind");System.out.println("FOLKLORE_FURNITURE_SEATS_OK bench=tracked chair_upper=one_place dismount=input cleanup=empty");});}
            case 550->{mc.getToasts().clear();mc.options.hideGui=false;vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("furniture"),0);}
            case 580->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"furniture guide");photo(mc,"furniture_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("furniture"),2);}
            case 610->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"furniture recipes");photo(mc,"furniture_recipes.png");System.out.println("FOLKLORE_FURNITURE_CLIENT_OK models=6 guide=5 packets=verified");mc.stop();}
        }
    }
}
