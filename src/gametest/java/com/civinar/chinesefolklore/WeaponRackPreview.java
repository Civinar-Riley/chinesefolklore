package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.WeaponRack.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.InteractionHand.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Real use-on-block packets and block-entity updates in a disposable showroom world. */
final class WeaponRackPreview {
    private static int ticks;private static BlockPos base;private static ItemStack original;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String message) {if(!ok)throw new IllegalStateException(message);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> work) {
        pending=true;var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try {work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable e){failure=e;}finally {pending=false;}});
    }
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);}
    private static ItemStack blade(ServerPlayer p,Item item,int damage,String name) {
        var stack=new ItemStack(item);stack.setDamageValue(damage);stack.set(DataComponents.CUSTOM_NAME,Component.literal(name));
        if(name.equals("传家桃木剑"))stack.enchant(p.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.UNBREAKING),2);
        if(item==RitualWeapons.PEACH.get() || item==RitualWeapons.COINS.get())stack.set(Rites.BLESSED.get(),true);return stack;
    }
    private static Contents rack(ServerPlayer p,int x,int y,int z) {return (Contents)p.serverLevel().getBlockEntity(base.offset(x,y,z));}
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-59,p.getBlockZ());w.setDayTime(2300);p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.getAbilities().invulnerable=true;p.onUpdateAbilities();
        for(int x=-8;x<=8;x++)for(int z=-4;z<=11;z++)w.setBlock(base.offset(x,-1,z),BuiltInRegistries.BLOCK.get(id("polished_bluestone")).defaultBlockState(),3);
        for(int x=-7;x<=7;x++)for(int y=0;y<=5;y++) {
            String name=Math.abs(x)%3==1?"vermilion_pillar":y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y==5?"roof_tiles":"lime_wall";
            w.setBlock(base.offset(x,y,-2),BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState(),3);
        }
        for(int x:new int[]{-5,5})w.setBlock(base.offset(x,3,-1),LANTERN.get().defaultBlockState(),3);
        int[][] positions={{-1,0,0},{-4,0,0},{-1,2,-1},{1,0,0},{4,0,0},{1,2,-1}};
        for(int i=0;i<6;i++) {
            var b=ALL.get(i).get();var a=positions[i];var pos=base.offset(a[0],a[1],a[2]);var state=b.defaultBlockState().setValue(FACE,Direction.SOUTH);
            w.setBlock(pos,state,3);b.setPlacedBy(w,pos,state,p,new ItemStack(b));var contents=(Contents)w.getBlockEntity(pos);
            var items=new Item[]{RitualWeapons.PEACH.get(),RitualWeapons.COINS.get(),Garments.SABER.get(),Items.DIAMOND_SWORD};
            for(int j=0;j<contents.items.size();j++)if(!(i==0 && j==0) && i!=2 && !(i==1 && j==3))
                contents.items.set(j,blade(p,items[(i+j)%4],17+j*9,"藏锋 · "+(j+1)));
            contents.sync();
        }
        original=blade(p,RitualWeapons.PEACH.get(),37,"传家桃木剑");p.getInventory().clearContent();p.getInventory().setItem(0,original.copy());p.getInventory().selected=0;view(p,-1,.02,2.6,180,24);
    }
    private static void click(Minecraft mc,int x,int y,int z,int slot,net.minecraft.world.InteractionHand hand) {
        var pos=base.offset(x,y,z);var state=mc.level.getBlockState(pos);var b=(WeaponRack)state.getBlock();
        var right=state.getValue(FACE).getClockWise();double along=b.kind==Kind.UPRIGHT?(slot+.5)/4-.5:0;
        double up=b.kind==Kind.UPRIGHT?.5:b.kind==Kind.WALL?.5:.35+slot*.34;
        var target=new Vec3(pos.getX()+.5+right.getStepX()*along,pos.getY()+up,pos.getZ()+.85);
        mc.gameMode.useItemOn(mc.player,hand,new BlockHitResult(target,Direction.SOUTH,pos,false));
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Weapon rack preview failed",failure);if(pending)return;int n=++ticks;
        switch(n) {
            case 12->{mc.options.fov().set(52);run(mc,WeaponRackPreview::setup);}
            case 65->click(mc,-1,0,0,0,MAIN_HAND);
            case 90->{run(mc,p->check(p.getMainHandItem().isEmpty() && ItemStack.matches(rack(p,-1,0,0).items.get(0),original),"insert packet or item components"));var c=(Contents)mc.level.getBlockEntity(base.offset(-1,0,0));check(ItemStack.matches(c.items.get(0),original),"client update lost components");}
            case 110->{mc.options.hideGui=true;photo(mc,"weapon_racks_horizontal.png");}
            case 130->click(mc,-1,0,0,0,MAIN_HAND);
            case 155->run(mc,p->{check(rack(p,-1,0,0).items.get(0).isEmpty() && p.getInventory().items.stream().anyMatch(s->ItemStack.matches(s,original)),"retrieve packet lost weapon");p.getInventory().clearContent();rack(p,-1,0,0).items.set(0,original.copy());rack(p,-1,0,0).sync();p.setItemInHand(OFF_HAND,original.copy());view(p,-1,.9,2.3,180,2);});
            case 185->click(mc,-1,2,-1,0,OFF_HAND);
            case 210->run(mc,p->{check(p.getOffhandItem().isEmpty() && ItemStack.matches(rack(p,-1,2,-1).items.get(0),original),"offhand wall packet");view(p,-1,.9,1.35,180,3);});
            case 235->photo(mc,"weapon_racks_wall.png");
            case 250->run(mc,p->{p.setItemInHand(MAIN_HAND,new ItemStack(Items.BOW));view(p,-4,.02,2.5,180,-3);});
            case 280->click(mc,-4,1,0,3,MAIN_HAND);
            case 305->run(mc,p->{check(p.getMainHandItem().isEmpty() && rack(p,-4,0,0).items.get(3).is(Items.BOW) && p.serverLevel().getBlockEntity(base.offset(-4,1,0))==null,"upper half packet or duplicate inventory");System.out.println("FOLKLORE_WEAPON_RACK_PACKETS_OK insert=components retrieve=once offhand=wall upper=one_inventory");view(p,5.8,1.6,9,147,11);});
            case 345->photo(mc,"weapon_racks_court.png");
            case 365->{mc.getToasts().clear();mc.options.hideGui=false;vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("weapon_racks"),0);}
            case 395->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"rack guide");photo(mc,"weapon_racks_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("weapon_racks"),2);}
            case 425->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"rack recipes");photo(mc,"weapon_racks_recipes.png");System.out.println("FOLKLORE_WEAPON_RACK_CLIENT_OK models=6 guide=5 packets=verified");mc.stop();}
        }
    }
}
