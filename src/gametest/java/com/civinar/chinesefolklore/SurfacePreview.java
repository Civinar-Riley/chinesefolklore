package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.core.Direction.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.neoforged.neoforge.client.model.IQuadTransformer.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Baked-model checks plus a temporary, actual client world spanning a chunk boundary. */
final class SurfacePreview {
    private static int ticks;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static BlockPos origin;
    private static final List<String> STONES=List.of("polished_bluestone","meander_stone_bricks","cloud_stone_bricks");
    private static final BlockPos ZERO=BlockPos.ZERO;
    private static BlockState block(String name) {return JoineryTests.block(name).defaultBlockState();}
    private static void check(boolean result,String message) {if (!result) throw new IllegalStateException(message);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;
        var id=mc.player.getUUID();var server=mc.getSingleplayerServer();
        server.execute(()->{
            try {action.accept(server.getPlayerList().getPlayer(id));}
            catch (Throwable problem) {failure=problem;} finally {pending=false;}
        });
    }
    private static final class Sample implements BlockAndTintGetter {
        final Map<BlockPos,BlockState> cells=new HashMap<>();
        public int getHeight() {return 384;}
        public int getMinBuildHeight() {return -64;}
        public BlockState getBlockState(BlockPos p) {return cells.getOrDefault(p,Blocks.AIR.defaultBlockState());}
        public BlockEntity getBlockEntity(BlockPos p) {return null;}
        public FluidState getFluidState(BlockPos p) {return getBlockState(p).getFluidState();}
        public float getShade(Direction d,boolean shade) {return 1;}
        public int getBlockTint(BlockPos p,ColorResolver color) {return -1;}
        public LevelLightEngine getLightEngine() {return Minecraft.getInstance().level.getLightEngine();}
    }
    private static List<BakedQuad> quads(BlockAndTintGetter level, BlockPos p, Direction face) {
        var s=level.getBlockState(p);var model=Minecraft.getInstance().getBlockRenderer().getBlockModel(s);
        var data=model.getModelData(level,p,s,ModelData.EMPTY);
        return model.getQuads(s,face,RandomSource.create(1),data,null);
    }
    private static int tile(BlockAndTintGetter level,BlockPos p,Direction face,String name) {
        var faces=quads(level,p,face);
        check(faces.size()==1,"expected a single face "+name);
        var q=faces.getFirst();var sprite=q.getSprite();
        if (sprite.contents().name().equals(id("block/"+name))) return 0;
        check(sprite.contents().name().equals(id("block/connected/"+name)),"bad sprite "+sprite);
        int[] v=q.getVertices();float u=0,t=0;
        for(int j=UV0;j<v.length;j+=STRIDE) {
            u+=sprite.getUOffset(Float.intBitsToFloat(v[j])); t+=sprite.getVOffset(Float.intBitsToFloat(v[j+1]));
        }
        return (int)(2*u)+8*(int)(1.5*t);
    }
    private static void checkStone() {
        var sample=new Sample();int checks=0;
        for (String name : STONES) for (Direction face : Direction.values()) {
            Direction up=switch(face){case DOWN->SOUTH;case UP->NORTH;default->UP;};
            Direction right=switch(face){case NORTH->WEST;case WEST->SOUTH;case EAST->NORTH;default->EAST;};
            var ring=new Direction[]{up,right,up.getOpposite(),right.getOpposite()};int index=0;
            for (int bits=0;bits<256;bits++) {
                boolean valid=true;
                for(int i=0;i<4;i++) if((bits&(16<<i))!=0 && ((bits&(1<<i))==0 || (bits&(1<<((i+1)%4)))==0))valid=false;
                if(!valid) continue;
                var s=block(name);sample.cells.clear(); sample.cells.put(ZERO,s);
                for(int i=0;i<4;i++) {
                    if ((bits&(1<<i))!=0) sample.cells.put(ZERO.relative(ring[i]),s);
                    if ((bits&(16<<i))!=0) sample.cells.put(ZERO.relative(ring[i]).relative(ring[(i+1)%4]),s);
                }
                int selected=tile(sample,ZERO,face,name);
                check(selected==index,"border "+name+" "+face+" bits="+bits+" expected="+index+" got="+selected);
                index++;checks++;
            }
            check(index==47,"wrong mask count");
            sample.cells.clear();sample.cells.put(ZERO,block(name));
            sample.cells.put(ZERO.relative(up),block("blue_bricks"));
            sample.cells.put(ZERO.relative(right).relative(up),block(name));
            check(tile(sample,ZERO,face,name)==0,"diagonal-only or mixed join");
            sample.cells.put(ZERO.relative(right),block(name));
            sample.cells.put(ZERO.relative(right).relative(face),Blocks.STONE.defaultBlockState());
            check(tile(sample,ZERO,face,name)==0,"occluded neighbour");
        }
        System.out.println("FOLKLORE_STONE_OK tiles="+checks+" occlusion=18 mixed=18");
    }
    private static void checkWindows() {
        var sample=new Sample();int cases=0;
        for (String wood : WOODS) for (String pattern : List.of("meander","dragon")) for (boolean x : List.of(false,true)) {
            String name=wood+"_"+pattern+"_lattice";
            var s=block(name).setValue(LatticeBlock.ALONG_X,x);
            var other=block(wood+(pattern.equals("meander")?"_dragon_lattice":"_meander_lattice"));
            var sides=new Direction[]{x?WEST:NORTH,x?EAST:SOUTH,DOWN,UP};
            for(int mask=0;mask<16;mask++) {
                sample.cells.clear();sample.cells.put(ZERO,s);
                for (int i=0;i<4;i++) sample.cells.put(ZERO.relative(sides[i]), (mask&(1<<i))!=0 ? s.setValue(LatticeBlock.WATERLOGGED,true) : other);
                var list=quads(sample,ZERO,null);
                int expected=26;
                if ((mask&1)!=0)expected-=3;
                if ((mask&2)!=0)expected-=3;
                if ((mask&4)!=0)expected--;
                if ((mask&8)!=0)expected--;
                check(list.size()==expected,"caps "+name+" mask="+mask+" wanted="+expected+" got="+list.size());
                check(list.stream().filter(q->q.getSprite().contents().name().equals(id("block/"+name))).count()==2,"lost motif "+name);
                cases++;
            }
            sample.cells.clear();sample.cells.put(ZERO,s);sample.cells.put(ZERO.above(),s.cycle(LatticeBlock.ALONG_X));
            check(quads(sample,ZERO,null).size()==26,"different plane joined");
            var corner=s.setValue(LatticeBlock.NORTH,true).setValue(LatticeBlock.EAST,true);sample.cells.put(ZERO,corner);
            var cut=quads(sample,ZERO,null).stream().filter(q->q.getSprite().contents().name().equals(id("block/"+name))).toList();
            check(cut.size()==4,"missing corner motif");
            for (var q:cut) {
                int[] v=q.getVertices();
                for (int i=0;i<4;i++) {
                    float len=0;
                    for (int a=0;a<3;a++) {
                        float diff=Float.intBitsToFloat(v[i*STRIDE+POSITION+a])-Float.intBitsToFloat(v[(i+1)%4*STRIDE+POSITION+a]);
                        len+=diff*diff;
                    }
                    check(Math.abs(Math.sqrt(len)-7/16.)<.00001,"stretched corner");
                }
            }
        }
        System.out.println("FOLKLORE_WINDOWS_OK joined="+cases+" corner=40 crossed=40");
    }
    private static void checkRuns(Minecraft mc) {
        int count=0;
        for (var name : JoineryTests.RUNS) for (var state : JoineryTests.block(name).getStateDefinition().getPossibleStates()) {
            var model=mc.getBlockRenderer().getBlockModel(state);
            int arms=JoinedRun.arms(state);
            for (int i=0;i<4;i++) {
                var side=JoineryTests.SIDES[i];
                var caps=model.getQuads(state,side,mc.level.random,ModelData.EMPTY,null);
                check(caps.isEmpty()==((arms&(1<<i))==0),"cap mismatch "+side+state);
            }
            check(!model.getQuads(state,null,mc.level.random,ModelData.EMPTY,null).isEmpty(),"empty course "+state);
            count++;
        }
        System.out.println("FOLKLORE_RUNS_OK states="+count);
    }
    private static void put(ServerLevel w,int x,int y,int z,String name) {
        w.setBlock(origin.offset(x,y,z),block(name),Block.UPDATE_ALL);
    }
    private static void look(ServerPlayer p,double x,double h,double z, float yaw,float pitch) {
        p.connection.teleport(origin.getX()+x+.5,origin.getY()+h-1.62,origin.getZ()+z+.5,yaw,pitch);
    }
    private static void build(ServerPlayer p) {
        var w=p.serverLevel(); w.setDayTime(3100);
        p.setGameMode(GameType.SPECTATOR);
        origin=new BlockPos((p.getBlockX()&~15)+15,-60,p.getBlockZ());
        for (int x=-10;x<=10;x++) {
            int a=Math.abs(x);
            for(int z=-3;z<=14;z++) put(w,x,-1,z,a<=2?"polished_bluestone":a==3?"meander_stone_bricks":"bluestone");
            for(int y=0;y<=6;y++) {
                put(w,x,y,-2,y==0?"blue_bricks":"lime_wall");
                if (a==3 || a==7) put(w,x,y,0,y==0?"square_base":"vermilion_pillar");
                else if (y==0 || y==1) put(w,x,y,0,y==0?"blue_bricks":"cloud_stone_bricks");
                else if (y<5 && a<7) {
                    var s=block((a<3?"dark_oak":"peach")+(y==3 && a%2==1?"_dragon_lattice":"_meander_lattice"));
                    w.setBlock(origin.offset(x,y,0),s.setValue(LatticeBlock.ALONG_X,true),3);
                } else if(y!=5) put(w,x,y,0,a>7?"aged_lime_wall":"peach_planks");
            }
            for (int z=-2;z<=1;z++) put(w,x,6,z,"roof_tiles");
            for (int j=0;j<4;j++) w.setBlock(origin.offset(x,7+j,1-j),block("sloping_tile").setValue(HORIZONTAL_FACING,SOUTH),3);
            put(w,x,11,-2,"ridge");
            w.setBlock(origin.offset(x,6,2),block("eave_tile").setValue(HORIZONTAL_FACING,SOUTH),3);
            put(w,x,5,1,"vermilion_carved_beam");
            if(a==3 || a==7) {
                put(w,x,5,2,"dark_oak_dougong");
                put(w,x,0,1,"cloud_stone_bricks");
                w.setBlock(origin.offset(x,4,1),HouseholdLights.RED.get().defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.BEAM),3);
            }
        }
        for (int sign : new int[]{-1,1}) {
            for (int z=3;z<=11;z++) put(w,sign*6,0,z,"courtyard_wall");
            for (int x=3;x<=6;x++) put(w,sign*x,0,7,"courtyard_wall");
            for (int x=4;x<=6;x++) put(w,sign*x,0,3,"courtyard_wall");
            for (int y=0;y<5;y++) put(w,sign*8,y,5,"peach_log");
            for (int x=-2;x<=2;x++) for (int z=-2;z<=2;z++) for (int y=3;y<7;y++)
                if (x*x+z*z+(y-5)*(y-5)<8) put(w,sign*8+x,y,5+z,"peach_leaves");
        }
        // A separate stone garden. The centre and right-hand panels exercise re-entrant corners.
        for(int x=-10;x<=10;x++) {
            int a=Math.abs(x);
            for(int z=-24;z<=-10;z++) put(w,x,-1,z,a<3?"polished_bluestone":a==3?"cloud_stone_bricks":"bluestone");
            for(int y=0;y<6;y++) {
                String n=x< -3?"meander_stone_bricks":x>3?"cloud_stone_bricks":"polished_bluestone";
                int dx=x< -3?x+6:x>3?x-6:x;
                boolean pier=a==3 || a==9;
                if(pier) n="dark_oak_pillar";
                else if(y==0) n="blue_bricks";
                else if(y==5) n="dark_oak_carved_beam";
                else if(Math.abs(dx)==2 && y==4 || dx==0 && y==2)n="lime_wall";
                put(w,x,y,-21,n);
                put(w,x,y,-22,"lime_wall");
            }
            put(w,x,6,-21,"wall_cap");
        }
        for (int z=-3;z<=3;z++) for (int y=0;y<3;y++) {
            w.setBlock(origin.offset(14,y,z),block("peach_dragon_lattice").setValue(LatticeBlock.ALONG_X,false),3);
            put(w,15,y,z,"lime_wall");
        }
        for (int x=10;x<14;x++) for (int y=0;y<3;y++) {
            w.setBlock(origin.offset(x,y,-3),block("peach_dragon_lattice").setValue(LatticeBlock.ALONG_X,true),3);
            put(w,x,y,-4,"lime_wall");
        }
        for (int y=0;y<3;y++) put(w,14,y,-4,"lime_wall");
        for (int x=9;x<=15;x++) for(int z=-4;z<=5;z++) put(w,x,-1,z,"polished_bluestone");
        for (int x=10;x<=14;x++) {
            put(w,x,3,-3,"peach_carved_beam");put(w,x,4,-3,"wall_cap");
        }
        for (int z=-2;z<=3;z++) {put(w,14,3,z,"peach_carved_beam");put(w,14,4,z,"wall_cap");}
        // A weathered garden entrance showing brick, plaster, timber, split stone and clay in daylight.
        for (int x=-11;x<=11;x++) {
            int a=Math.abs(x);
            for(int z=18;z<30;z++) put(w,x,-1,z,a<2?"bluestone":a==2?"meander_stone_bricks":"blue_bricks");
            for (int y=0;y<5;y++) {
                String material = a==1 || a==6 ? "peach_pillar" : y<2 ?
                        (x<0 ? "mossy_blue_bricks" : "cracked_blue_bricks") :
                        (x<0?"aged_lime_wall":"rammed_earth");
                if (x==0 && y<2)continue;
                if (x==0) material=y==2 ? "peach_carved_beam":"peach_planks";
                put(w,x,y,19,material);
            }
            put(w,x,5,19,"wall_cap");
        }
        var door=block("peach_door").setValue(HORIZONTAL_FACING,SOUTH);
        w.setBlock(origin.offset(0,0,19),door,2);
        w.setBlock(origin.offset(0,1,19),door.setValue(DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),3);
        for(int x : new int[]{-1,1}) w.setBlock(origin.offset(x,2,20),LANTERN.get().defaultBlockState()
                .setValue(PeachLantern.SUPPORT,PeachLantern.Mount.NORTH),3);
        look(p,0,3.12,10,180,-2);
    }
    // Inspect cut faces, both door hinges, chain slots and the board colour under lettering.
    private static void woodshop(ServerPlayer p) {
        var w = p.serverLevel();
        origin = origin.offset(0, 0, 46);
        for (int x = -10; x <= 11; x++) {
            int a = x < 1 ? -x : x-1;
            for (int z = -3; z <= 10; z++) {
                if (a <= 4 || z < 2) put(w,x,-1,z,a <= 1 ? "polished_bluestone" : "bluestone");
            }
            for (int y = 0; y < 4; y++) {
                put(w,x,y,-3,y == 0 ? "blue_bricks" : "lime_wall");
                if (a > 6 || a == 0 && y < 2) continue;
                if (a == 1 || a == 5) put(w,x,y,0,a == 1 ? "stripped_peach_log" : "peach_log");
                else if (y == 1 && (a == 2 || a == 3)) {
                    var shutter = block("peach_trapdoor").setValue(HORIZONTAL_FACING,SOUTH).setValue(TrapDoorBlock.OPEN,true);
                    w.setBlock(origin.offset(x,y,0),shutter,3);
                } else put(w,x,y,0,"peach_planks");
            }
            if (a > 6) continue;
            put(w,x,3,1,a == 2 ? "peach_wood" : "peach_carved_beam");
            for (int z = -3; z <= 1; z++) put(w,x,4,z,"roof_tiles");
            w.setBlock(origin.offset(x,4,2),block("eave_tile").setValue(HORIZONTAL_FACING,SOUTH),3);
            if (a == 0) {
                var door = block("peach_door").setValue(HORIZONTAL_FACING,SOUTH).setValue(DoorBlock.HINGE,
                    x == 0 ? net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT
                           : net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT);
                w.setBlock(origin.offset(x,0,0),door,2);
                w.setBlock(origin.offset(x,1,0),door.setValue(DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),3);
            }
            if (a == 1) put(w,x,0,1,"peach_slab");
            if (a == 4) w.setBlock(origin.offset(x,2,1),LANTERN.get().defaultBlockState()
                .setValue(PeachLantern.SUPPORT,PeachLantern.Mount.NORTH),3);
        }
        // A stack of rough and peeled timber next to a newly planted sapling.
        for (int x = -4; x <= -2; x++) {
            String type = x == -4 ? "peach_log" : x == -3 ? "stripped_peach_log" : "peach_planks";
            put(w,x,0,3,type);
            if (x < -2) w.setBlock(origin.offset(x,0,4),block(type).setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z),3);
        }
        put(w,-4,1,3,"peach_log");
        w.setBlock(origin.offset(-2,0,4),block("peach_stairs").setValue(HORIZONTAL_FACING,NORTH),3);
        for (int x = 3; x < 6; x++) put(w,x,0,3,"peach_fence");
        w.setBlock(origin.offset(3,-1,4),Blocks.GRASS_BLOCK.defaultBlockState(),3);
        put(w,3,0,4,"peach_sapling");
        for (int x : new int[]{-2,3}) {
            var pos = origin.offset(x,2,1);
            w.setBlock(pos, HANGING.get().defaultBlockState().setValue(CeilingHangingSignBlock.ATTACHED,x<0),3);
            var sign = (net.minecraft.world.level.block.entity.SignBlockEntity)w.getBlockEntity(pos);
            sign.setText(sign.getText(true).setMessage(1,net.minecraft.network.chat.Component.literal(x < 0 ? "桃 木" : "木 作")),true);
        }
        var marker = origin.offset(2,0,3);
        put(w,2,0,3,"peach_sign");
        var sign = (net.minecraft.world.level.block.entity.SignBlockEntity)w.getBlockEntity(marker);
        sign.setText(sign.getText(true).setMessage(1,net.minecraft.network.chat.Component.literal("桃 花 渡")),true);
        for (int z = 1; z <= 8; z++) {
            put(w,-6,0,z,"blue_bricks");
            put(w,-6,1,z,"peach_leaves");
            put(w,-7,1,z,"peach_leaves");
            if (z != 4) put(w,-7,2,z,"peach_leaves");
            if (z <= 3) put(w,-7,3,z,"peach_leaves");
        }
        look(p,.5,2.22,7.70,180,4);
    }
    private static void crossChunk(Minecraft mc, boolean hole) {
        var p=origin.offset(0,-1,4);
        check((p.getX()&15)==15,"test is not on chunk boundary");
        int selected=tile(mc.level,p,UP,STONES.getFirst());
        check(hole ? selected!=46 && selected!=0 : selected==46,"live floor connection "+selected);
        var center=origin.offset(0,3,0);
        check(quads(mc.level,center,null).size()==24,"live mixed frames");
    }
    static void tick(Minecraft mc) throws Exception {
        if (failure!=null) throw new IllegalStateException("surface scene",failure);
        if (pending) return;
        switch(++ticks) {
            case 12 -> {
                checkStone();checkWindows();checkRuns(mc);
                mc.options.fov().set(48);run(mc,SurfacePreview::build);
            }
            case 100 -> {
                crossChunk(mc,false);
                run(mc,p->p.serverLevel().removeBlock(origin.offset(1,-1,4),false));
            }
            case 125 -> {
                crossChunk(mc,true);
                run(mc,p->put(p.serverLevel(),1,-1,4,"polished_bluestone"));
            }
            case 156 -> {
                crossChunk(mc,false);
                System.out.println("FOLKLORE_CHUNK_JOIN_OK removed=1 restored=1");
                photo(mc,"surfaces_hall.png");
            }
            case 159 -> {mc.options.fov().set(39);run(mc,p->look(p,-.62,3.45,3.12,188,0));}
            case 205 -> photo(mc,"surfaces_dragon.png");
            case 210 -> {mc.options.fov().set(46);run(mc,p->look(p,-1.6,3.65,10,208,22));}
            case 258 -> photo(mc,"surfaces_wall.png");
            case 263 -> run(mc,p->look(p,0,3.2,-6.7,180,2));
            case 322 -> photo(mc,"surfaces_stone.png");
            case 327 -> run(mc,p->look(p,11.2,1.77,-.1,224,3));
            case 389 -> {
                var corner=origin.offset(14,1,-3);
                var s=mc.level.getBlockState(corner);
                check(s.getValue(LatticeBlock.SOUTH) && s.getValue(LatticeBlock.WEST) && !s.getValue(LatticeBlock.EAST) && !s.getValue(LatticeBlock.NORTH) && LatticeBlock.panelAxis(s)==null,"not a corner "+s);
                var actual=quads(mc.level,corner,null);
                check(actual.stream().filter(q->q.getSprite().contents().name().equals(id("block/peach_dragon_lattice"))).count()==4,"two corner arms");
                check(actual.size()==70,"corner post "+actual.size());
                System.out.println("FOLKLORE_LIVE_CORNER_OK arms=2 post=1");
                photo(mc,"surfaces_corner.png");
            }
            case 394 -> run(mc,p->look(p,-4,8.3,10,200,10));
            case 447 -> photo(mc,"surfaces_roof.png");
            case 450 -> run(mc,p->look(p,0,2.72,28.4,180,3));
            case 515 -> {
                photo(mc,"surfaces_gate.png");
                mc.options.fov().set(50);run(mc,SurfacePreview::woodshop);
            }
            case 605 -> {
                check(mc.level.getBlockState(origin.offset(2,0,3)).is(SIGN.get()),"missing peach sign");
                for (int x : new int[]{-2,3}) {
                    var pos=origin.offset(x,2,1);
                    check(mc.level.getBlockState(pos).is(HANGING.get()) &&
                            mc.level.getBlockState(pos).getValue(CeilingHangingSignBlock.ATTACHED)==(x<0),"hanging sign variant");
                }
                photo(mc,"peach_shop.png");
            }
            case 610 -> {mc.options.fov().set(40);run(mc,p->look(p,-.15,3.35,7.35,141,29));}
            case 674 -> {
                photo(mc,"peach_stock.png");
                System.out.println("FOLKLORE_SURFACES_CLIENT_OK");mc.stop();
            }
        }
    }
}
