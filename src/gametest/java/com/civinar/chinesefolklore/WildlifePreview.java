package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.Garments.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import top.theillusivec4.curios.api.CuriosApi;

/** Built exclusively for the opt-in disposable client world. */
final class WildlifePreview {
    private static BlockPos base;
    private static final List<ArmorStand> stands = new ArrayList<>();
    private static int tick, wait;
    private static net.minecraft.world.phys.Vec3 poseStart;
    private static volatile boolean pending;
    private static Deer stag;
    private static BlackDog dog;
    private static void require(boolean condition, String note) {
        if (!condition) throw new IllegalStateException(note);
    }
    private static void run(Minecraft mc, Consumer<ServerPlayer> action) {
        var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();pending=true;
        server.execute(()->{ action.accept(server.getPlayerList().getPlayer(uuid));pending=false; });
    }
    private static void look(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);
    }
    private static void block(ServerLevel w,int x,int y,int z,Block b) {
        var state=b.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.PERSISTENT)) state=state.setValue(BlockStateProperties.PERSISTENT,true);
        w.setBlock(base.offset(x,y,z),state,2);
    }
    private static Block block(String key) { return BuiltInRegistries.BLOCK.get(id(key)); }
    private static ItemStack item(String key) { return BuiltInRegistries.ITEM.get(id(key)).getDefaultInstance(); }
    private static void tree(ServerLevel w,int x,int z,int height,Block wood,Block leaves) {
        for (int y=0;y<height;y++) block(w,x,y,z,wood);
        for (int a=-3;a<=3;a++) for (int b=-3;b<=3;b++) for (int y=-2;y<=1;y++) {
            if (a*a+b*b+3*y*y>12 || (a==0 && b==0 && y<0)) continue;
            block(w,x+a,height+y,z+b,leaves);
        }
    }
    private static <T extends Mob> T place(ServerLevel w,EntityType<T> kind,double x,double z,float yaw) {
        var mob=kind.create(w);
        mob.setNoAi(true);mob.setPersistenceRequired();mob.moveTo(base.getX()+.5+x,base.getY(),base.getZ()+.5+z,yaw,0);
        mob.setYHeadRot(yaw);mob.setYBodyRot(yaw);
        require(w.addFreshEntity(mob),"spawn");return mob;
    }
    private static void dress(LivingEntity who,Garments suit) {
        for (var piece:PARTS) who.setItemSlot(piece.getSlot(),suit==null ? ItemStack.EMPTY : suit.pieces.get(piece).get().getDefaultInstance());
        who.setItemInHand(MAIN_HAND,suit==GUARD ? SABER.get().getDefaultInstance() : ItemStack.EMPTY);
    }
    private static void display(ServerLevel w,double x,float yaw,Garments suit) {
        var stand=new ArmorStand(w,base.getX()+.5+x,base.getY(),base.getZ()+.5);
        stand.setYRot(yaw);stand.setYHeadRot(yaw);stand.setYBodyRot(yaw);
        stand.setShowArms(true);stand.setNoBasePlate(true);stand.setRightArmPose(new Rotations(suit==GUARD?-29:0,0,5));
        stand.setLeftArmPose(new Rotations(0,0,-5));stand.setRightLegPose(new Rotations(0,0,0));stand.setLeftLegPose(new Rotations(0,0,0));
        dress(stand,suit);require(w.addFreshEntity(stand),"display");stands.add(stand);
    }
    private static void court(ServerPlayer p) {
        var w=p.serverLevel();w.setDayTime(3300);p.setGameMode(GameType.CREATIVE);
        base=new BlockPos(p.getBlockX(),-55,p.getBlockZ());
        for (int x=-26;x<=43;x++) for (int z=-11;z<=12;z++) {
            boolean lawn=x< -6 || x>15 && x<33;
            Block ground=lawn ? Blocks.GRASS_BLOCK : z==0 || z==-1 ? Blocks.DARK_OAK_PLANKS : block("bluestone");
            block(w,x,-1,z,ground);
        }
        for (int x=-6;x<=16;x++) {
            boolean column=Math.floorMod(x-5,10)==0;
            for (int y=0;y<=5;y++) {
                String kind=column ? "vermilion_pillar" : y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y==5?"roof_tiles":"lime_wall";
                if (!column && (Math.abs(x%10)==3 || x==7) && (y==1 || y==2)) kind="dark_oak_meander_lattice";
                block(w,x,y,-3,block(kind));
            }
            if (column || x==7 || x==13 || x==4 || x==-4) {
                block(w,x,4,-2,Blocks.DARK_OAK_PLANKS);block(w,x,3,-2,LANTERN.get());
            }
            block(w,x,5,-2,block("roof_tiles"));
        }
        for (int x:new int[]{-5,5,15}) {
            block(w,x,0,-1,Blocks.POLISHED_ANDESITE);block(w,x,1,-1,Blocks.POTTED_BAMBOO);
        }
        int n=0;
        for (var suit:Garments.values()) display(w,-3.28+n++*1.64,0,suit);
        for (int x=-24;x<=15;x+=4) tree(w,x,-8,5,Blocks.OAK_LOG,Blocks.OAK_LEAVES);
        for (int x=-24;x<=15;x++) for(int y=0;y<3+(x&1);y++) block(w,x,y,-7,Blocks.AZALEA_LEAVES);
        for (int x:new int[]{-3,3,7,13}) tree(w,x,-6,4,block("peach_log"),block("peach_leaves"));
        for (int x:new int[]{-20,-14,-10}) tree(w,x,-3,5,block("peach_log"),block("peach_leaves"));
        for (int x=-23;x<=-8;x++) for(int z=-5;z<4;z++) {
            if (z>-2 && x>=-17 && x<=-12) continue;
            int r=Math.floorMod(7*x+11*z,17);
            if (r<=6 && w.isEmptyBlock(base.offset(x,0,z))) block(w,x,0,z,switch(r) {
                case 0 -> Blocks.AZURE_BLUET;case 1 -> Blocks.POPPY;case 2 -> Blocks.OXEYE_DAISY;default -> Blocks.SHORT_GRASS;
            });
        }
        for (int i=0;i<3;i++) {
            var deer=place(w,Wildlife.DEER.get(),i==0?-15.9:i==1?-13.25:-14.5,i==0?0:i==1?-.28:.59,i==0?-51:39);
            var data=deer.saveWithoutId(new CompoundTag());data.putBoolean("Stag",i==0);deer.load(data);
            if (i==0) stag=deer;
            if (i==2) deer.setBaby(true);
        }
        dog=place(w,Fuzhou.DOG.get(),10.75,.04,26);dog.tame(p);
        p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.setShiftKeyDown(true);dog.mobInteract(p,MAIN_HAND);p.setShiftKeyDown(false);
        require(dog.guarding(),"dog guard");
        bank(w);pantry(w);look(p,0,0,6.58,180,5.5f);
    }
    private static void bank(ServerLevel w) {
        for(int x=17;x<33;x++) {
            for(int y=0;y<3+(x&1);y++) block(w,x,y,-6,Blocks.MANGROVE_LEAVES);
            for(int z=-5;z<10;z++) {
                if (z>=2 || x>28 && z>=0 || x<22 && z>=1) {
                    for (int y=-1;y>=-5;y--) block(w,x,y,z,y==-5?Blocks.SAND:Blocks.WATER);
                } else if(z<=-2 && (x+z)%3==0) block(w,x,0,z,Blocks.FERN);
                else if(z==1) block(w,x,-1,z,Blocks.SAND);
            }
        }
        for(int x=17;x<33;x++) for(int z=-5;z<=1;z++) {
            if (w.getBlockState(base.offset(x,-1,z)).is(Blocks.WATER)) continue;
            for(int y=-2;y>=-5;y--) block(w,x,y,z,y<-2 ? Blocks.SAND:Blocks.DIRT);
        }
        block(w,25,0,4,Blocks.LILY_PAD);
        for (int x:new int[]{18,22,27,31}) tree(w,x,-4,4,Blocks.MANGROVE_LOG,Blocks.MANGROVE_LEAVES);
        for (int x:new int[]{21,28}) for (int y=0;y<3;y++) block(w,x,y,0,Blocks.SUGAR_CANE);
        for (int x:new int[]{21,22,26,29}) block(w,x,0,3+x%2,Blocks.LILY_PAD);
        var croc=place(w,Wildlife.CROC.get(),24.5,.75,-63);croc.setNoGravity(true);
        var swimmer=place(w,Wildlife.CROC.get(),25,3.7,54);swimmer.setNoGravity(true);
        swimmer.setPos(swimmer.getX(),base.getY()-1.94,swimmer.getZ());
        for (int x=21;x<=28;x++) if (x!=25) block(w,x,-4,3+(x%2),Blocks.SEAGRASS);
    }
    private static void pantry(ServerLevel w) {
        for (int x=33;x<=43;x++) for (int y=0;y<=4;y++) {
            block(w,x,y,-3,y==0?block("blue_bricks"):x==34 || x==42 ? block("vermilion_pillar"):
                    y==3 ? Blocks.DARK_OAK_PLANKS:y==4 ? block("dark_oak_carved_beam"):Blocks.STRIPPED_SPRUCE_LOG);
        }
        for(int x:new int[]{35,41}) {
            block(w,x,3,-2,Blocks.DARK_OAK_PLANKS);block(w,x,2,-2,LANTERN.get());
        }
        String[] food={"sticky_rice_bowl","dumpling","mantou","baozi","tangyuan","nian_gao","tanghulu","cooked_venison","cooked_crocodile","tonic_soup"};
        for(int i=0;i<food.length;i++) {
            var frame=new ItemFrame(w,base.offset(36+i%5,2-i/5,-2),Direction.SOUTH);
            frame.setItem(item(food[i]),false);require(w.addFreshEntity(frame),food[i]);
        }
        w.setBlock(base.offset(35,1,-2),Wildlife.HEAD.get().defaultBlockState().setValue(CrocodileHead.FACE,Direction.SOUTH),3);
        w.setBlock(base.offset(41,1,-2),Wildlife.HEAD.get().defaultBlockState().setValue(CrocodileHead.FACE,Direction.SOUTH),3);
    }

    private static void curio(ServerPlayer p,boolean on) {
        var inv=CuriosApi.getCuriosInventory(p).orElseThrow();
        inv.setEquippedCurio("belt",0,on?new ItemStack(Economy.POUCH.get()):ItemStack.EMPTY);
        inv.setEquippedCurio(Ornament.SLOT,0,on?new ItemStack(Ornament.PEACE.get()):ItemStack.EMPTY);
    }
    private static void wardrobe(ServerPlayer p,Garments suit) {
        dress(p,suit);curio(p,suit==INDIGO || suit==GUARD);
        look(p,9.64,0,.45,0,-5);
    }
    private static void touch(Minecraft mc,int x,int y) {
        if (mc.screen instanceof TaoistScreen s && s.mouseClicked(s.getGuiLeft()+x,s.getGuiTop()+y,0)) {
            s.mouseReleased(s.getGuiLeft()+x,s.getGuiTop()+y,0);wait=0;return;
        }
        require(++wait<100,"inactive button "+tick);tick--;
    }
    static void tick(Minecraft mc) throws Exception {
        if (pending) { require(++wait<1500,"server timeout");return; }
        var player=mc.player;
        int n=++tick;
        if (n>263 && n<454 && mc.options.getCameraType()!=CameraType.FIRST_PERSON) {
            float pose=mc.options.getCameraType()==CameraType.THIRD_PERSON_BACK ? 180 : n>348 && n<376 ? 20 : -9;
            player.yBodyRotO=player.yBodyRot=pose;
        }
        if (n>=730 && n<978 && n%8==2) {
            int page=(n-730)/8;
            String entry=page<20 ? "garments" : page<26 ? "wildlife" : "kitchen";
            int index=page<20 ? page : page<26 ? page-20 : page-26;
            vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id(entry),index);
        }
        if (n>=734 && n<982 && n%8==6)
            require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"handbook page "+n);
        switch (n) {
            case 12 -> { mc.options.fov().set(46);run(mc,WildlifePreview::court); }
            case 100 -> {
                require(mc.level.getEntitiesOfClass(ArmorStand.class,player.getBoundingBox().inflate(15)).size()==5,"stand sync");
                photo(mc,"wild_sets.png");
            }
            case 102 -> run(mc,p->{
                for (int i=0;i<4;i++) {
                    var stand=stands.get(i);stand.setYRot(180);stand.setYHeadRot(180);stand.setYBodyRot(180);
                }
                look(p,-.82,0,5.7,180,6);
            });
            case 132 -> photo(mc,"wild_back.png");
            case 134 -> { mc.options.fov().set(48);run(mc,p->look(p,-14.62,0,3.96,180,7.5f)); }
            case 176 -> {
                var deer=mc.level.getEntitiesOfClass(Deer.class,player.getBoundingBox().inflate(8));
                require(deer.size()==3 && deer.stream().filter(Deer::hasVelvet).count()==1,"deer sync");
                photo(mc,"wild_deer.png");
                run(mc,p->require(stag.onSheared(p,Items.SHEARS.getDefaultInstance(),p.level(),stag.blockPosition()).size()==1,"shears"));
            }
            case 186 -> {
                require(mc.level.getEntitiesOfClass(Deer.class,player.getBoundingBox().inflate(8)).stream().noneMatch(Deer::hasVelvet),"clip sync");
                run(mc,p->look(p,25,.15,4.1,173,20));
            }
            case 220 -> photo(mc,"wild_croc.png");
            case 222 -> run(mc,p->look(p,38,0,3.64,180,-4));
            case 258 -> photo(mc,"wild_food.png");
            case 260 -> {
                mc.options.fov().set(52);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                run(mc,p->wardrobe(p,INDIGO));
            }
            case 292 -> {
                require(INDIGO.full(player) && !Ornament.worn(player).isEmpty() && !CoinPouch.equipped(player).isEmpty(),"robes and accessories");
                photo(mc,"wild_indigo.png");
                run(mc,p->wardrobe(p,YELLOW));
            }
            case 319 -> { require(YELLOW.full(player),"yellow");photo(mc,"wild_yellow.png"); }
            case 320 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);run(mc,p->look(p,9.64,0,.45,180,6));
            }
            case 346 -> { photo(mc,"wild_yellow_back.png");mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);run(mc,p->wardrobe(p,GUARD)); }
            case 375 -> {
                require(GUARD.full(player) && player.getMainHandItem().is(SABER.get()) && player.getAttributeValue(Attributes.MOVEMENT_SPEED)>.105,"guard sync");
                photo(mc,"wild_guard.png");
                mc.options.setCameraType(CameraType.FIRST_PERSON);mc.getToasts().clear();mc.options.hideGui=false;
                mc.options.fov().set(64);run(mc,p->look(p,0,0,5.7,180,4));
            }
            case 400 -> {
                photo(mc,"wild_blade.png");mc.options.hideGui=true;mc.options.fov().set(52);
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);run(mc,p->wardrobe(p,OFFICIAL));
            }
            case 426 -> { require(OFFICIAL.full(player),"official");photo(mc,"wild_official.png");run(mc,p->wardrobe(p,CROCODILE)); }
            case 453 -> {
                require(CROCODILE.full(player) && player.getMaxAirSupply()==600,"air sync");photo(mc,"wild_armor.png");
                mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.fov().set(60);
                run(mc,p->{p.setGameMode(GameType.SURVIVAL);p.setAirSupply(600);look(p,24,-3.9,6.8,185,-11);});
            }
            case 478 -> {
                require(player.isUnderWater() && player.getAirSupply()>300,"swimming");photo(mc,"wild_water.png");
                System.out.println("FOLKLORE_WILDLIFE_OK air="+player.getAirSupply());
                run(mc,p->{
                    dress(p,OFFICIAL);look(p,9.7,0,2.6,180,3);
                    p.getInventory().setItem(1,new ItemStack(Fuzhou.COIN.get(),54));
                    p.getInventory().setItem(2,new ItemStack(RICE.get(),4));
                    p.getInventory().setItem(3,Wildlife.VELVET.get().getDefaultInstance());
                });
            }
            case 488 -> {
                require(OFFICIAL.full(player) && player.getMaxAirSupply()==300 && player.getAirSupply()<=300,
                        "client air "+player.getAirSupply()+"/"+player.getMaxAirSupply()+" changed="+OFFICIAL.full(player));
                run(mc,p->{
                    require(p.getAirSupply()<=300 && p.getMaxAirSupply()==300,"server clamp");
                    System.out.println("FOLKLORE_AIR_CLAMP_OK server="+p.getAirSupply());
                    var young=place(p.serverLevel(),Taoist.YOUNG.get(),9,0,-14);young.mobInteract(p,MAIN_HAND);
                });
            }
            case 502 -> { require(player.getMaxAirSupply()==300 && player.getAirSupply()<=300,"air clamp");touch(mc,59,141); }
            case 512 -> touch(mc,259,102);
            case 523 -> {
                require(((TaoistMenu)player.containerMenu).data.get(TaoistMenu.DISCOUNT)==1,"discount");
                photo(mc,"wild_price.png");touch(mc,216,172);
            }
            case 540 -> {
                require(((TaoistMenu)player.containerMenu).data.get(TaoistMenu.CASH)==0,"whole order");player.closeContainer();
            }
            case 547 -> run(mc,p->{
                require(p.getInventory().countItem(Fuzhou.INK.get())==12,"purchased ink");
                var elder=place(p.serverLevel(),Taoist.ELDER.get(),10,0,10);elder.resident=true;elder.mobInteract(p,MAIN_HAND);
            });
            case 568 -> touch(mc,235,204);
            case 579 -> touch(mc,232,80);
            case 590 -> touch(mc,232,114);
            case 602 -> touch(mc,176,114);
            case 616 -> {
                var d=((TaoistMenu)player.containerMenu).data;
                require(d.get(TaoistMenu.TRACK)==6 && d.get(TaoistMenu.PROGRESS+4)==5,"page 2 progress");
                photo(mc,"wild_jobs.png");touch(mc,229,81);
            }
            case 631 -> {
                require(((TaoistMenu)player.containerMenu).data.get(TaoistMenu.JOB+4)==Commission.DONE,"claim medicine");
                player.closeContainer();
            }
            case 641 -> run(mc,p->{
                require(p.getInventory().countItem(Charm.CLEANSE.get())==2 && p.getInventory().countItem(Wildlife.VELVET.get())==0,"delivery");
                System.out.println("FOLKLORE_WARDROBE_OK sets=5 ink=12 price=54 track=6 talismans=2");
            });
            case 645 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.fov().set(52);
                run(mc,p->wardrobe(p,INDIGO));
            }
            case 656 -> {
                poseStart=player.position();mc.options.keyShift.setDown(true);mc.options.keyUp.setDown(true);
            }
            case 677 -> {
                require(player.isCrouching() && player.position().distanceToSqr(poseStart)>.04,"moving robe pose");
                photo(mc,"wild_pose.png");mc.options.keyShift.setDown(false);mc.options.keyUp.setDown(false);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("garments"),0);
            }
            case 699 -> {
                require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"garment handbook");
                photo(mc,"wild_book.png");
                vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("garments"),5);
            }
            case 721 -> {
                require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"garment recipes");
                photo(mc,"wild_recipes.png");
            }
            case 991 -> {
                System.out.println("FOLKLORE_HANDBOOK_OK garments=20 wildlife=6 kitchen=5 moving=crouch");mc.stop();
            }
        }
    }
}
