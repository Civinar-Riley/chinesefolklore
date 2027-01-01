package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.io.File;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.ClickType;
import top.theillusivec4.curios.api.CuriosApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.server.level.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Only on the test class path. Creates a new disposable flat world, never opens a player's save. */
@EventBusSubscriber(modid=ID, value=Dist.CLIENT)
public final class ClientPreview {
    private static boolean started;
    private static int ticks;
    private static BlockPos base;
    private static final boolean SURVEY = Boolean.getBoolean("folklore.survey");
    private static final boolean COLLECTION = Boolean.getBoolean("folklore.collection");
    private static final boolean SPRING = Boolean.getBoolean("folklore.spring");
    private static final boolean CRACKERS = Boolean.getBoolean("folklore.crackers");
    private static final boolean DOORS = Boolean.getBoolean("folklore.doors");
    private static final boolean NIAN = Boolean.getBoolean("folklore.nian");
    private static final boolean ZHONGYUAN = Boolean.getBoolean("folklore.zhongyuan");
    private static final boolean FIELD_TOOLS = Boolean.getBoolean("folklore.fieldTools");
    private static final boolean WEAPON_RACKS = Boolean.getBoolean("folklore.weaponRacks");
    private static final boolean FURNITURE = Boolean.getBoolean("folklore.furniture");
    private static final boolean STORAGE = Boolean.getBoolean("folklore.storage");
    private static final boolean BEDS = Boolean.getBoolean("folklore.beds");
    private static final boolean SCREENS = Boolean.getBoolean("folklore.screens");
    private static final boolean LONG_TABLES = Boolean.getBoolean("folklore.longTables");
    private static final boolean WALL_DECOR = Boolean.getBoolean("folklore.wallDecor");
    private static final boolean TAIJI_MURAL = Boolean.getBoolean("folklore.taijiMural");
    private static final boolean COURTYARD = Boolean.getBoolean("folklore.courtyard");
    private static final boolean POTTERY = Boolean.getBoolean("folklore.pottery");
    private static final boolean GARDEN_DECOR = Boolean.getBoolean("folklore.gardenDecor");
    private static final boolean CANDLE_STAND = Boolean.getBoolean("folklore.candleStand");
    private static final boolean SURFACES = Boolean.getBoolean("folklore.surfaces");
    private static final boolean HANGINGS = Boolean.getBoolean("folklore.hangings");
    private static final boolean PACKETS = Boolean.getBoolean("folklore.packets");
    private static final boolean LIGHTS = Boolean.getBoolean("folklore.lights");
    private static final boolean WILDLIFE = Boolean.getBoolean("folklore.wildlife");
    private static final boolean RELICS = Boolean.getBoolean("folklore.relics");
    private static final boolean KING = Boolean.getBoolean("folklore.king");
    private static final boolean PAPER = Boolean.getBoolean("folklore.paper");
    private static final boolean SPIRITS = Boolean.getBoolean("folklore.spirits");
    private static final boolean GRAVES = PAPER || SPIRITS || Boolean.getBoolean("folklore.graves");
    private static final boolean TEMPLE = Boolean.getBoolean("folklore.temple");
    private static final boolean SHRINE = Boolean.getBoolean("folklore.shrine");
    private static final boolean MORTUARY = Boolean.getBoolean("folklore.mortuary");
    private static final boolean ESCORT = Boolean.getBoolean("folklore.escort");
    private static final boolean WORKSHOP = Boolean.getBoolean("folklore.workshop");

    private static BlockState block(String n) { return BuiltInRegistries.BLOCK.getOptional(id(n)).orElseThrow().defaultBlockState(); }
    private static void put(ServerLevel w, int x, int y, int z, BlockState s) { w.setBlock(base.offset(x,y,z),s,3); }
    private static void place(ServerLevel w, int x, int y, int z, String n) { put(w,x,y,z,block(n)); }
    private static BlockState facing(String n, Direction direction) {
        return block(n).setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
    }
    private static void house(ServerLevel w) {
        for (int x=-6; x<=6; x++) {
            int ax=Math.abs(x);
            for (int z=-7; z<=1; z++) {
                int rise=Math.min(1-z, z+7);
                if (ax<=5 && z>=-6) {
                    place(w,x,0,z,"blue_bricks");
                    if (z<=0) {
                        place(w,x,4,z,"peach_planks");
                        if (ax==5 || z==-6) for (int y=1; y<5+rise; y++) place(w,x,y,z,"lime_wall");
                    }
                }
                put(w,x,5+rise,z,z==-3 ? block("roof_tiles") : facing("roof_tile_stairs",z>-3 ? Direction.NORTH : Direction.SOUTH));
            }
            put(w,x,10,-3, ax==6 ? facing("chiwen", x<0 ? Direction.EAST : Direction.WEST) : block("ridge"));
            put(w,x,5,2,facing(ax==6 ? "upturned_eave" : "eave_tile",Direction.SOUTH));
            if (ax>5) continue;
            boolean column=ax==5 || ax==1;
            for (int y=1; y<=3; y++) {
                if (column) {
                    place(w,x,y,0,"peach_log");
                    place(w,x,y,1,"vermilion_pillar");
                } else if (x==0) {
                    if (y==3) place(w,x,y,0,"peach_planks");
                } else if (y==1) place(w,x,y,0,"peach_planks");
                else put(w,x,y,0,block(ax==3 && y==3 ? "peach_dragon_lattice" : "peach_meander_lattice")
                        .setValue(LatticeBlock.ALONG_X,true).setValue(LatticeBlock.EAST,true).setValue(LatticeBlock.WEST,true));
            }
            place(w,x,4,1,column ? "vermilion_dougong" : ax==3 ? "peach_lantern" : "dark_oak_carved_beam");
            place(w,x,0,2,column ? "square_base" : "blue_brick_stairs");
        }
        var door=facing("peach_door", Direction.NORTH);
        w.setBlock(base.above(),door,2);
        put(w,0,2,0,door.setValue(DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        for (int side : new int[]{-1,1}) {
            for (int x=1; x<=4; x++) place(w,side*x,0,4,x==2 ? "cloud_stone_bricks" : "polished_bluestone");
            put(w,side*2,1,4,facing(side<0 ? "round_bronze_ding" : "square_bronze_ding",Direction.SOUTH));
            IncenseEntity be=(IncenseEntity)w.getBlockEntity(base.offset(side*2,1,4));
            be.addAsh();
            for (int j=0; j<(side<0 ? 3 : 4); j++) be.insert();
            be.ignite(w);
            place(w,side*4,1,4,"incense");
            ((IncenseEntity)w.getBlockEntity(base.offset(side*4,1,4))).ignite(w);
        }
    }
    private static void garden(ServerLevel w) {
        for (int x=-17; x<=17; x++) for (int z=-10; z<=18; z++) {
            int ax=Math.abs(x);
            if ((ax<=6 && z>=-7 && z<=6) || (z>6 && ax<=2))
                place(w,x,-1,z,ax==2 && z>6 ? "polished_bluestone" : "bluestone");
            if (z==-10 || ax==17) {
                for (int y=0; y<3; y++) place(w,x,y,z,y==0 ? "blue_bricks" : "lime_wall");
                put(w,x,3,z,facing("wall_cap",z==-10 ? Direction.NORTH : Direction.EAST));
            }
            if (ax>=7 && ax<=11 && z>0 && z<=6) {
                put(w,x,-1,z,Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE,7));
                put(w,x,0,z,CROP.get().getStateForAge(7));
            }
            if (x>=5 && x<=15 && z>=8 && z<=15) {
                if (x==5 || x==15 || z==8 || z==15) place(w,x,-1,z,"blue_bricks");
                else {
                    put(w,x,-2,z,Blocks.GRAVEL.defaultBlockState());
                    put(w,x,-1,z,Blocks.WATER.defaultBlockState());
                }
            }
        }
        var tree=w.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("peach_tree"));
        var random=net.minecraft.util.RandomSource.create(2704);
        for (int side : new int[]{-1,1}) {
            for (int[] site : new int[][]{{9,-4},{14,4},{10,7},{14,-6},{4,-9},{16,13}})
                tree.place(w,w.getChunkSource().getGenerator(),random,base.offset(site[0]*side,0,site[1]));
            int z=7;
            place(w,side*4,0,z,"meander_stone_bricks");
            place(w,side*4,1,z,"vermilion_pillar");
            put(w,side*4,2,z,Blocks.DARK_OAK_PLANKS.defaultBlockState());
            place(w,side*4,3,z,"wall_cap");
            put(w,side*4,2,z+1,block("peach_lantern").setValue(PeachLantern.SUPPORT,PeachLantern.Mount.NORTH));
        }
        var ordinary=new net.minecraft.world.entity.vehicle.Boat(w,base.getX()+8.6,base.getY(),base.getZ()+11.8);
        var cargo=new net.minecraft.world.entity.vehicle.ChestBoat(w,base.getX()+12.1,base.getY(),base.getZ()+11.1);
        for (var boat : new net.minecraft.world.entity.vehicle.Boat[]{ordinary,cargo}) {
            boat.setVariant(PeachBoats.PEACH.getValue());
            boat.setYRot(boat==ordinary ? 52 : -63);
            w.addFreshEntity(boat);
        }
    }
    private static void outcrop(ServerLevel w) {
        var rng=net.minecraft.util.RandomSource.create(646L);
        for(int x=-15; x<=-6; x++) for(int z=9; z<=16; z++) {
            int edge=Math.abs(x+10);
            int h=z<11 ? 4+rng.nextInt(3) : z==11 ? 2+rng.nextInt(2) : z==12 ? 1 : 0;
            if(edge>2 && z<=13) h++;
            for(int y=-1; y<h; y++) {
                Block b=(x<-10 || y<0) ? Blocks.DEEPSLATE : Blocks.STONE;
                if(rng.nextInt(6)==0) b=Blocks.TUFF;
                put(w,x,y,z+16,b.defaultBlockState());
            }
        }
        place(w,-12,1,27,"deepslate_cinnabar_ore");
        place(w,-11,0,28,"deepslate_cinnabar_ore");
        place(w,-11,1,27,"deepslate_cinnabar_ore");
        place(w,-9,1,27,"cinnabar_ore");
        place(w,-8,0,28,"cinnabar_ore");
        place(w,-10,1,28,"cinnabar_cluster");
        put(w,-12,2,28,block("cinnabar_cluster").setValue(AmethystClusterBlock.FACING,Direction.SOUTH));
    }
    private static void gallery(ServerLevel w) {
        for (int x=-9; x<=10; x++) {
            for (int z=-30; z<=-14; z++) place(w,x,-1,z,"bluestone");
            for (int y=0; y<=6; y++) place(w,x,y,-28,"lime_wall");
            place(w,x,0,-26,"blue_bricks");
            place(w,x,3,-26,"dark_oak_carved_beam");
            place(w,x,6,-26,"roof_tiles");
            put(w,x,6,-25,facing("eave_tile",Direction.SOUTH));
            if (x < -4 || x > 5) {
                for (int y=1; y<6; y++) place(w,x,y,-26,x==-5 || x==6 ? "vermilion_pillar" : "lime_wall");
                if (x==-6 || x==7) put(w,x,4,-25,block("peach_lantern").setValue(PeachLantern.SUPPORT,PeachLantern.Mount.NORTH));
                continue;
            }
            for (int r=0; r<2; r++) {
                String wood=WOODS.get((x+4)/2+5*r);
                var frame=block(wood+(x%2==0 ? "_meander_lattice" : "_dragon_lattice"));
                for (int y=4-3*r; y<=5-3*r; y++) put(w,x,y,-26,frame.setValue(LatticeBlock.ALONG_X,true));
            }
        }
    }
    private static void scene(ServerPlayer p) {
        ServerLevel w=p.serverLevel();
        base=new BlockPos(p.getBlockX(),-60,p.getBlockZ());
        w.setDayTime(3400);
        p.setGameMode(GameType.SPECTATOR);
        garden(w);
        house(w);
        gallery(w);
        outcrop(w);
        view(p,.5,1.83,14.25,180,-3);
    }
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) throws Exception {
        if(!Boolean.getBoolean("folklore.preview"))return;
        Minecraft mc=Minecraft.getInstance();
        if(!started && mc.screen instanceof TitleScreen title && mc.getOverlay()==null) {
            started=true;
            var missing=mc.getModelManager().getMissingModel();
            int states=0;
            for(var b:BLOCKS.getEntries()) for (var s:b.get().getStateDefinition().getPossibleStates()) {
                if(mc.getBlockRenderer().getBlockModel(s)==missing)throw new IllegalStateException("Missing "+s);
                states++;
            }
            for(var i:ITEMS.getEntries()) if(mc.getItemRenderer().getModel(i.get().getDefaultInstance(),null,null,0)==missing)throw new IllegalStateException("Missing "+i.getId());
            System.out.println("FOLKLORE_MODELS_OK states="+states+" items="+ITEMS.getEntries().size());
            mc.options.hideGui=true;
            mc.options.fov().set(62);
            var rules=new GameRules();
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false,null);
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null);
            rules.getRule(GameRules.RULE_RANDOMTICKING).set(0,null);
            var settings=new LevelSettings("Peach Court",GameType.CREATIVE,false,Boolean.getBoolean("folklore.qingAI") || COLLECTION || FIELD_TOOLS || ZHONGYUAN || NIAN || CRACKERS || WILDLIFE || RELICS || KING || PAPER || SPIRITS || TEMPLE || WORKSHOP || ESCORT || MORTUARY ? Difficulty.NORMAL : Difficulty.PEACEFUL,true,rules,WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("court_"+System.currentTimeMillis(),settings,new WorldOptions(GRAVES ? Long.getLong("folklore.graveSeed",271230L) : 271228L,GRAVES || TEMPLE || SHRINE || MORTUARY && SURVEY,false),
                    registries->registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(GRAVES || TEMPLE || SHRINE || SURVEY ? WorldPresets.NORMAL : WorldPresets.FLAT).createWorldDimensions(),title);
            return;
        }
        if(!started || mc.level==null || mc.player==null || mc.getSingleplayerServer()==null)return;
        if (Boolean.getBoolean("folklore.inventoryIcons") && (ticks>=12 || mc.screen==null)) {ticks++;InventoryIconPreview.tick(mc);return;}
        if (Boolean.getBoolean("folklore.peachLantern") && (ticks>=12 || mc.screen==null)) {ticks++;PeachLanternPreview.tick(mc);return;}
        if (Boolean.getBoolean("folklore.bellModel") && (ticks>=12 || mc.screen==null)) {ticks++;BellModelPreview.tick(mc);return;}
        if (Boolean.getBoolean("folklore.coffinLid") && (ticks>=12 || mc.screen==null)) {ticks++;CoffinLidPreview.tick(mc);return;}
        if (Boolean.getBoolean("folklore.qingAI") && (ticks>=12 || mc.screen==null)) {ticks++;QingZombiePreview.tick(mc);return;}
        if (Boolean.getBoolean("folklore.xiuchun") && (ticks>=12 || mc.screen==null)) {ticks++;XiuchunPreview.tick(mc);return;}
        if (Boolean.getBoolean("folklore.workstations") && (ticks>=12 || mc.screen==null)) {ticks++;WorkstationPreview.tick(mc);return;}
        if (Boolean.getBoolean("folklore.architecture") && (ticks>=12 || mc.screen==null)) {ticks++;ArchitecturePreview.tick(mc);return;}
        if (Boolean.getBoolean("folklore.entrancePlaques") && (ticks>=12 || mc.screen==null)) {ticks++;EntrancePlaquePreview.tick(mc);return;}
        if (Boolean.getBoolean("folklore.taoists") && (ticks>=12 || mc.screen==null)) {ticks++;TaoistPreview.tick(mc);return;}
        if (COLLECTION && (ticks>=12 || mc.screen==null)) {ticks++;CollectionPreview.tick(mc);return;}
        if (WEAPON_RACKS && (ticks>=12 || mc.screen==null)) {ticks++;WeaponRackPreview.tick(mc);return;}
        if (FURNITURE && (ticks>=12 || mc.screen==null)) {ticks++;FurniturePreview.tick(mc);return;}
        if (BEDS && (ticks>=12 || mc.screen==null)) {ticks++;CanopyBedPreview.tick(mc);return;}
        if (SCREENS && (ticks>=12 || mc.screen==null)) {ticks++;FoldingScreenPreview.tick(mc);return;}
        if (LONG_TABLES && (ticks>=12 || mc.screen==null)) {ticks++;LongTablePreview.tick(mc);return;}
        if (WALL_DECOR && (ticks>=12 || mc.screen==null)) {ticks++;WallDecorPreview.tick(mc);return;}
        if (TAIJI_MURAL && (ticks>=12 || mc.screen==null)) {ticks++;TaijiMuralPreview.tick(mc);return;}
        if (COURTYARD && (ticks>=12 || mc.screen==null)) {ticks++;CourtyardPreview.tick(mc);return;}
        if (POTTERY && (ticks>=12 || mc.screen==null)) {ticks++;PotteryPreview.tick(mc);return;}
        if (GARDEN_DECOR && (ticks>=12 || mc.screen==null)) {ticks++;GardenDecorPreview.tick(mc);return;}
        if (CANDLE_STAND && (ticks>=12 || mc.screen==null)) {ticks++;CandleStandPreview.tick(mc);return;}
        if (SURFACES && (ticks>=12 || mc.screen==null)) {ticks++;SurfacePreview.tick(mc);return;}
        if (HANGINGS && (ticks>=12 || mc.screen==null)) {ticks++;HangingPreview.tick(mc);return;}
        if (STORAGE && (ticks>=12 || mc.screen==null)) {ticks++;StorageFurniturePreview.tick(mc);return;}
        if (FIELD_TOOLS && (ticks>=12 || mc.screen==null)) {ticks++;FieldToolPreview.tick(mc);return;}
        if (CRACKERS && (ticks>=12 || mc.screen==null)) { ticks++; FirecrackerPreview.tick(mc); return; }
        if (DOORS && (ticks>=12 || mc.screen==null)) { ticks++; DoorWardPreview.tick(mc); return; }
        if (ZHONGYUAN && (ticks>=12 || mc.screen==null)) {ticks++;GhostFestivalPreview.tick(mc);return;}
        if (NIAN && (ticks>=12 || mc.screen==null)) { ticks++; NianPreview.tick(mc); return; }
        if (PACKETS && (ticks>=12 || mc.screen==null)) { ticks++; RedPacketPreview.tick(mc); return; }
        if (SPRING && (ticks>=12 || mc.screen==null)) { ticks++; SpringPreview.tick(mc); return; }
        if (LIGHTS && (ticks>=12 || mc.screen==null)) { ticks++; LightsPreview.tick(mc); return; }
        if (WILDLIFE && (ticks>=12 || mc.screen==null)) { ticks++; WildlifePreview.tick(mc); return; }
        if (RELICS && (ticks>=12 || mc.screen==null)) { RelicPreview.tick(mc,++ticks); return; }
        if (KING && (ticks>=12 || mc.screen==null)) { KingPreview.tick(mc,++ticks); return; }
        if (PAPER && (ticks >= 12 || mc.screen == null)) { paper(mc); return; }
        if (SPIRITS && (ticks >= 12 || mc.screen == null)) { spirits(mc); return; }
        if (GRAVES && (ticks >= 12 || mc.screen == null)) { graves(mc); return; }
        if (TEMPLE && (ticks >= 12 || mc.screen == null)) { temple(mc); return; }
        if (SHRINE && (ticks >= 12 || mc.screen == null)) { shrine(mc); return; }
        if (Boolean.getBoolean("folklore.economy") && (ticks >= 12 || mc.screen == null)) { economy(mc); return; }
        if(MORTUARY && mc.screen==null) { mortuary(mc); return; }
        if(ESCORT && (ticks>=100 || mc.screen==null)) { escort(mc); return; }
        if(WORKSHOP && (ticks >= 100 || mc.screen == null)) { workshop(mc); return; }
        if(mc.screen!=null)return;
        var server=mc.getSingleplayerServer();
        var uuid=mc.player.getUUID();
        ticks++;
        if (SURVEY) {
            if (ticks == 12) server.execute(() -> WorldSurvey.start(server.getPlayerList().getPlayer(uuid)));
            if (WorldSurvey.complete) mc.stop();
            return;
        }
        if(ticks==12) server.execute(() -> scene(server.getPlayerList().getPlayer(uuid)));
        String file = switch (ticks) {
            case 165 -> "court.png";
            case 240 -> "bronze.png";
            case 320 -> "boats.png";
            case 420 -> "lattices.png";
            case 510 -> "cinnabar.png";
            case 625 -> "lanterns.png";
            default -> null;
        };
        if (file!=null) {
            try(var shot=Screenshot.takeScreenshot(mc.getMainRenderTarget())) { shot.writeToFile(new File(file)); }
            System.out.println("FOLKLORE_PREVIEW_OK "+file);
        }
        switch (ticks) {
            case 170 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid),.5,1.05,7.9,180,18));
            case 245 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid),10.4,.78,16.3,180,20));
            case 325 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid),1,1.66,-18.3,180,0));
            case 425 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid),-9.65,1.22,31.6,180,19));
            case 515 -> server.execute(() -> {
                server.overworld().setDayTime(13000);
                view(server.getPlayerList().getPlayer(uuid),-1.75,1.3,12.8,193,-9);
            });
            case 635 -> mc.stop();
        }
    }
    static void photo(Minecraft mc, String path) throws Exception {
        try(var shot=Screenshot.takeScreenshot(mc.getMainRenderTarget())) { shot.writeToFile(new File(path)); }
        System.out.println("FOLKLORE_PREVIEW_OK "+path);
    }
    private static volatile boolean clueVerified;
    private static int waitTicks;
    private static Direction front;
    private static int expectedCoins, terrainWait;
    private static Taoist young, elder;
    private static BlockPos relative(int forward, int side) {
        return base.relative(front,forward).relative(front.getClockWise(),side);
    }
    private static void camera(ServerPlayer p,int forward,int side,double up,float turn,float pitch) {
        var delta=relative(forward,side).subtract(base);
        view(p,delta.getX()+.5,up,delta.getZ()+.5,front.toYRot()+180+turn,pitch);
    }
    private static int clickWait;
    private static void press(Minecraft mc,int x,int y) {
        if (mc.screen instanceof TaoistScreen screen && screen.mouseClicked(screen.getGuiLeft()+x,screen.getGuiTop()+y,0)) {
            clickWait=0;
            return;
        }
        if (++clickWait>80) throw new IllegalStateException("Inactive temple control at tick "+ticks);
        ticks--;
    }
    private static volatile boolean graveReady;
    private static int movedAt;
    private static void findGrave(ServerPlayer p, boolean single) {
        var w=p.serverLevel();
        var name=single ? "lonely_grave" : "small_cemetery";
        var type=w.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(id(name)).orElseThrow();
        var located=w.getChunkSource().getGenerator().findNearestMapStructure(w,HolderSet.direct(type),new BlockPos(0,80,0),16,false);
        if (located==null) throw new IllegalStateException("Missing "+name);
        var bounds=w.getChunkAt(located.getFirst()).getStartForStructure(type.value()).getPieces().getFirst().getBoundingBox();
        var markers=BlockPos.betweenClosedStream(bounds).filter(pos -> w.getBlockState(pos).is(Gravestone.STONE.get())).map(BlockPos::immutable).toList();
        int n=markers.size();
        if (single ? n!=1 : n<3 || n>5) throw new IllegalStateException("Graves: "+n);
        var first=markers.getFirst();
        base=new BlockPos(bounds.getCenter().getX(),first.getY()-1,bounds.getCenter().getZ());
        front=w.getBlockState(first).getValue(Gravestone.FACE);
        for (var pos:markers) {
            var stand=pos.below().relative(front);
            if (!w.getBlockState(stand).is(Gravestone.STAND.get()) || !w.getBlockState(stand.above()).is(block("ritual_candle").getBlock()))
                throw new IllegalStateException("Missing stand or candle "+pos);
        }
        int coffins=0, barrels=0, paper=0, sticks=0;
        for (var pos:BlockPos.betweenClosed(bounds.minX(),bounds.minY(),bounds.minZ(),bounds.maxX(),bounds.maxY(),bounds.maxZ())) {
            var s=w.getBlockState(pos);
            if (s.is(Blocks.SPAWNER)) throw new IllegalStateException("Spawner");
            if (s.is(CoffinBlock.WOOD.get())) {
                coffins++;
                if (!s.getValue(CoffinBlock.HEAD) && !(w.getBlockEntity(pos) instanceof Coffin c && c.empty()))
                    throw new IllegalStateException("Unexpected body");
            }
            if (w.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity barrel) {
                barrels++;
                paper=barrel.countItem(Gravestone.MONEY.get()); sticks=barrel.countItem(INCENSE.get().asItem());
                if (!(paper>=2 && paper<=8 && sticks==0 || sticks>=1 && sticks<=4 && paper==0))
                    throw new IllegalStateException("Bad offerings");
            }
        }
        if (barrels>1 || coffins!=0 && coffins!=2) throw new IllegalStateException("Site loot");
        System.out.printf("FOLKLORE_GRAVES seed=%d %s %s front=%s graves=%d coffins=%d barrels=%d paper=%d incense=%d%n",
                w.getSeed(),name,base,front,n,coffins/2,barrels,paper,sticks);
        w.setDayTime(single ? 9300 : 10600);
        p.setGameMode(GameType.SPECTATOR);
        if (single) camera(p,3,-2,1.25,-32,25);
        else if (n==5 || n==4) camera(p,12,4,7,18,33);
        else camera(p,7,1,3.6,8,29);
        movedAt=w.getServer().getTickCount();
        graveReady=true;
    }
    private static PaperDoll doll;
    private static volatile int paperStage;
    private static net.minecraft.world.phys.Vec3 original;
    private static void paper(Minecraft mc) throws Exception {
        var server=mc.getSingleplayerServer();
        var uuid=mc.player.getUUID();
        ticks++;
        if (ticks==12) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);
            findGrave(p,false);
            p.serverLevel().setDayTime(12600);
            camera(p,9,0,-.12,0,7);
            paperStage=1;
        });
        if (ticks==13 && paperStage<1 || ticks==80 && (server.getTickCount()-movedAt<140 ||
                !mc.levelRenderer.hasRenderedAllSections() && server.getTickCount()-movedAt<220)) {
            if (++waitTicks>2600) throw new IllegalStateException("Cemetery timed out");
            ticks--; return;
        }
        if (ticks==82) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);
            var w=p.serverLevel();
            var dolls=w.getEntitiesOfClass(PaperDoll.class,new net.minecraft.world.phys.AABB(base).inflate(9));
            int halves=0;
            for (var pos:BlockPos.betweenClosed(base.offset(-7,0,-7),base.offset(7,1,7)))
                if (w.getBlockState(pos).is(PaperFigure.FIGURE.get())) halves++;
            System.out.println("FOLKLORE_PAPER_SITE "+dolls+" halves="+halves+" front="+front);
            if (dolls.size()!=1 || halves!=6) throw new IllegalStateException("Paper attendants missing");
            doll=dolls.getFirst();
            original=doll.position();
            p.setGameMode(GameType.SURVIVAL);
            camera(p,9,0,0,0,7);
            movedAt=server.getTickCount();
            paperStage=2;
        });
        if (ticks==115) {
            if (paperStage<2 || server.getTickCount()-movedAt<35) {
                if (++waitTicks>2900) throw new IllegalStateException("Paper display unavailable");
                ticks--; return;
            }
            photo(mc,"attendants.png");
        }
        if (ticks==120) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);
            if (!doll.still() || doll.position().distanceTo(original)>.02) throw new IllegalStateException("Moved while watched");
            System.out.println("FOLKLORE_WATCH_OK at "+original+" yaw="+doll.getYRot());
            camera(p,10,0,0,180,5);
            movedAt=server.getTickCount();
            paperStage=3;
        });
        if (ticks==121) {
            if (paperStage<3 || server.getTickCount()-movedAt<24) {
                if (++waitTicks>3150) throw new IllegalStateException("Turn timed out");
                ticks--; return;
            }
            server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid);
                camera(p,10,0,0,0,7);
                movedAt=server.getTickCount();
                paperStage=4;
            });
        }
        if (ticks==153) {
            if (paperStage<4 || server.getTickCount()-movedAt<20) {
                if (++waitTicks>3400) throw new IllegalStateException("Look back timed out");
                ticks--; return;
            }
            photo(mc,"stalking.png");
            server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid);
                System.out.println("FOLKLORE_STALK displacement="+doll.position().distanceTo(original)+" still="+doll.still()+" fighting="+doll.fighting());
                if (!doll.still() || doll.position().distanceTo(original)<.2) throw new IllegalStateException("Failed to stalk");
                var charm=Revelation.CHARM.get();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(charm));
                charm.use(p.level(),p,net.minecraft.world.InteractionHand.MAIN_HAND);
                if (!doll.fighting() || !p.getMainHandItem().isEmpty()) throw new IllegalStateException("Revelation failed");
                System.out.println("FOLKLORE_PAPER_REVEAL_OK");
                movedAt=server.getTickCount();
                paperStage=5;
            });
        }
        if (ticks==168) {
            if (paperStage<5 || server.getTickCount()-movedAt<10) {
                if (++waitTicks>3650) throw new IllegalStateException("Reveal timed out");
                ticks--; return;
            }
            photo(mc,"unmasked.png");
        }
        if (ticks==190) photo(mc,"attack.png");
        if (ticks==220) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);
            if (p.getHealth()>=20) throw new IllegalStateException("No attack");
            System.out.println("FOLKLORE_PAPER_ATTACK_OK hp="+p.getHealth());
            paperStage=6;
        });
        if (ticks==225) {
            if (paperStage<6) {
                if (++waitTicks>3800) throw new IllegalStateException("Attack timed out");
                ticks--; return;
            }
            mc.stop();
        }
    }
    private static WanderingGhost ghost;
    private static volatile boolean ghostChecked;
    private static void prepareGhost(ServerPlayer p) {
        findGrave(p,false);
        var w=p.serverLevel();
        // Keep the altar demonstration isolated from the cemetery ambush.
        for (var figure:w.getEntitiesOfClass(PaperDoll.class,new net.minecraft.world.phys.AABB(base).inflate(9))) figure.discard();
        var type=WanderingGhost.TYPE.get();
        var at=relative(0,0);
        if (!WanderingGhost.nearHaunt(w,at) || WanderingGhost.nearHaunt(w,at.above(64)))
            throw new IllegalStateException("Ghost habitat");
        w.setDayTime(18000);
        w.updateSkyBrightness();
        var site=BlockPos.betweenClosedStream(at.offset(-7,0,-7),at.offset(7,0,7)).filter(pos ->
                w.isEmptyBlock(pos) && w.isEmptyBlock(pos.above()) && WanderingGhost.spawn(type,w,
                        net.minecraft.world.entity.MobSpawnType.NATURAL,pos,w.random)).findFirst().orElseThrow().immutable();
        w.setDayTime(6000);
        w.updateSkyBrightness();
        if (WanderingGhost.spawn(type,w,net.minecraft.world.entity.MobSpawnType.NATURAL,site,w.random))
            throw new IllegalStateException("Daytime spawn");
        System.out.println("FOLKLORE_HAUNT_OK night only, site="+site);
        w.setDayTime(12640);
        w.updateSkyBrightness();
        ghost=type.create(w);
        // The preview spawns the cemetery encounter explicitly after checking the natural spawn rules.
        ghost.getPersistentData().putString(ID+".origin","cemetery");
        ghost.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,front.toYRot()-12,0);
        ghost.setYHeadRot(front.toYRot()-12);
        ghost.setNoAi(true);
        w.addFreshEntity(ghost);
        camera(p,3,-1,-.1,-17,10);
        ghostChecked=true;
    }
    private static void layAltar(ServerPlayer p) {
        var w=p.serverLevel();
        var at=relative(3,0);
        for (int x=-3;x<=3;x++) for (int z=2;z<=6;z++) {
            var pos=relative(z,x);
            w.setBlock(pos.below(),block(Math.abs(x)<=1?"polished_bluestone":"blue_bricks"),3);
            w.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
            w.setBlock(pos.above(),Blocks.AIR.defaultBlockState(),3);
        }
        var state=Rites.PEACH_ALTAR.get().defaultBlockState().setValue(OfferingTable.FACE,front);
        w.setBlock(at,state,3);
        Rites.PEACH_ALTAR.get().setPlacedBy(w,at,state,p,ItemStack.EMPTY);
        for (int x=-1;x<=1;x++) {
            var tray=(Offerings)w.getBlockEntity(relative(3,x));
            tray.items.set(1,new ItemStack(Gravestone.MONEY.get()));
            tray.sync();
        }
        for (int x:new int[]{-2,2}) {
            w.setBlock(relative(3,x),Gravestone.STAND.get().defaultBlockState(),3);
            w.setBlock(relative(3,x).above(),Rites.CANDLE.get().defaultBlockState().setValue(CandleBlock.LIT,true),3);
        }
        w.setBlock(relative(4,1),ROUND.get().defaultBlockState().setValue(IncenseBlock.Ding.FACING,front),3);
        var ding=(IncenseEntity)w.getBlockEntity(relative(4,1));
        ding.addAsh(); ding.insert(); ding.insert(); ding.ignite(w);
        w.setBlock(relative(4,-1),Gravestone.STAND.get().defaultBlockState(),3);
        w.setBlock(relative(4,-1).above(),OfferingPlate.PLATE.get().defaultBlockState(),3);
        var dish=(OfferingPlate.Contents)w.getBlockEntity(relative(4,-1).above());
        dish.add(new ItemStack(Economy.RICE_BOWL.get()));
        camera(p,7,-1,1.04,-12,17);
        p.setGameMode(GameType.CREATIVE);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,Revelation.CHARM.get().getDefaultInstance());
        Revelation.CHARM.get().use(w,p,net.minecraft.world.InteractionHand.MAIN_HAND);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        if (!ghost.revealed() || ghost.isInvisible()) throw new IllegalStateException("Revelation");
        if (!ReturnRite.allowed(ghost) || !Commission.REPOSE.accept(p) || !Commission.REPOSE.track(p))
            throw new IllegalStateException("Cemetery commission setup");
    }
    private static void spirits(Minecraft mc) throws Exception {
        var server=mc.getSingleplayerServer();
        var uuid=mc.player.getUUID();
        if (++ticks==12) server.execute(()->prepareGhost(server.getPlayerList().getPlayer(uuid)));
        if (ticks==13 && !ghostChecked || ticks==80 && !mc.levelRenderer.hasRenderedAllSections() && server.getTickCount()-movedAt<160) {
            if (++waitTicks>2400) throw new IllegalStateException("Ghost terrain timed out");
            ticks--; return;
        }
        if (ticks==90) photo(mc,"ghost.png");
        if (ticks==95) server.execute(()->layAltar(server.getPlayerList().getPlayer(uuid)));
        if (ticks==135) photo(mc,"offerings.png");
        if (ticks==136) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);
            p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,owner)->new RitualMenu(id,inv,relative(3,0)),Rites.PEACH_ALTAR.get().getName()));
        });
        if (ticks==150 || ticks==165) {
            if (!(mc.screen instanceof RitualScreen screen) || ticks==165 && !((RitualMenu)mc.player.containerMenu).ready()) {
                if (++waitTicks>2600) throw new IllegalStateException("Ritual menu unavailable");
                ticks--; return;
            }
            if (ticks==150) screen.mouseClicked(screen.getGuiLeft()+218,screen.getGuiTop()+37,0);
            else {
                if (((RitualMenu)mc.player.containerMenu).rite()!=RitualMenu.Rite.REPOSE) throw new IllegalStateException("Repose tab");
                screen.mouseClicked(screen.getGuiLeft()+187,screen.getGuiTop()+174,0);
            }
        }
        if (ticks==238) {
            var m=(RitualMenu)mc.player.containerMenu;
            if (m.data.get(7)<=0 || !m.ready()) throw new IllegalStateException("No countdown");
            if (mc.player.getPersistentData().getInt(ID+".pin")!=Commission.REPOSE.ordinal()+1)
                throw new IllegalStateException("Repose advanced before settlement");
            photo(mc,"repose.png");
        }
        if (ticks==380) {
            if (((RitualMenu)mc.player.containerMenu).data.get(7)>0) {
                if (++waitTicks>2900) throw new IllegalStateException("No settlement");
                ticks--; return;
            }
            ghostChecked=false;
            server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid);
                var w=p.serverLevel();
                if (ghost.isAlive() || Commission.REPOSE.progress(p)!=1 || p.totalExperience!=5 || p.getInventory().countItem(Items.BOWL)!=1 || CoinPouch.balance(p)!=0
                        || ((IncenseEntity)w.getBlockEntity(relative(4,1))).available(w)!=0
                        || ((OfferingPlate.Contents)w.getBlockEntity(relative(4,-1).above())).portions()!=0)
                    throw new IllegalStateException("Wrong settlement");
                System.out.println("FOLKLORE_REPOSE_OK one bowl, 5 XP, no coins");
                ghostChecked=true;
            });
        }
        if (ticks==385) {
            if (!ghostChecked || mc.player.getPersistentData().getInt(ID+".pin")!=((1<<4) | (Commission.REPOSE.ordinal()+1))) {
                if (++waitTicks>3100) throw new IllegalStateException("Server settlement or tracker sync");
                ticks--; return;
            }
            mc.player.closeContainer();
            mc.getToasts().clear();
            mc.options.hideGui=false;
        }
        if (ticks==419) {
            if (mc.screen!=null || mc.player.getPersistentData().getInt(ID+".pin")!=((1<<4) | (Commission.REPOSE.ordinal()+1)))
                throw new IllegalStateException("Missing tracked commission after closing the altar");
            photo(mc,"repose_progress.png");
            System.out.println("FOLKLORE_REPOSE_TRACKER_OK before=0 after=1 goal="+Commission.REPOSE.goal);
            mc.stop();
        }
    }
    private static void graves(Minecraft mc) throws Exception {
        var server=mc.getSingleplayerServer();
        var uuid=mc.player.getUUID();
        ticks++;
        if (ticks==12 || ticks==205) {
            boolean single=ticks==205;
            graveReady=false;
            server.execute(() -> findGrave(server.getPlayerList().getPlayer(uuid),single));
        }
        if ((ticks==13 || ticks==206) && !graveReady) {
            if (++waitTicks>2400) throw new IllegalStateException("Grave search timed out");
            ticks--; return;
        }
        // Client frames can run far ahead of the integrated server during two long teleports.
        // Let generation finish and old tickets expire before the next move or world shutdown.
        if (ticks==120 || ticks==305) {
            int elapsed=server.getTickCount()-movedAt;
            if (elapsed<220 || !mc.levelRenderer.hasRenderedAllSections() && elapsed<300) {
                if (++waitTicks>3600) throw new IllegalStateException("Grave terrain timed out");
                ticks--; return;
            }
        }
        if (ticks==125) photo(mc,"cemetery.png");
        if (ticks==129) server.execute(() -> {
            server.overworld().setDayTime(12600);
            camera(server.getPlayerList().getPlayer(uuid),5,-3,1.8,-28,21);
        });
        if (ticks==195) photo(mc,"twilight.png");
        if (ticks==310) photo(mc,"grave.png");
        if (ticks==314) server.execute(() -> camera(server.getPlayerList().getPlayer(uuid),2,1,.45,25,19));
        if (ticks==368) photo(mc,"epitaph.png");
        if (ticks==375) mc.stop();
    }
    private static void temple(Minecraft mc) throws Exception {
        var server=mc.getSingleplayerServer();
        var uuid=mc.player.getUUID();
        if (++ticks==12) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            var w=p.serverLevel();
            w.setDayTime(9200);
            p.setGameMode(GameType.SPECTATOR);
            var type=w.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(id("taoist_temple")).orElseThrow();
            var located=w.getChunkSource().getGenerator().findNearestMapStructure(w,HolderSet.direct(type),new BlockPos(0,80,0),10,false);
            if (located==null) throw new IllegalStateException("No temple");
            var start=w.getChunkAt(located.getFirst()).getStartForStructure(type.value());
            var bounds=start.getPieces().getFirst().getBoundingBox();
            base=BlockPos.betweenClosedStream(bounds).filter(pos -> {
                var s=w.getBlockState(pos);
                return s.is(Rites.PEACH_ALTAR.get()) && s.getValue(OfferingTable.PART)==1;
            }).findFirst().orElseThrow().immutable();
            front=w.getBlockState(base).getValue(OfferingTable.FACE);
            var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)w.getBlockEntity(relative(-1,-5));
            int coins=chest.countItem(Fuzhou.COIN.get());
            if (coins<3 || coins>16 || chest.countItem(Swiftness.TOME.get())!=1 || chest.countItem(Items.FEATHER)<1
                    || !(w.getBlockEntity(relative(2,0)) instanceof IncenseEntity ding) || ding.ashes()!=1)
                throw new IllegalStateException("Temple loot or altar");
            checkDingFront(w,relative(2,0),SQUARE.get(),front,"temple");
            System.out.println("FOLKLORE_TEMPLE seed="+w.getSeed()+" bounds="+bounds+" altar="+base+" front="+front+" coins="+coins);
            ShrineClue.award(w,p,located.getFirst().offset(16,0,16),result -> {
                var data=Handbook.knowledge(p);
                if (result<8 || !data.contains("templeClue") || !BlockPos.of(data.getLong("templeClue")).equals(located.getFirst()))
                    throw new IllegalStateException("Wrong temple clue");
                clueVerified=true;
            });
            camera(p,37,16,27,31,39);
        });
        if (ticks==13 && !clueVerified) {
            if (++waitTicks>1600) throw new IllegalStateException("Temple clue timeout");
            ticks--; return;
        }
        if (ticks==110 && ++terrainWait<225) { ticks--; return; }
        if (ticks==160) photo(mc,"temple.png");
        if (ticks==161) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            camera(p,20,0,1.4,0,-10);
            var people=p.serverLevel().getEntitiesOfClass(Taoist.class,new net.minecraft.world.phys.AABB(base).inflate(32));
            System.out.println("FOLKLORE_TEMPLE_RESIDENTS "+people);
            young=people.stream().filter(t -> !t.elder() && t.resident).findFirst().orElseThrow();
            elder=people.stream().filter(Taoist::atTemple).findFirst().orElseThrow();
            if (people.size()!=2) throw new IllegalStateException("Duplicate residents");
        });
        if (ticks==208) photo(mc,"hall.png");
        if (ticks==209) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            p.serverLevel().setDayTime(12000);
            elder.setNoAi(true);
            elder.moveTo(relative(1,-6),front.toYRot(),0);
            camera(p,7,0,.3,0,-5);
        });
        if (ticks==255) photo(mc,"altar.png");
        if (ticks==256) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            p.serverLevel().setDayTime(7500);
            for (var npc : new Taoist[]{young,elder}) {
                npc.setNoAi(true);
                npc.moveTo(relative(8,npc==young ? 1 : -1),front.toYRot(),0);
                npc.setYHeadRot(front.toYRot()); npc.setYBodyRot(front.toYRot());
            }
            camera(p,12,0,-.25,0,3);
        });
        if (ticks==290) photo(mc,"priests.png");
        if (ticks==291) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().setItem(1,new ItemStack(Items.EMERALD,4));
            p.getInventory().setItem(2,new ItemStack(CINNABAR.get(),16));
            young.mobInteract(p,net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        // Several game ticks can share a render frame. Wait for a clickable control before moving on.
        switch (ticks) {
            case 310 -> press(mc,257,102);
            case 319,343 -> press(mc,220,173);
            case 334 -> press(mc,58,65);
            case 383,402 -> press(mc,231,79);
            case 419 -> press(mc,119,43);
            case 436 -> press(mc,229,82);
            case 456,550 -> press(mc,45,43);
            case 461 -> press(mc,234,147);
            case 574 -> press(mc,234,181);
            case 589 -> press(mc,170,181);
            case 470,565 -> press(mc,228,113);
            case 484 -> press(mc,164,113);
            case 505 -> press(mc,179,44);
            case 530 -> {
                var d=((TaoistMenu)mc.player.containerMenu).data;
                if (d.get(TaoistMenu.COUNT)!=3 || (mc.player.getPersistentData().getInt(ID+".pin") & 15)!=2)
                    throw new IllegalStateException("Party or track sync failed");
                expectedCoins=34+d.get(TaoistMenu.PAY)+24;
                photo(mc,"return.png");
                press(mc,154,177);
            }
        }
        if (ticks==354) {
            var d=((TaoistMenu)mc.player.containerMenu).data;
            if (d.get(TaoistMenu.CASH)!=14 || d.get(TaoistMenu.GEMS)!=0 || d.get(TaoistMenu.STOCK)!=0
                    || d.get(TaoistMenu.STOCK+1)!=15) throw new IllegalStateException("Temple trade sync");
            photo(mc,"trade.png");
            mc.player.closeContainer();
        }
        if (ticks==362) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            if (p.getInventory().countItem(INCENSE.get().asItem())!=4) throw new IllegalStateException("Missing incense");
            elder.mobInteract(p,net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        if (ticks==450) photo(mc,"study.png");
        if (ticks==467) {
            var d=((TaoistMenu)mc.player.containerMenu).data;
            if (d.get(TaoistMenu.JOB+2)!=Commission.ACTIVE || d.get(TaoistMenu.KNOWN)!=1 || d.get(TaoistMenu.CASH)!=34 || d.get(TaoistMenu.JOB)!=Commission.DONE)
                throw new IllegalStateException("Temple lesson sync");
            photo(mc,"commissions.png");
            System.out.println("FOLKLORE_TEMPLE_OK clue, exchange, incense, commission, lesson");
        }
        // Shorten the journey for the UI test. Native coffins and the origin checks are tested separately.
        if (ticks==489) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            var w=p.serverLevel();
            for (int i=-1;i<=1;i++) {
                var mob=Fuzhou.QING.get().create(w);
                mob.moveTo(relative(10,i),front.toYRot(),0);
                mob.getPersistentData().putString(ID+".origin","mortuary");
                w.addFreshEntity(mob);
                if (!Sealing.bind(mob) || !Escort.get(server).add(p,mob,w.getGameTime())) throw new IllegalStateException("Party setup");
            }
        });
        if (ticks==584) {
            var d=((TaoistMenu)mc.player.containerMenu).data;
            if (d.get(TaoistMenu.JOB+1)!=Commission.DONE || d.get(TaoistMenu.CASH)!=expectedCoins || d.get(TaoistMenu.COUNT)!=0
                    || (mc.player.getPersistentData().getInt(ID+".pin") & 15)!=0) throw new IllegalStateException("Return payout");
            System.out.println("FOLKLORE_RETURN_OK 34 + "+(expectedCoins-58)+" + 24 = "+expectedCoins);
            server.execute(() -> {
                var p=server.getPlayerList().getPlayer(uuid);
                if (p.getInventory().countItem(Pattern.WARD.scroll.get())!=1) throw new IllegalStateException("No gift");
                Trade.give(p,Fuzhou.COIN.get(),64);
            });
        }
        if (ticks==599) {
            var d=((TaoistMenu)mc.player.containerMenu).data;
            if (d.get(TaoistMenu.JOB+3)!=Commission.ACTIVE || (mc.player.getPersistentData().getInt(ID+".pin")&15)!=4)
                throw new IllegalStateException("King job and tracker");
            System.out.println("FOLKLORE_KING_JOB_OK fourth row and pin");photo(mc,"king_commission.png");
        }
        if (ticks==604) press(mc,245,44);
        if (ticks==620) press(mc,67,177);
        if (ticks==645) {
            photo(mc,"scrolls.png");
            press(mc,221,173);
        }
        if (ticks==671) {
            var d=((TaoistMenu)mc.player.containerMenu).data;
            if (d.get(TaoistMenu.STOCK+Trade.THUNDER.ordinal())!=0 || d.get(TaoistMenu.CASH)!=expectedCoins+64-96)
                throw new IllegalStateException("Scroll stock or price");
            mc.player.closeContainer();
            server.execute(() -> {
                var p=server.getPlayerList().getPlayer(uuid);
                var inv=p.getInventory();
                int slot=inv.findSlotMatchingItem(Pattern.THUNDER.scroll.get().getDefaultInstance());
                if (slot<0) throw new IllegalStateException("Missing paid scroll");
                inv.selected=slot<9 ? slot : 0;
                if (slot>=9) inv.pickSlot(slot);
                Pattern.THUNDER.scroll.get().use(p.level(),p,net.minecraft.world.InteractionHand.MAIN_HAND);
                if (!Pattern.THUNDER.known(p) || inv.countItem(Pattern.THUNDER.scroll.get())!=0)
                    throw new IllegalStateException("Scroll use failed");
                System.out.println("FOLKLORE_SCROLL_OK gift, order, stock, payment, reading");
            });
        }
        if (ticks==698) mc.stop();
    }
    private static void checkDingFront(ServerLevel world, BlockPos pos, IncenseBlock vessel, Direction front, String site) {
        var state=world.getBlockState(pos);
        if (!state.is(vessel) || state.getValue(IncenseBlock.Ding.FACING)!=front)
            throw new IllegalStateException(site+" expected ding facing "+front+" at "+pos+", found "+state);
        System.out.println("FOLKLORE_DING_FRONT_OK site="+site+" facing="+front);
    }
    private static void shrine(Minecraft mc) throws Exception {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        if (++ticks == 12) server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            var w = p.serverLevel();
            w.setDayTime(10800);
            p.setGameMode(GameType.SPECTATOR);
            var holder = w.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(id("earth_shrine")).orElseThrow();
            var result = w.getChunkSource().getGenerator().findNearestMapStructure(w, HolderSet.direct(holder), new BlockPos(64,80,-192), 10, false);
            if (result == null) throw new IllegalStateException("no natural shrine");
            var start = w.getChunkAt(result.getFirst()).getStartForStructure(holder.value());
            var bounds = start.getPieces().getFirst().getBoundingBox();
            var pos = BlockPos.betweenClosedStream(bounds).filter(at -> w.getBlockState(at).is(Shrine.TABLET.get()))
                    .findFirst().orElseThrow().immutable();
            front = w.getBlockState(pos).getValue(Shrine.FACE);
            var ding = (IncenseEntity)w.getBlockEntity(pos.relative(front).below());
            if (ding == null || ding.ashes() != 1 || ding.insert() != null || !ding.ignite(w)) throw new IllegalStateException("shrine ding");
            checkDingFront(w,pos.relative(front).below(),ROUND.get(),front,"shrine");
            long before = System.nanoTime();
            ShrineClue.award(w, p, pos, direction -> {
                var knowledge = Handbook.knowledge(p);
                String key = direction >= 8 ? "templeClue" : "mortuaryClue";
                if (direction < 0 || !knowledge.contains(key) || knowledge.contains("pendingShrineClues"))
                    throw new IllegalStateException("no structure clue");
                var clue = BlockPos.of(knowledge.getLong(key));
                if (direction%8 != Shrine.bearing(pos,clue)) throw new IllegalStateException("wrong bearing");
                long elapsed = (System.nanoTime()-before)/1_000_000;
                var court = w.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id(direction>=8 ? "taoist_temple" : "mortuary"));
                var destination = w.getChunkAt(clue).getStartForStructure(court);
                if (destination == null || !destination.isValid()) throw new IllegalStateException("false clue");
                System.out.println("FOLKLORE_SHRINE_NATURAL seed="+w.getSeed()+" bounds="+bounds+" tablet="+pos+" front="+front
                        +" clue="+clue+" bearing="+Shrine.bearing(pos,clue)+" elapsed_ms="+elapsed);
                clueVerified = true;
            });
            base = pos;
            var offset = BlockPos.ZERO.relative(front, 9).relative(front.getClockWise(), 6);
            view(p, .5+offset.getX(), 11.8, .5+offset.getZ(), front.toYRot()+213.7f, 48);
        });
        if (ticks == 13 && !clueVerified) {
            if (++waitTicks > 1200) throw new IllegalStateException("clue timeout");
            ticks--;
            return;
        }
        if (ticks == 174) photo(mc, "shrine.png");
        if (ticks == 175) mc.options.fov().set(88);
        if (ticks == 175) server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            var offset = BlockPos.ZERO.relative(front, 7);
            view(p, .5+offset.getX(), .75, .5+offset.getZ(), front.toYRot()+180, 0);
        });
        if (ticks == 206) photo(mc, "facade.png");
        if (ticks == 207) mc.options.fov().set(62);
        if (ticks == 207) server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            p.serverLevel().setDayTime(12400);
            var offset = BlockPos.ZERO.relative(front, 5);
            view(p, .5+offset.getX(), -.8, .5+offset.getZ(), front.toYRot()+180, 3);
        });
        if (ticks == 246) photo(mc, "tablet.png");
        if (ticks == 250) server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            var w = p.serverLevel();
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().setItem(1, new ItemStack(Fuzhou.COIN.get(),12));
            p.getInventory().setItem(2, new ItemStack(Economy.MANTOU.get(),3));
            p.getInventory().setItem(3, new ItemStack(Economy.RICE_BOWL.get()));
            p.getInventory().setItem(4, new ItemStack(Economy.DUMPLING.get(),4));
            w.getBlockState(base).useWithoutItem(w,p,new net.minecraft.world.phys.BlockHitResult(base.getCenter(),front,base,false));
        });
        if (ticks == 275) {
            var screen = (ShrineScreen)mc.screen;
            screen.mouseClicked(screen.getGuiLeft()+165,screen.getGuiTop()+15,0);
            screen.mouseClicked(screen.getGuiLeft()+158,screen.getGuiTop()+120,0);
        }
        if (ticks == 295) {
            var screen = (ShrineScreen)mc.screen;
            var m = screen.getMenu();
            if (!m.ready() || m.data.get(ShrineMenu.KNOWN) != 1 || m.data.get(ShrineMenu.CHOICE) != 2) throw new IllegalStateException("shrine sync");
            photo(mc,"offering.png");
            screen.mouseClicked(screen.getGuiLeft()+190,screen.getGuiTop()+197,0);
        }
        if (ticks == 435) {
            var m = (ShrineMenu)mc.player.containerMenu;
            if (m.data.get(ShrineMenu.BALANCE) != 8 || m.data.get(ShrineMenu.LIT) != 0 || !mc.player.hasEffect(Prayer.SHRINE)
                    || mc.player.getInventory().countItem(Items.BOWL) != 1) throw new IllegalStateException("shrine settlement");
            System.out.println("FOLKLORE_SHRINE_OK 12 -> 8, returned bowl, blessing active");
            mc.player.closeContainer();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var w = p.serverLevel();
                p.setGameMode(GameType.SPECTATOR);
                var wall = base.relative(front.getClockWise());
                var ward = HouseWard.POSTED.get().defaultBlockState().setValue(HouseWard.FACE, front);
                w.setBlock(wall.above(),ward,3);
                var offset = BlockPos.ZERO.relative(front, 3).relative(front.getClockWise());
                view(p,.5+offset.getX(),-.25,.5+offset.getZ(),front.toYRot()+193,5);
            });
        }
        if (ticks == 493) photo(mc, "ward.png");
        if (ticks == 500) mc.stop();
    }
    private static void economy(Minecraft mc) throws Exception {
        var server=mc.getSingleplayerServer();
        var uuid=mc.player.getUUID();
        if (++ticks == 12) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            scene(p);
            p.setGameMode(GameType.SURVIVAL);
            var w=p.serverLevel();
            put(w,0,0,7,facing("coin_mint",Direction.SOUTH));
            var mint=(Mint)w.getBlockEntity(base.offset(0,0,7));
            mint.setItem(Mint.COPPER,new ItemStack(Items.COPPER_INGOT,16));
            mint.setItem(Mint.FUEL,new ItemStack(Items.COAL,2));
            mint.setItem(Mint.DIE,new ItemStack(Economy.MOLD.get()));
            put(w,-2,0,7,Blocks.BARREL.defaultBlockState());
            put(w,-2,1,7,block("peach_lantern"));
            put(w,2,0,7,Blocks.ANVIL.defaultBlockState());
            var bag=new ItemStack(Economy.POUCH.get());
            var inside=CoinPouch.read(p,bag);
            inside.setItem(0,new ItemStack(Fuzhou.COIN.get(),64));
            inside.setItem(1,new ItemStack(Fuzhou.COIN.get(),56));
            CuriosApi.getCuriosInventory(p).orElseThrow().setEquippedCurio("belt",0,bag);
            if (CoinPouch.equipped(p).isEmpty()) throw new IllegalStateException("belt slot missing");
            p.getInventory().setItem(2,new ItemStack(Economy.MANTOU.get(),2));
            p.getInventory().setItem(4,new ItemStack(Economy.POUCH.get()));
            p.getInventory().setItem(6,new ItemStack(Rites.BELL.get()));
            view(p,1.36,0,9.76,159,21);
        });
        if (ticks==103) photo(mc,"mint.png");
        if (ticks==128) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            var w=p.serverLevel(); var pos=base.offset(0,0,7);
            w.getBlockState(pos).useWithoutItem(w,p,new net.minecraft.world.phys.BlockHitResult(pos.getCenter(),Direction.UP,pos,false));
        });
        if (ticks==168) {
            var m=(MintMenu)mc.player.containerMenu;
            if (m.progress.get(2)<=0 || m.getSlot(3).getItem().getCount()!=4 || m.getSlot(2).getItem().getDamageValue()!=1)
                throw new IllegalStateException("mint sync");
            photo(mc,"casting.png");
            mc.gameMode.handleInventoryMouseClick(m.containerId,3,0,ClickType.QUICK_MOVE,mc.player);
        }
        if (ticks==179) {
            if (mc.player.getInventory().countItem(Fuzhou.COIN.get())!=4) throw new IllegalStateException("collect");
            mc.player.closeContainer();
        }
        if (ticks==188) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new CoinPouch.Open());
        if (ticks==200) {
            var m=(PouchMenu)mc.player.containerMenu;
            if (m.contents.countItem(Fuzhou.COIN.get())!=120) throw new IllegalStateException("worn balance");
            for (int i=9;i<m.slots.size();i++) if (m.getSlot(i).getItem().is(Fuzhou.COIN.get()))
                mc.gameMode.handleInventoryMouseClick(m.containerId,i,0,ClickType.QUICK_MOVE,mc.player);
        }
        if (ticks==212) {
            var m=(PouchMenu)mc.player.containerMenu;
            if (m.contents.countItem(Fuzhou.COIN.get())!=124) throw new IllegalStateException("pouch transfer");
            photo(mc,"pouch.png"); mc.player.closeContainer();
        }
        if (ticks==223) mc.gameMode.handleInventoryMouseClick(0,40,1,ClickType.PICKUP,mc.player);
        if (ticks==238) {
            var m=(PouchMenu)mc.player.containerMenu;
            if (!m.contents.isEmpty()) throw new IllegalStateException("opened the wrong pouch");
            mc.player.closeContainer();
            System.out.println("FOLKLORE_ECONOMY_OK");
            // Leave the belt visible to the front camera, even with a handbook in slot zero.
            mc.player.getInventory().selected=1;
            server.execute(() -> view(server.getPlayerList().getPlayer(uuid),.5,0,8.9,-12,-9));
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            mc.options.fov().set(36);
        }
        if (ticks>248 && ticks<=271) mc.player.yBodyRot=mc.player.getYRot()+24;
        if (ticks==271) {
            if (!mc.player.getMainHandItem().isEmpty()) throw new IllegalStateException("Belt obscured by held item");
            photo(mc,"belt.png");
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.fov().set(62);
            server.execute(() -> {
                var p=server.getPlayerList().getPlayer(uuid);
                var w=p.serverLevel();var at=base.offset(0,0,7);
                var altar=Rites.PEACH_ALTAR.get().defaultBlockState().setValue(OfferingTable.FACE,Direction.SOUTH);
                w.setBlock(at,altar,3);Rites.PEACH_ALTAR.get().setPlacedBy(w,at,altar,p,ItemStack.EMPTY);
                view(p,.5,0,10.5,180,14);
                p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,owner)->new RitualMenu(id,inv,at),Rites.PEACH_ALTAR.get().getName()));
            });
        }
        if (ticks==290) {
            var screen=(RitualScreen)mc.screen;
            int tabX=11+46*RitualMenu.Rite.PRAYER.ordinal()+22;
            if (!screen.mouseClicked(screen.getGuiLeft()+tabX,screen.getGuiTop()+38,0))
                throw new IllegalStateException("prayer tab did not handle click");
        }
        if (ticks==306) {
            var m=(RitualMenu)mc.player.containerMenu;
            if (!m.ready() || m.rite()!=RitualMenu.Rite.PRAYER || m.data.get(6)!=124)
                throw new IllegalStateException("prayer sync: rite="+m.rite()+" incense="+m.data.get(1)+" balance="+m.data.get(6));
            photo(mc,"prayer.png");
            mc.gameMode.handleInventoryButtonClick(m.containerId,3);
        }
        if (ticks==430) {
            var m=(RitualMenu)mc.player.containerMenu;
            if (m.data.get(6)!=122 || !mc.player.hasEffect(Prayer.PROTECTION)) throw new IllegalStateException("prayer payment");
            System.out.println("FOLKLORE_PRAYER_OK before=124 after=122");
            mc.player.closeContainer(); mc.stop();
        }
    }
    private static void workshop(Minecraft mc) throws Exception {
        var server=mc.getSingleplayerServer();
        var uuid=mc.player.getUUID();
        if (++ticks == 12) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            scene(p);
            var world=p.serverLevel();
            place(world,0,0,7,"talisman_table");
            var dog=Fuzhou.DOG.get().create(world);
            dog.moveTo(base.getX()-1,base.getY(),base.getZ()+7.5,-16,0);
            dog.setNoAi(true); world.addFreshEntity(dog);
            var husk=net.minecraft.world.entity.EntityType.HUSK.create(world);
            husk.moveTo(base.getX()+3,base.getY(),base.getZ()+6.4,18,0);
            world.addFreshEntity(husk); Sealing.bind(husk);
            var qing=Fuzhou.QING.get().create(world);
            qing.moveTo(base.getX()+1.65,base.getY(),base.getZ()+7.9,22,0);
            world.addFreshEntity(qing); Sealing.bind(qing);
            view(p,.5,0,11.75,180,9);
        });
        if (ticks==118) photo(mc,"workshop.png");
        if (ticks==121) server.execute(() -> {
            var p=server.getPlayerList().getPlayer(uuid);
            p.setGameMode(GameType.SURVIVAL);
            var world=p.serverLevel(); var pos=base.offset(0,0,7);
            world.getBlockState(pos).useWithoutItem(world,p,new net.minecraft.world.phys.BlockHitResult(pos.getCenter(),Direction.UP,pos,false));
            var menu=(FuzhouMenu)p.containerMenu;
            menu.inputs.setItem(0,new net.minecraft.world.item.ItemStack(Fuzhou.PAPER.get(),8));
            menu.inputs.setItem(1,new net.minecraft.world.item.ItemStack(Fuzhou.INK.get(),8));
            menu.inputs.setItem(2,new net.minecraft.world.item.ItemStack(Fuzhou.DOG_BLOOD.get(),2));
            menu.inputs.setItem(3,new net.minecraft.world.item.ItemStack(Fuzhou.BRUSH.get()));
        });
        if (ticks==146) {
            var m=(FuzhouMenu)mc.player.containerMenu;
            if (m.limit()!=8) throw new IllegalStateException("recipe sync");
            var screen=(FuzhouScreen)mc.screen;
            int x=screen.getGuiLeft(), y=screen.getGuiTop();
            Trace.SEAL.stream().forEach(i -> {
                int a=x+103+i%Trace.W, b=y+20+i/Trace.W;
                screen.mouseClicked(a,b,0); screen.mouseReleased(a,b,0);
            });
        }
        // Buttons are enabled on the next render after the last stroke.
        if (ticks==152) {
            var screen=(FuzhouScreen)mc.screen;
            int x=screen.getGuiLeft(), y=screen.getGuiTop();
            screen.mouseClicked(x+180,y+63,0); screen.mouseReleased(x+180,y+63,0);
        }
        if (ticks==164) {
            var screen=(FuzhouScreen)mc.screen;
            if (!screen.getMenu().mastered(0)) throw new IllegalStateException("trace submission");
            int x=screen.getGuiLeft(), y=screen.getGuiTop();
            screen.mouseClicked(x+196,y+84,0); screen.mouseReleased(x+196,y+84,0);
        }
        if (ticks==175) {
            var m=(FuzhouMenu)mc.player.containerMenu;
            if (m.getSlot(4).getItem().getCount()!=4) throw new IllegalStateException("preview sync");
            photo(mc,"table.png");
            mc.gameMode.handleInventoryMouseClick(m.containerId,4,0,net.minecraft.world.inventory.ClickType.PICKUP,mc.player);
        }
        if (ticks==189) {
            var m=(FuzhouMenu)mc.player.containerMenu;
            if (m.getCarried().getCount()!=4 || m.limit()!=4 || m.inputs.getItem(3).getDamageValue()!=4) throw new IllegalStateException("output sync");
            System.out.println("FOLKLORE_TABLE_SYNC_OK");
            mc.player.closeContainer();
        }
        if (ticks==202) vazkii.patchouli.api.PatchouliAPI.get().openBookGUI(Handbook.BOOK);
        if (ticks==230) {
            if (mc.screen==null || !mc.screen.getClass().getName().contains("patchouli")) throw new IllegalStateException("handbook");
            photo(mc,"book.png"); mc.stop();
        }
    }
    private static void mortuary(Minecraft mc) throws Exception {
        var server=mc.getSingleplayerServer(); var id=mc.player.getUUID();
        ++ticks;
        if (ticks==15) server.execute(()->{
            var p=server.getPlayerList().getPlayer(id); var w=p.serverLevel();
            p.setGameMode(GameType.SPECTATOR); w.setDayTime(9500);
            if (SURVEY) {
                var registry=w.registryAccess().registryOrThrow(Registries.STRUCTURE);
                var holder=registry.getHolder(id("mortuary")).orElseThrow();
                var result=w.getChunkSource().getGenerator().findNearestMapStructure(w,HolderSet.direct(holder),p.blockPosition(),32,false);
                if (result==null) throw new IllegalStateException("no generated mortuary");
                var chunk=w.getChunkAt(result.getFirst());
                var start=chunk.getStartForStructure(holder.value());
                if (start==null || !start.isValid()) throw new IllegalStateException("no valid structure start");
                var bounds=start.getPieces().getFirst().getBoundingBox();
                int coffins=0,chests=0,dings=0;
                for (var pos:BlockPos.betweenClosed(bounds.minX(),bounds.minY(),bounds.minZ(),bounds.maxX(),bounds.maxY(),bounds.maxZ())) {
                    var block=w.getBlockState(pos);
                    if (block.is(Rites.DARK_ALTAR.get()) && block.getValue(OfferingTable.PART)==1) {
                        var entrance=block.getValue(OfferingTable.FACE);
                        checkDingFront(w,pos.relative(entrance,2),ROUND.get(),entrance,"mortuary");
                        dings++;
                    }
                    if (block.getBlock() instanceof CoffinBlock && block.getBlock()!=CoffinBlock.ROYAL.get() && !block.getValue(CoffinBlock.HEAD)
                            && w.getBlockEntity(pos) instanceof Coffin c && !c.empty()) coffins++;
                    if (block.is(Blocks.CHEST)) chests++;
                }
                if (coffins!=4 || chests!=1 || dings!=1) throw new IllegalStateException("incomplete mortuary "+coffins+" / "+chests+" / "+dings);
                System.out.println("FOLKLORE_NATURAL_OK seed="+w.getSeed()+" at="+bounds+" coffins="+coffins+" chests="+chests);
                base=bounds.getCenter().atY(bounds.minY());
                var rot=start.getPieces().getFirst().getRotation();
                var offset=new BlockPos(-16,0,31).rotate(rot);
                view(p,offset.getX()+.5,20,offset.getZ()+.5,207+rot.ordinal()*90,29);
                return;
            }
            base=new BlockPos(p.getBlockX(),-61,p.getBlockZ());
            var template=w.getStructureManager().get(id("mortuary/pond_rear")).orElseThrow();
            var start=base.offset(-14,0,-10);
            if (!template.placeInWorld(w,start,start,new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(),w.random,2))
                throw new IllegalStateException("mortuary template");
            checkDingFront(w,base.above(2),ROUND.get(),Direction.SOUTH,"pond_rear");
            var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)w.getBlockEntity(base.offset(10,2,10));
            chest.unpackLootTable(p);
            if (!chest.hasAnyOf(java.util.Set.of(Revelation.TOME.get())) || !chest.hasAnyOf(java.util.Set.of(Fuzhou.COIN.get())))
                throw new IllegalStateException("mortuary supplies");
            System.out.println("FOLKLORE_CHEST_OK");
            view(p,17.3,17.4,33,150,29);
        });
        if (SURVEY) {
            if (ticks==270) photo(mc,"natural.png");
            if (ticks==282) mc.stop();
            return;
        }
        if (ticks==138) photo(mc,"mortuary.png");
        if (ticks==142) server.execute(()->{
            var p=server.getPlayerList().getPlayer(id); var w=p.serverLevel();
            w.setDayTime(12600);
            view(p,.5,2.3,14,180,-7);
        });
        if (ticks==218) photo(mc,"hall.png");
        if (ticks==221) server.execute(()->{
            var p=server.getPlayerList().getPlayer(id); var w=p.serverLevel();
            w.setDayTime(5200);
            int x=-3;
            for (var b:java.util.List.of(CoffinBlock.WOOD.get(),CoffinBlock.BLACK.get(),CoffinBlock.RED.get(),CoffinBlock.WARD.get())) {
                var pos=base.offset(x,2,9); var s=b.defaultBlockState().setValue(CoffinBlock.UP,true);
                w.setBlock(pos,s,3); b.setPlacedBy(w,pos,s,p,net.minecraft.world.item.ItemStack.EMPTY);
                var coffin=CoffinTests.nativeBody(w,pos,36000);
                coffin.seal(w.getGameTime());
                if (x==-1) coffin.interact(w,p,net.minecraft.world.InteractionHand.MAIN_HAND);
                x+=2;
            }
            view(p,.5,2.3,14.55,180,10);
        });
        if (ticks==310) {
            var c=(Coffin)mc.level.getBlockEntity(base.offset(-1,2,9));
            if (c==null || c.model()==null || !Sealing.marked(c.model())) throw new IllegalStateException("missing open display");
            photo(mc,"coffins.png");
        }
        if (ticks==315) server.execute(()->{
            var p=server.getPlayerList().getPlayer(id); var w=p.serverLevel();
            w.setDayTime(14500);
            var c=(Coffin)w.getBlockEntity(base.offset(-5,2,2));
            c.interact(w,p,net.minecraft.world.InteractionHand.MAIN_HAND);
            view(p,-2.35,3.8,3.45,132,42);
        });
        if (ticks==393) photo(mc,"resting.png");
        if (ticks==398) server.execute(()->{
            var p=server.getPlayerList().getPlayer(id); var w=p.serverLevel();
            var at=base.offset(-5,2,2); var c=(Coffin)w.getBlockEntity(at);
            p.setGameMode(GameType.SURVIVAL);
            var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
            var bell=new net.minecraft.world.item.ItemStack(Rites.BELL.get());bell.set(Rites.BLESSED.get(),true);
            var paper=new net.minecraft.world.item.ItemStack(Fuzhou.SEAL.get());
            var hit=new net.minecraft.world.phys.BlockHitResult(at.getCenter(),Direction.UP,at,false);
            p.setItemInHand(hand,bell);p.setShiftKeyDown(true);
            p.gameMode.useItemOn(p,w,bell,hand,hit);
            var party=Escort.get(server).parties.get(id);
            if (!c.empty() || party==null || party.members.size()!=1 || bell.getDamageValue()!=1) throw new IllegalStateException("night extraction");
            var target=party.members.firstEntry().getKey();
            p.setShiftKeyDown(false); p.gameMode.useItemOn(p,w,bell,hand,hit);
            if (c.empty() || w.getEntity(target)!=null || Escort.get(server).parties.containsKey(id)) throw new IllegalStateException("night return");
            p.setItemInHand(hand,paper);p.setShiftKeyDown(true);p.gameMode.useItemOn(p,w,paper,hand,hit);
            if (!c.sealed(w.getGameTime()) || !paper.isEmpty() || c.getBlockState().getValue(CoffinBlock.OPEN)) throw new IllegalStateException("night reseal");
            p.setShiftKeyDown(false);p.setGameMode(GameType.SPECTATOR);
            System.out.println("FOLKLORE_NIGHT_RETURN_OK id="+target);
        });
        if (ticks==420) mc.stop();
    }
    private static void escort(Minecraft mc) throws Exception {
        var server=mc.getSingleplayerServer();
        var uuid=mc.player.getUUID();
        if (++ticks==12) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);
            scene(p); var w=p.serverLevel(); w.setDayTime(11550);
            var at=base.offset(0,0,7);
            var state=Rites.PEACH_ALTAR.get().defaultBlockState().setValue(OfferingTable.FACE,Direction.SOUTH);
            w.setBlock(at,state,3); Rites.PEACH_ALTAR.get().setPlacedBy(w,at,state,p,net.minecraft.world.item.ItemStack.EMPTY);
            var tray=(Offerings)w.getBlockEntity(at);
            tray.items.set(0,Fuzhou.SEAL.get().getDefaultInstance()); tray.items.set(1,Rites.BELL.get().getDefaultInstance());
            tray.items.set(2,CINNABAR.get().getDefaultInstance()); tray.sync();
            var side=(Offerings)w.getBlockEntity(at.east()); side.items.set(1,CINNABAR.get().getDefaultInstance()); side.sync();
            for (int x:new int[]{-2,2}) put(w,x,0,7,Rites.CANDLE.get().defaultBlockState().setValue(CandleBlock.LIT,true).setValue(CandleBlock.CANDLES,3));
            view(p,.5,.3,11,180,15);
            p.setGameMode(GameType.CREATIVE);
        });
        if (ticks==115) photo(mc,"altar.png");
        if (ticks==119) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);
            var at=base.offset(0,0,7);
            p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,owner)->new RitualMenu(id,inv,at),Rites.PEACH_ALTAR.get().getName()));
        });
        if (ticks==149) {
            var m=(RitualMenu)mc.player.containerMenu;
            if (!m.ready()) throw new IllegalStateException("altar requirements "+m.data.get(1));
            photo(mc,"ritual.png");
            mc.gameMode.handleInventoryButtonClick(m.containerId,3);
        }
        if (ticks==275) {
            if (!EscortBell.blessed(((Offerings)mc.level.getBlockEntity(base.offset(0,0,7))).items.get(1)))
                throw new IllegalStateException("altar payment");
            mc.player.closeContainer();
            server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid); var world=p.serverLevel();
                var ledger=Escort.get(server);
                for (int i=0;i<3;i++) {
                    var q=Fuzhou.QING.get().create(world);
                    q.moveTo(base.getX()-.85+i*.92,base.getY(),base.getZ()+8.95+i*.88,18,0);
                    world.addFreshEntity(q); Sealing.bind(q);
                    if (!ledger.add(p,q,world.getGameTime())) throw new IllegalStateException("escort recruitment");
                }
                view(p,-2.65,.15,14.4,207,10);
                ledger.command(p,Escort.Order.TOGGLE,world.getGameTime());
            });
        }
        if (ticks==303) {
            server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid);
                var ledger=Escort.get(server);
                var party=ledger.parties.get(uuid);
                var first=p.serverLevel().getEntity(party.members.firstEntry().getKey());
                if (!party.following || first.getZ()<base.getZ()+9.35) throw new IllegalStateException("escort follow");
                ledger.command(p,Escort.Order.TOGGLE,p.level().getGameTime());
                System.out.println("FOLKLORE_ESCORT_OK");
            });
        }
        if (ticks==320) { photo(mc,"escort.png"); mc.stop(); }
    }
}
