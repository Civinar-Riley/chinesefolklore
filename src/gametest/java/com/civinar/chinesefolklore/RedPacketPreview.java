package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.RedPacket.*;
import static com.civinar.chinesefolklore.Fuzhou.COIN;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import top.theillusivec4.curios.api.CuriosApi;

/** A disposable courtyard exercises the actual screens and all three money packets. */
final class RedPacketPreview {
    private static int ticks;private static volatile boolean pending;private static volatile Throwable failure;
    private static void require(boolean ok,String what) {if(!ok)throw new IllegalStateException(what);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();
        server.execute(()->{try{action.accept(server.getPlayerList().getPlayer(uuid));}catch(Throwable t){failure=t;}finally{pending=false;}});
    }
    private static RedPacketClient.EnvelopeScreen screen(Minecraft mc) {
        require(mc.screen instanceof RedPacketClient.EnvelopeScreen,"red envelope screen missing");return (RedPacketClient.EnvelopeScreen)mc.screen;
    }
    private static void fillPouch(ServerPlayer p,int count) {
        var slots=CoinPouch.read(p,CoinPouch.equipped(p));
        for(int i=0;i<9;i++) {int n=Math.min(64,count);slots.setItem(i,new ItemStack(COIN.get(),n));count-=n;}
    }
    private static int giftSlot(ServerPlayer p) {
        for(int i=0;i<36;i++)if(read(p.getInventory().getItem(i))!=null)return i;
        throw new IllegalStateException("sealed gift missing from inventory");
    }
    private static ItemStack friendGift(ServerPlayer recipient) {
        var p=FakePlayerFactory.get(recipient.serverLevel(),new GameProfile(UUID.randomUUID(),"RileyFriend"));
        p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(EMPTY.get()));p.getInventory().setItem(1,new ItemStack(COIN.get(),29));
        var menu=new Menu(5,p.getInventory(),0,p.getInventory().getItem(0),UUID.randomUUID(),"");p.containerMenu=menu;
        require(menu.preview(p,29,"岁岁平安，阖家安康").isEmpty() && menu.seal(p).isEmpty(),"friend gift");
        var item=p.getInventory().getItem(0).copy();p.getInventory().clearContent();p.containerMenu=p.inventoryMenu;return item;
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Red envelope preview failed",failure);if(pending)return;int n=++ticks;
        switch(n) {
            case 12->run(mc,p->{
                SpringPreview.court(p);p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
                CuriosApi.getCuriosInventory(p).orElseThrow().setEquippedCurio("belt",0,new ItemStack(Economy.POUCH.get()));
                fillPouch(p,20);p.getInventory().setItem(0,new ItemStack(EMPTY.get(),4));p.getInventory().setItem(1,new ItemStack(COIN.get(),10));open(p,0);
            });
            case 45->{var s=screen(mc);require(s.getMenu().mode==0,"compose mode");s.coins.setValue("29");s.greeting.setValue("岁岁平安，阖家安康");}
            case 65->photo(mc,"packet_compose.png");
            case 70->screen(mc).primary.onPress();
            case 100->{var m=screen(mc).getMenu();require(m.mode==1 && m.amount==29 && m.balance==30 && m.stored==20,"server preview acknowledgment");}
            case 120->photo(mc,"packet_review.png");
            case 125->screen(mc).back.onPress();
            case 150->{require(screen(mc).getMenu().mode==0,"back to editing");screen(mc).onClose();}
            case 175->run(mc,p->{require(CoinPouch.balance(p)==30 && p.getInventory().countItem(EMPTY.get())==4,"preview or cancel spent items");open(p,0);});
            case 200->{var s=screen(mc);s.coins.setValue("29");s.greeting.setValue("岁岁平安，阖家安康");s.primary.onPress();}
            case 230->{require(screen(mc).getMenu().mode==1,"second preview");screen(mc).primary.onPress();}
            case 260->run(mc,p->{
                require(CoinPouch.balance(p)==1 && stored(p)==0 && p.getInventory().countItem(EMPTY.get())==3,"seal did not debit pouch first");
                int slot=giftSlot(p);var info=read(p.getInventory().getItem(slot));require(info!=null && info.amount()==29 && info.senderId().equals(p.getUUID()),"sealed gift sync");open(p,slot);
            });
            case 285->{var s=screen(mc);require(s.getMenu().error.equals("own") && !s.primary.active,"self claim not blocked");s.onClose();}
            case 310->run(mc,p->{
                require(CoinPouch.balance(p)==1 && read(p.getInventory().getItem(giftSlot(p)))!=null,"viewing own gift changed money");var gift=friendGift(p);
                p.getInventory().clearContent();for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
                p.getInventory().setItem(10,new ItemStack(COIN.get(),41));p.getInventory().setItem(40,gift);fillPouch(p,571);open(p,40);
            });
            case 340->{var s=screen(mc);require(s.getMenu().mode==2 && s.primary.active && s.getMenu().info.senderName().equals("RileyFriend"),"friend receive preview");}
            case 360->photo(mc,"packet_receive.png");
            case 365->screen(mc).primary.onPress();
            case 395->{require(screen(mc).getMenu().error.equals("full"),"full inventory feedback");run(mc,p->{
                require(stored(p)==571 && p.getInventory().getItem(10).getCount()==41 && read(p.getOffhandItem())!=null,"failed claim partially paid");
                p.getInventory().getItem(10).shrink(1);p.getInventory().setChanged();
            });}
            case 420->screen(mc).primary.onPress();
            case 450->run(mc,p->require(stored(p)==576 && p.getInventory().getItem(10).getCount()==64 && p.getOffhandItem().isEmpty(),"full 5 + 24 receipt"));
            case 470->vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("red_packets"),0);
            case 500->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"envelope handbook");photo(mc,"packet_book.png");}
            case 505->vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("red_packets"),2);
            case 535->{
                require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"receiving handbook");
                System.out.println("FOLKLORE_PACKETS_OK preview_packet=ok cancel=free seal_packet=ok self_claim=blocked receive_packet=ok full=atomic pouch=5 inventory=24 book=4");mc.stop();
            }
        }
    }
}
