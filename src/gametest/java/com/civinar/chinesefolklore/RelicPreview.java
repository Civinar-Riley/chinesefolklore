package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.RitualWeapons.*;
import static net.minecraft.world.InteractionHand.*;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.decoration.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import top.theillusivec4.curios.api.CuriosApi;

/** Disposable display and functional altar. All countdowns use the integrated server. */
final class RelicPreview {
    private static BlockPos center;
    private static int frame,waiting;
    private static ItemStack blade;
    private static volatile boolean complete;
    private static void look(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(center.getX()+.5+x,center.getY()+y,center.getZ()+.5+z,yaw,pitch);
    }
    private static void check(boolean condition,String note) { if (!condition) throw new IllegalStateException(note); }
    private static ItemStack tool(Item item,int grade) {
        var s=new ItemStack(item);
        if (grade>=1) s.set(Rites.BLESSED.get(),true);
        if (grade==2) strengthen(s);
        return s;
    }
    private static void frame(ServerLevel w,int x,int y,ItemStack s) {
        var display=new ItemFrame(w,center.offset(x,y,-1),Direction.SOUTH);
        display.setItem(s,false); check(w.addFreshEntity(display),"frame");
    }
    private static void scene(ServerPlayer p) {
        var w=p.serverLevel();center=new BlockPos(p.getBlockX(),-59,p.getBlockZ());w.setDayTime(2600);
        p.setGameMode(GameType.CREATIVE);
        for (int x=-12;x<=12;x++) {
            for (int z=-4;z<=14;z++) w.setBlock(center.offset(x,-1,z),BuiltInRegistries.BLOCK.get(id("bluestone")).defaultBlockState(),3);
            for (int y=0;y<=6;y++) {
                String kind=(Math.abs(x)%8==4)?"vermilion_pillar":y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y>=5?"roof_tiles":"lime_wall";
                w.setBlock(center.offset(x,y,-2),BuiltInRegistries.BLOCK.get(id(kind)).defaultBlockState(),3);
            }
        }
        for (int x:new int[]{-4,4}) {
            w.setBlock(center.offset(x,4,-1),Blocks.DARK_OAK_PLANKS.defaultBlockState(),3);
            w.setBlock(center.offset(x,3,-1),LANTERN.get().defaultBlockState(),3);
        }
        for (int i=0;i<2;i++) {
            frame(w,-2,1+i,tool(PEACH.get(),i));frame(w,-1,1+i,tool(COINS.get(),i));frame(w,0,1+i,tool(MIRROR.get(),i));
            frame(w,1,1+i,tool(Rites.BELL.get(),i));
            var wall=center.offset(2,i+1,-2);p.setShiftKeyDown(true);p.setItemInHand(MAIN_HAND,tool(MIRROR.get(),i));
            var ctx=new UseOnContext(p,MAIN_HAND,new BlockHitResult(wall.getCenter().add(0,0,.5),Direction.SOUTH,wall,false));
            check(MIRROR.get().useOn(ctx).consumesAction(),"mounting");
            check(w.getBlockState(wall.south()).getValue(WallMirror.LIT)==(i==1),"lit");
        }
        var inv=CuriosApi.getCuriosInventory(p).orElseThrow();
        inv.setEquippedCurio("belt",0,new ItemStack(Economy.POUCH.get()));
        inv.setEquippedCurio(Ornament.SLOT,0,new ItemStack(Ornament.PEACE.get()));
        for (int i=0;i<4;i++) frame(w,6+i,1,new ItemStack(Ornament.ALL.get(i).get()));
        p.setShiftKeyDown(false);
        for (int i=0;i<3;i++) p.getInventory().setItem(i,tool(PEACH.get(),i));
        for (int i=0;i<2;i++) {
            p.getInventory().setItem(3+i,tool(COINS.get(),i)); p.getInventory().setItem(5+i,tool(MIRROR.get(),i));
            p.getInventory().setItem(7+i,tool(Rites.BELL.get(),i));
        }
        p.setItemInHand(OFF_HAND,tool(MIRROR.get(),1));look(p,0,0,2.02,180,-6);
        System.out.println("FOLKLORE_RELICS_WALL_OK");
    }
    private static Offerings tray(ServerLevel w,int x) { return (Offerings)w.getBlockEntity(center.east(x)); }
    private static void menu(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider((id,inv,owner)->new RitualMenu(id,inv,center),Rites.PEACH_ALTAR.get().getName()));
    }
    private static void altar(ServerPlayer p) {
        var w=p.serverLevel();var state=Rites.PEACH_ALTAR.get().defaultBlockState().setValue(OfferingTable.FACE,Direction.SOUTH);
        w.setBlock(center,state,3);Rites.PEACH_ALTAR.get().setPlacedBy(w,center,state,p,ItemStack.EMPTY);
        w.setBlock(center.east(3),SQUARE.get().defaultBlockState(),3);
        var ding=(IncenseEntity)w.getBlockEntity(center.east(3));ding.addAsh();for (int i=0;i<4;i++) ding.insert();ding.ignite(w);
        blade=new ItemStack(PEACH.get());blade.setDamageValue(150);
        tray(w,0).items.set(1,blade);tray(w,-1).items.set(1,new ItemStack(CINNABAR.get()));
        for (int x=-1;x<=1;x++) tray(w,x).sync();
        look(p,0,0,3.3,180,9); menu(p);
    }
    private static void begin(Minecraft mc,RitualMenu.Tool choice) {
        var m=(RitualMenu)mc.player.containerMenu; var screen=(RitualScreen)mc.screen;
        check(m.tool()==choice && m.ready(),"tool "+choice);
        screen.mouseClicked(screen.getGuiLeft()+175,screen.getGuiTop()+175,0);
        screen.mouseReleased(screen.getGuiLeft()+175,screen.getGuiTop()+175,0);
    }
    private static void pauseFrame() {
        if (++waiting>1200) throw new IllegalStateException("Timed out waiting for altar");frame--;
    }
    static void tick(Minecraft mc,int ignored) throws Exception {
        var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();int n=++frame;
        if (n==12) server.execute(()->scene(server.getPlayerList().getPlayer(uuid)));
        if (n==75) mc.player.getInventory().selected=4;
        if (n==92) photo(mc,"relic_wall.png");
        if (n==96) { mc.getToasts().clear();mc.options.hideGui=false;server.execute(()->look(server.getPlayerList().getPlayer(uuid),0,0,4.7,180,-3)); }
        if (n==128) {
            check(mc.player.getMainHandItem().is(COINS.get()) && readyMirror(mc.player.getOffhandItem()),"dual wield");
            photo(mc,"relic_hands.png");
        }
        if (n==130) {mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);server.execute(()->look(server.getPlayerList().getPlayer(uuid),0,0,2.3,0,-3));}
        if (n==162) photo(mc,"relic_third.png");
        if (n==165) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=true;
            server.execute(()->altar(server.getPlayerList().getPlayer(uuid)));
        }
        if (n==189 || n==346) {
            if (!(mc.screen instanceof RitualScreen)) { pauseFrame();return; }
            photo(mc,n==189?"relic_bless.png":"relic_temper.png");
            begin(mc,n==189?RitualMenu.Tool.PEACH:RitualMenu.Tool.TEMPER);
        }
        if (n==240 || n==427) {
            var m=(RitualMenu)mc.player.containerMenu;check(m.data.get(7)>0 && m.ready(),"countdown");
            if (n==427) photo(mc,"relic_progress.png");
        }
        if (n==310 || n==570) {
            if (((RitualMenu)mc.player.containerMenu).data.get(7)>0) { pauseFrame();return; }
            mc.player.closeContainer();
        }
        if (n==318) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);var w=p.serverLevel();
            check(blessed(blade) && blade.getDamageValue()==150 && ((IncenseEntity)w.getBlockEntity(center.east(3))).available(w)==3,"blessing");
            for (int i:new int[]{0,2}) {
                tray(w,-1).items.set(i,new ItemStack(CINNABAR.get())); tray(w,1).items.set(i,new ItemStack(CorpseKing.PLATE.get()));
            }
            tray(w,1).items.set(1,new ItemStack(GOLD_THREAD.get()));tray(w,-1).sync();tray(w,1).sync();menu(p);
            System.out.println("FOLKLORE_RELICS_BLESS_OK");
        });
        if (n==578) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);var w=p.serverLevel();
            check(tempered(blade) && blade.getDamageValue()==300 && tray(w,-1).items.stream().allMatch(ItemStack::isEmpty)
                    && tray(w,1).items.stream().allMatch(ItemStack::isEmpty) && ((IncenseEntity)w.getBlockEntity(center.east(3))).available(w)==3,"temper");
            p.setItemInHand(MAIN_HAND,blade.copy());p.setItemInHand(OFF_HAND,ItemStack.EMPTY);look(p,0,0,2.6,180,6);
            complete=true;System.out.println("FOLKLORE_RELICS_TEMPER_OK remains=200/500");
        });
        if (n==597) mc.options.hideGui=false;
        if (n==625) {check(complete,"missing settlement");photo(mc,"relic_peach.png");}
        if (n==630) {
            mc.options.hideGui=true;mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.fov().set(33);
            server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid);
                check(p.getMaxHealth()==22 && !CoinPouch.equipped(p).isEmpty(),"jade and belt");
                look(p,7.5,0,1.05,0,-9);
                p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
                System.out.println("FOLKLORE_CURIO_JADE_OK max="+p.getMaxHealth());
            });
        }
        if (n==676) {
            check(mc.player.getMaxHealth()==22 && Ornament.worn(mc.player).is(Ornament.PEACE.get()),"client jade");
            photo(mc,"relic_jade.png");
            server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid);var inv=CuriosApi.getCuriosInventory(p).orElseThrow();
                inv.setEquippedCurio(Ornament.SLOT,0,new ItemStack(Ornament.MIRROR.get()));
            });
        }
        if (n==706) {
            check(mc.player.getMaxHealth()==20 && Ornament.worn(mc.player).is(Ornament.MIRROR.get()),"client mirror");
            photo(mc,"relic_heart.png");
            server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid);p.setGameMode(GameType.SURVIVAL);
                p.getFoodData().setFoodLevel(14);
                p.hurt(p.damageSources().magic(),30);
                check(p.getHealth()==1 && Ornament.seconds(p)>1198,"rescue");
                CuriosApi.getCuriosInventory(p).orElseThrow().setEquippedCurio(Ornament.SLOT,0,new ItemStack(Ornament.MIRROR.get()));
            });
        }
        if (n==731) {
            check(mc.player.getHealth()==1 && Ornament.seconds(mc.player)>1190,"cooldown sync hp="+mc.player.getHealth()+" remaining="+Ornament.seconds(mc.player));
            var tooltip=Ornament.worn(mc.player).getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL);
            check(tooltip.stream().anyMatch(line->line.getString().contains("护心冷却")),"cooldown absent");
            System.out.println("FOLKLORE_CURIO_RESCUE_OK client_seconds="+Ornament.seconds(mc.player));
            mc.stop();
        }
    }
}
