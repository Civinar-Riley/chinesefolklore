package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.GardenDecor.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import vazkii.patchouli.api.PatchouliAPI;

/** Player packets, real sound-engine callbacks, handbook spreads and final courtyard photographs. */
final class GardenDecorPreview {
    private static int ticks, breezes, chimes, bells, knocks;
    private static BlockPos base;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static final SoundEventListener LISTENER = (sound, event, distance) -> {
        if (sound.getLocation().equals(id("wind_chime"))) {
            if (sound.getSource()==SoundSource.AMBIENT) breezes++; else chimes++;
        } else if (sound.getLocation().equals(id("bronze_bell"))) bells++;
        else if (sound.getLocation().equals(id("wooden_fish"))) knocks++;
    };
    private static void check(boolean ok,String message) { if (!ok) throw new IllegalStateException(message); }
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true; var uuid=mc.player.getUUID(); var server=mc.getSingleplayerServer();
        server.execute(()->{
            try { action.accept(server.getPlayerList().getPlayer(uuid)); }
            catch (Throwable e) { failure=e; } finally { pending=false; }
        });
    }
    private static BlockPos hanging(int x) { return base.offset(x,2,1); }
    private static BlockPos fish() { return base.offset(-1,1,2); }
    private static BlockPos censer() { return base.offset(0,1,2); }
    private static BlockState block(String name) { return BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState(); }
    private static BlockState south(Block b) { return b.defaultBlockState().setValue(FACE,Direction.SOUTH); }
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);
    }
    private static BlockHitResult hit(BlockPos pos,double height,Direction side) {
        return new BlockHitResult(Vec3.atBottomCenterOf(pos).add(0,height,0),side,pos,false);
    }
    private static void click(Minecraft mc,BlockPos pos,double y,Direction side) {
        check(mc.gameMode.useItemOn(mc.player,MAIN_HAND,hit(pos,y,side)).consumesAction(),"unhandled click at "+pos);
    }
    private static void sneak(Minecraft mc,boolean down) {
        mc.player.setShiftKeyDown(down);
        mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player,down?
                ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY:ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY));
    }
    private static void placeOnTable(Minecraft mc,BlockPos pos) {
        sneak(mc,true); click(mc,pos.below(),.875,Direction.UP); sneak(mc,false);
    }
    private static void offhand(Minecraft mc) {
        var target=hit(censer(),.3,Direction.SOUTH);
        check(!mc.gameMode.useItemOn(mc.player,MAIN_HAND,target).consumesAction()
                && mc.gameMode.useItemOn(mc.player,OFF_HAND,target).consumesAction(),"offhand blocked");
    }
    private static void setup(ServerPlayer p) {
        base=CourtyardPreview.garden(p);
        var w=p.serverLevel(); p.getInventory().clearContent();
        // Clear the old courtyard set, including its loose lamps, before dressing the study.
        for (int dx=-5;dx<=-3;dx++) for (int dz=3;dz<=5;dz++) w.removeBlock(base.offset(dx,0,dz),false);
        for (int x=-4;x<=4;x++) {
            for (int y=0;y<=3;y++) {
                var wall=block(y==0?"blue_bricks":"lime_wall");
                if (Math.abs(x)==4 || Math.abs(x)==2) wall=block("vermilion_pillar");
                if (y>0 && y<3 && (Math.abs(x)==1 || Math.abs(x)==3)) {
                    wall=block("dark_oak_meander_lattice").setValue(LatticeBlock.ALONG_X,true);
                    w.setBlock(base.offset(x,y,-2),Blocks.BIRCH_PLANKS.defaultBlockState(),3);
                }
                w.setBlock(base.offset(x,y,-1),wall,3);
                w.removeBlock(base.offset(x,y,0),false);
            }
            w.setBlock(base.offset(x,3,1),block("vermilion_carved_beam"),3);
            w.setBlock(base.offset(x,4,1),block("roof_tiles"),3);
            w.setBlock(base.offset(x,4,0),block("roof_tiles"),3);
            w.setBlock(base.offset(x,4,2),block("eave_tile").setValue(FACE,Direction.SOUTH),3);
            if (Math.abs(x)==4) {
                for (int y=0;y<=3;y++) w.setBlock(base.offset(x,y,1),block(y==0?"square_base":"vermilion_pillar"),3);
                w.setBlock(base.offset(x,4,2),block("upturned_eave").setValue(FACE,Direction.SOUTH),3);
            }
            if (Math.abs(x)==1) w.setBlock(hanging(x),south(BLIND.get()).setValue(BEAM,true),3);
        }
        w.setBlock(base.offset(0,2,0),south(WallDecor.SCROLL.get()),3);
        for (int sign : new int[]{-1,1}) {
            var at=base.offset(3*sign,0,2);
            w.setBlock(at,block("cloud_stone_bricks"),3);
            w.setBlock(at.above(),Pottery.PLANTER.get().defaultBlockState(),3);
            p.setItemInHand(MAIN_HAND,new ItemStack(sign<0?Items.BAMBOO:Items.ROSE_BUSH));
            w.getBlockState(at.above()).useItemOn(p.getMainHandItem(),w,p,MAIN_HAND,hit(at.above(),.375,Direction.UP));
        }
        var b=Rites.DARK_BENCH.get(); var table=south(b); var at=censer().below();
        w.setBlock(at,table,3); b.setPlacedBy(w,at,table,p,new ItemStack(b));
        w.setBlock(hanging(-3),south(BELL.get()).setValue(BEAM,true),3);
        w.getEntitiesOfClass(ItemEntity.class,new AABB(base).inflate(9)).forEach(Entity::discard);
        p.setItemInHand(MAIN_HAND,new ItemStack(BLIND.get())); view(p,0,.25,4.2,180,-8);
    }
    private static void resources(Minecraft mc) {
        int states=0;
        for (var b:List.of(BLIND.get(),BELL.get(),CHIME.get(),FISH.get(),CENSER.get())) {
            for (var state:b.getStateDefinition().getPossibleStates()) {
                int n=quads(mc,state);
                check(n>0,"empty model "+state);
                if (state.hasProperty(BEAM) && state.getValue(BEAM))
                    check(n>quads(mc,state.setValue(BEAM,false)),"missing hook "+state);
                states++;
            }
        }
        for (String key:List.of("bronze_bell","wind_chime","wooden_fish")) {
            var event=mc.getSoundManager().getSoundEvent(id(key));
            String text="subtitles."+ID+"."+key;
            check(event!=null && event.getWeight()>0 && event.getSubtitle()!=null && !text.equals(event.getSubtitle().getString()),"missing sound or subtitle "+key);
            System.out.println("FOLKLORE_SOUND_OK "+key+" "+event.getSubtitle().getString());
        }
        System.out.println("FOLKLORE_FITTINGS_MODELS_OK nonempty="+states);
        mc.getSoundManager().addListener(LISTENER);
        // Use the normal client playback path so the limit is tested after sound-event dispatch.
        for (int i=0;i<32;i++) mc.level.playLocalSound(mc.player.blockPosition().east(i%6),CHIME.get().sound.get(),SoundSource.AMBIENT,.26f,1,false);
        for (int i=0;i<32;i++) mc.level.playLocalSound(mc.player.blockPosition().west(i%6),CHIME.get().sound.get(),SoundSource.BLOCKS,.55f,1,false);
        check(breezes==1 && chimes==1,"dense chimes "+breezes+"/"+chimes);
        System.out.println("FOLKLORE_CHIME_LIMIT_OK ambient=1/32 manual=1/32");
    }
    private static int quads(Minecraft mc,BlockState s) {
        return mc.getBlockRenderer().getBlockModel(s).getQuads(s,null,mc.level.random).size();
    }
    private static void open(int page) { PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("garden_decor"),page); }
    private static void book(Minecraft mc,String name) throws Exception {
        check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"missing guide "+name);
        photo(mc,"garden_book_"+name+".png");
    }
    static void tick(Minecraft mc) throws Exception {
        if (failure!=null) throw new IllegalStateException("Garden preview",failure);
        if (pending) return;
        switch (++ticks) {
            case 12 -> { mc.options.fov().set(52); resources(mc); run(mc,GardenDecorPreview::setup); }
            case 65 -> click(mc,hanging(0).above(),.1875,Direction.DOWN);
            case 83 -> {
                check(mc.level.getBlockState(hanging(0)).getValue(BEAM) && mc.player.getMainHandItem().isEmpty(),"blind placement");
                click(mc,hanging(0),.5,Direction.SOUTH);
            }
            case 99 -> {
                check(mc.level.getBlockState(hanging(0)).getValue(OPEN) && !mc.level.getBlockState(hanging(1)).getValue(OPEN),"rolled blind");
                click(mc,hanging(0),.85,Direction.SOUTH);
            }
            case 116 -> {
                check(!mc.level.getBlockState(hanging(0)).getValue(OPEN),"lowered blind");
                click(mc,hanging(0),.5,Direction.SOUTH);
            }
            case 132 -> run(mc,p->{
                check(p.serverLevel().getBlockState(hanging(0)).getValue(OPEN),"server blind");
                view(p,2,.48,4.2,180,-8); p.setItemInHand(MAIN_HAND,new ItemStack(BELL.get()));
            });
            case 148 -> click(mc,hanging(3).above(),.1875,Direction.DOWN);
            case 164 -> click(mc,hanging(3),.5,Direction.SOUTH);
            case 176 -> {
                check(bells==1 && mc.level.getBlockState(hanging(3)).getValue(RINGING),"bell response");
                run(mc,p->p.setItemInHand(MAIN_HAND,new ItemStack(CHIME.get())));
            }
            case 194 -> click(mc,hanging(2).above(),.1875,Direction.DOWN);
            case 210 -> click(mc,hanging(2),.5,Direction.SOUTH);
            case 222 -> {
                check(chimes==2 && mc.level.getBlockState(hanging(2)).getValue(RINGING),"chime response");
                run(mc,p->{
                    var w=p.serverLevel(); w.setBlock(hanging(-2),south(CHIME.get()).setValue(BEAM,true),3);
                    view(p,-.5,.09,4.4,180,17); p.setItemInHand(MAIN_HAND,new ItemStack(FISH.get()));
                });
            }
            case 243 -> click(mc,fish().below(),.875,Direction.UP);
            case 261 -> {
                check(mc.level.isEmptyBlock(fish()) && mc.player.getMainHandItem().isEmpty()
                        && ((Offerings)mc.level.getBlockEntity(fish().below())).items.get(1).is(FISH.get().asItem()),"display fish");
                click(mc,fish().below(),.875,Direction.UP);
            }
            case 278 -> {
                check(mc.player.getMainHandItem().is(FISH.get().asItem()),"display return"); placeOnTable(mc,fish());
            }
            case 295 -> {
                check(mc.level.getBlockState(fish()).getValue(TABLE) && mc.player.getMainHandItem().isEmpty(),"working fish");
                run(mc,p->p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK,2)));
            }
            case 310 -> click(mc,fish(),.32,Direction.SOUTH);
            case 326 -> {
                check(knocks==1 && mc.player.getMainHandItem().getCount()==2 && !mc.level.getBlockState(fish()).getValue(RINGING),"fish sound and reset");
                run(mc,p->p.setItemInHand(MAIN_HAND,new ItemStack(CENSER.get())));
            }
            case 343 -> placeOnTable(mc,censer());
            case 359 -> {
                check(mc.level.getBlockState(censer()).getValue(TABLE) && mc.player.getMainHandItem().isEmpty(),"working censer");
                run(mc,p->p.setItemInHand(OFF_HAND,new ItemStack(INCENSE.get())));
            }
            case 376 -> offhand(mc);
            case 393 -> {
                check(mc.level.getBlockState(censer()).getValue(TableCenser.STAGE)==TableCenser.READY && mc.player.getOffhandItem().isEmpty(),"insert sync");
                run(mc,p->p.setItemInHand(OFF_HAND,new ItemStack(Items.FLINT_AND_STEEL)));
            }
            case 410 -> offhand(mc);
            case 430 -> {
                check(mc.player.getOffhandItem().getDamageValue()==1 && mc.level.getBlockState(censer()).getValue(TableCenser.STAGE)==TableCenser.LIT,"spark sync");
                mc.getSoundManager().removeListener(LISTENER);
                mc.getToasts().clear(); mc.options.fov().set(46);
                run(mc,p->{
                    var w=p.serverLevel();
                    check(w.getBlockState(censer()).getValue(TableCenser.STAGE)==TableCenser.LIT && w.getBlockState(fish()).getValue(TABLE),"server table");
                    System.out.println("FOLKLORE_FITTINGS_PACKETS_OK blind=open,closed,open bell=1 chime=1 fish=display,working,hit censer=offhand,lit");
                    p.getInventory().clearContent(); p.setGameMode(GameType.SPECTATOR); view(p,0,.72,8.1,180,2);
                });
            }
            case 476 -> photo(mc,"garden_study.png");
            case 485 -> { mc.options.fov().set(36); run(mc,p->view(p,2.93,.97,3.04,169,0)); }
            case 520 -> photo(mc,"garden_bell.png");
            case 527 -> run(mc,p->view(p,0,.98,4.12,180,0));
            case 566 -> photo(mc,"garden_blinds.png");
            case 574 -> { mc.options.fov().set(37); run(mc,p->view(p,.28,.27,4.38,162,15)); }
            case 610 -> photo(mc,"garden_table.png");
            case 618 -> {
                mc.getToasts().clear(); mc.options.hideGui=false; mc.options.guiScale().set(3); mc.resizeDisplay(); open(0);
            }
            case 658 -> { book(mc,"blinds"); open(2); }
            case 695 -> { book(mc,"bell"); open(4); }
            case 735 -> {
                book(mc,"censer"); System.out.println("FOLKLORE_GARDEN_DECOR_CLIENT_OK fittings=5 recipes=5 guide=6"); mc.stop();
            }
        }
    }
}
