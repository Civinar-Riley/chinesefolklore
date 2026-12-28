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
            place(w,side*2,1,4,side<0 ? "round_bronze_ding" : "square_bronze_ding");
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
            put(w,side*4,2,z+1,block("peach_lantern").setValue(PeachLantern.SUPPORT,Direction.NORTH));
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
                if (x==-6 || x==7) put(w,x,4,-25,block("peach_lantern").setValue(PeachLantern.SUPPORT,Direction.NORTH));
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
            var settings=new LevelSettings("Peach Court",GameType.CREATIVE,false,WORKSHOP || ESCORT || MORTUARY ? Difficulty.NORMAL : Difficulty.PEACEFUL,true,rules,WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("court_"+System.currentTimeMillis(),settings,new WorldOptions(271228L,SHRINE || MORTUARY && SURVEY,false),
                    registries->registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(SHRINE || SURVEY ? WorldPresets.NORMAL : WorldPresets.FLAT).createWorldDimensions(),title);
            return;
        }
        if(!started || mc.level==null || mc.player==null || mc.getSingleplayerServer()==null)return;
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
    private static void photo(Minecraft mc, String path) throws Exception {
        try(var shot=Screenshot.takeScreenshot(mc.getMainRenderTarget())) { shot.writeToFile(new File(path)); }
        System.out.println("FOLKLORE_PREVIEW_OK "+path);
    }
    private static volatile boolean clueVerified;
    private static int waitTicks;
    private static Direction front;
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
            long before = System.nanoTime();
            ShrineClue.award(w, p, pos, direction -> {
                var knowledge = Handbook.knowledge(p);
                if (direction < 0 || !knowledge.contains("mortuaryClue") || knowledge.contains("pendingShrineClues"))
                    throw new IllegalStateException("no mortuary clue");
                var clue = BlockPos.of(knowledge.getLong("mortuaryClue"));
                if (direction != Shrine.bearing(pos,clue)) throw new IllegalStateException("wrong bearing");
                long elapsed = (System.nanoTime()-before)/1_000_000;
                var court = w.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id("mortuary"));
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
            server.execute(() -> view(server.getPlayerList().getPlayer(uuid),.5,0,8.9,-12,-9));
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            mc.options.fov().set(36);
        }
        if (ticks==271) {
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
            screen.mouseClicked(screen.getGuiLeft()+210,screen.getGuiTop()+36,0);
        }
        if (ticks==306) {
            var m=(RitualMenu)mc.player.containerMenu;
            if (!m.ready() || m.rite()!=RitualMenu.Rite.PRAYER || m.data.get(6)!=124) throw new IllegalStateException("prayer sync");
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
                int coffins=0,chests=0;
                for (var pos:BlockPos.betweenClosed(bounds.minX(),bounds.minY(),bounds.minZ(),bounds.maxX(),bounds.maxY(),bounds.maxZ())) {
                    var block=w.getBlockState(pos);
                    if (block.getBlock() instanceof CoffinBlock && block.getBlock()!=CoffinBlock.ROYAL.get() && !block.getValue(CoffinBlock.HEAD)
                            && w.getBlockEntity(pos) instanceof Coffin c && !c.empty()) coffins++;
                    if (block.is(Blocks.CHEST)) chests++;
                }
                if (coffins!=4 || chests!=1) throw new IllegalStateException("incomplete mortuary "+coffins+" / "+chests);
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
