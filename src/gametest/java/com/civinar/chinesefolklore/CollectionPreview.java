package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.FirecrackerPreview.require;
import static com.civinar.chinesefolklore.FirecrackerPreview.run;
import static net.minecraft.world.InteractionHand.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.NeoForge;

/** Dedicated model and placement checks, only in the disposable preview world. */
final class CollectionPreview {
    private static BlockPos base;
    private static int ticks, nianId;
    private static final String[] CHARMS={"sealing_talisman","explosive_talisman","revelation_talisman","house_ward",
            "swift_talisman","cleanse_talisman","guard_talisman","thunder_talisman"};
    private static final String[] ARMS={"peach_sword","coin_sword","taoist_whisk","peach_sword","coin_sword","peach_sword"};

    private static BlockPos at(int x,int y,int z) {return base.offset(x,y,z);}
    private static BlockState block(String key) {return BuiltInRegistries.BLOCK.getOptional(id(key)).orElseThrow().defaultBlockState();}
    private static BlockState south(String key) {return block(key).setValue(HORIZONTAL_FACING,Direction.SOUTH);}
    private static ItemStack item(String key) {return new ItemStack(BuiltInRegistries.ITEM.getOptional(id(key)).orElseThrow());}
    private static void put(ServerPlayer p,int x,int y,int z,BlockState state) {
        var w=p.serverLevel();var pos=at(x,y,z);var b=state.getBlock();
        w.setBlock(pos,state,3);
        if(b instanceof OfferingTable || b instanceof Seating || b instanceof CoffinBlock || b instanceof CanopyBed)
            b.setPlacedBy(w,pos,state,p,new ItemStack(b));
        require(w.getBlockState(pos).is(b),"missing display at "+pos+" / "+state);
    }
    private static void camera(ServerPlayer p,double x,double eye,double z,double cx,double cy,double cz) {
        var target=new Vec3(cx-x,cy-eye,cz-z);
        float yaw=(float)Math.toDegrees(Math.atan2(-target.x,target.z));
        float pitch=(float)Math.toDegrees(Math.atan2(-target.y,target.horizontalDistance()));
        p.connection.teleport(base.getX()+.5+x,base.getY()+eye-p.getEyeHeight(),base.getZ()+.5+z,yaw,pitch);
    }
    private static void frame(ServerPlayer p,int x,int y,int z,ItemStack item) {
        var entity=new ItemFrame(p.serverLevel(),at(x,y,z),Direction.SOUTH);
        entity.setItem(item,false);
        require(entity.survives() && p.serverLevel().addFreshEntity(entity),"display failed "+item);
    }

    /** Read the actual baked vertices, independently of placement state or selection shape. */
    private static void inspect(Minecraft mc) {
        int count=0;
        for(var b:List.of(ROUND.get(),SQUARE.get())) {
            for(var s:b.getStateDefinition().getPossibleStates()) {
                var front=s.getValue(IncenseBlock.Ding.FACING);
                int sticks=s.getValue(IncenseBlock.STICKS),lit=s.getValue(IncenseBlock.BURNING);
                boolean ash=s.getValue(IncenseBlock.ASH_LAYER);
                // A newly placed ding is empty. After the last stick burns away it still holds ash.
                if(sticks>b.capacity || lit>sticks || (sticks>0 && !ash))continue;
                var model=mc.getBlockRenderer().getBlockModel(s);
                int near=0,far=0,earLeft=0,earRight=0,embers=0,threads=0;
                boolean hasAsh=false;
                for(var quad:model.getQuads(s,null,RandomSource.create(4),ModelData.EMPTY,null)) {
                    var v=quad.getVertices();double x=0,y=0,z=0;
                    for(int i=0;i<v.length;i+=v.length/4) {
                        x+=Float.intBitsToFloat(v[i]);y+=Float.intBitsToFloat(v[i+1]);z+=Float.intBitsToFloat(v[i+2]);
                    }
                    x=x/4-.5;y/=4;z=z/4-.5;
                    double depth=x*front.getStepX()+z*front.getStepZ();
                    double side=x*front.getStepZ()-z*front.getStepX();
                    if(quad.getDirection()==Direction.DOWN && Math.abs(y)<.0001) {
                        if(depth>.1)near++;
                        if(depth<-.1)far++;
                    }
                    if(quad.getDirection()!=Direction.UP)continue;
                    if(Math.abs(y-1)<.0001 && Math.abs(depth)<.01) {
                        if(side<-.3)earLeft++;
                        if(side>.3)earRight++;
                    }
                    var sprite=quad.getSprite().contents().name();
                    if(sprite.equals(id("block/ash")))hasAsh=true;
                    if(sprite.equals(id("block/incense_thread")))threads++;
                    if(sprite.equals(id("block/incense_ember"))) {
                        require(!quad.hasAmbientOcclusion(),"occluded incense ember "+s);
                        embers++;
                    }
                }
                require(near==2 && far==b.capacity-2 && earLeft==1 && earRight==1 && embers==lit,
                        "incorrect baked ding "+s+" feet="+near+"/"+far+" ears="+earLeft+"/"+earRight+" embers="+embers);
                require(hasAsh==ash && threads==sticks,"incorrect ding contents "+s+" ash="+hasAsh+" sticks="+threads);
                count++;
            }
        }
        require(count==108,"expected 44 round and 64 square ding states, got "+count);
        System.out.println("FOLKLORE_DING_QUADS_OK states="+count+" ears=left_right near_feet=2 tips=matched ash=matched");
        // Check the placed model. The inventory version is a single, uncut assembly.
        int panels=0;
        for(String key:List.of("peach_altar","dark_oak_altar"))for(var front:Direction.Plane.HORIZONTAL) {
            var s=block(key).setValue(OfferingTable.FACE,front).setValue(OfferingTable.PART,1);
            var model=mc.getBlockRenderer().getBlockModel(s);
            var quads=model.getQuads(s,null,RandomSource.create(4),ModelData.EMPTY,null);
            require(quads.stream().filter(q->q.getDirection()==front &&
                    q.getSprite().contents().name().equals(id("block/altar_medallion"))).count()==1,
                    "missing central altar silk "+s);
            panels++;
        }
        System.out.println("FOLKLORE_ALTAR_PANELS_OK fronts="+panels);
    }

    private static void room(ServerPlayer p,int x,int z) {
        var w=p.serverLevel();
        for(int i=-6;i<=5;i++) {
            for(int j=-3;j<=7;j++)w.setBlock(at(x+i,-1,z+j),block(j==4?"polished_bluestone":"bluestone"),3);
            for(int y=0;y<=5;y++) {
                var wall=block(y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y==5?"roof_tiles":"lime_wall");
                if(Math.abs(i)==4)wall=block("vermilion_pillar");
                if(Math.abs(i)==3 && (y==1 || y==2)) {
                    wall=block("dark_oak_meander_lattice").setValue(LatticeBlock.ALONG_X,true);
                    for(int dx=-1;dx<=1;dx++)w.setBlock(at(x+i+dx,y,z-3),Blocks.BIRCH_PLANKS.defaultBlockState(),3);
                }
                w.setBlock(at(x+i,y,z-2),wall,3);
            }
            w.setBlock(at(x+i,4,z-1),block("dark_oak_carved_beam"),3);
            if(Math.abs(i)==3)put(p,x+i,3,z-1,HouseholdLights.RED.get().defaultBlockState());
        }
    }
    private static ItemStack arm(int index) {
        var stack=item(ARMS[index]);
        if(index>=3)stack.set(Rites.BLESSED.get(),true);
        if(index==5)RitualWeapons.strengthen(stack);
        return stack;
    }

    /** Use the normal container renderer so GUI-only textures and blessed overrides are visible. */
    private static List<ItemStack> samples() {
        var stacks=new java.util.ArrayList<ItemStack>();
        stacks.add(item("talisman_paper"));
        for (var name:CHARMS) stacks.add(item(name));
        for (var name:List.of("cinnabar_ore","deepslate_cinnabar_ore","cinnabar_cluster","cinnabar",
                "incense","lit_incense","incense_ash","round_bronze_ding","square_bronze_ding")) stacks.add(item(name));
        for (int index:new int[]{0,3,5,1,4,2}) stacks.add(arm(index));
        for (var name:List.of("coin_mint","bronze_bell","wind_chime",
                "peach_altar","dark_oak_altar","peach_armchair","dark_oak_armchair","stone_lion_set",
                "wooden_coffin","black_coffin","vermilion_coffin","warded_coffin",
                "peach_red_canopy_bed","peach_blue_canopy_bed","peach_plain_canopy_bed",
                "dark_oak_red_canopy_bed","dark_oak_blue_canopy_bed","dark_oak_plain_canopy_bed",
                "firecracker","small_firecrackers","firecracker_string",
                "red_papercut","dragon_papercut","phoenix_papercut","fish_papercut","door_god_qin",
                "door_god_yuchi","nian_lion_mask","nian_head","nian_lantern")) stacks.add(item(name));
        return stacks;
    }

    private static void showSamples(ServerPlayer p) {
        var chest=new SimpleContainer(54);
        var stacks=samples();
        require(stacks.size()==chest.getContainerSize(),"inventory layout");
        for (int i=0;i<stacks.size();i++) chest.setItem(i,stacks.get(i));
        p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
        p.openMenu(new SimpleMenuProvider((id,inv,owner)->ChestMenu.sixRows(id,inv,chest),
                Component.translatable("container.chestDouble")));
    }

    private static int inspectInventory(Minecraft mc) {
        require(mc.screen instanceof ContainerScreen chest && chest.getSlotUnderMouse()==null
                && mc.player.containerMenu instanceof ChestMenu,"sample chest closed or tooltip covering icons");
        var expected=samples();
        int checked=0;
        for(int i=0;i<expected.size();i++) {
            var stack=mc.player.containerMenu.getSlot(i).getItem();
            require(ItemStack.matches(stack,expected.get(i)),"inventory slot "+i+" / "+stack);
            var model=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);
            require(model!=mc.getModelManager().getMissingModel(),"inventory model "+stack);
            boolean painting=stack.is(DoorWards.QIN_ITEM.get()) || stack.is(DoorWards.YUCHI_ITEM.get());
            boolean weapon=stack.getItem() instanceof RitualWeapons.Blade || stack.is(FieldTools.WHISK.get());
            if(!painting && !weapon)continue;
            var key=BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            var suffix=RitualWeapons.tempered(stack)?"_tempered":RitualWeapons.blessed(stack)?"_blessed":"";
            var texture=id("item/"+key+suffix);
            var gui=model.applyTransform(ItemDisplayContext.GUI,new PoseStack(),false);
            var faces=gui.getQuads(null,null,RandomSource.create(4),ModelData.EMPTY,null);
            require(!model.usesBlockLight() && !faces.isEmpty(),"dim or empty icon "+texture);
            for(var face:faces) {
                var sprite=face.getSprite().contents();
                require(sprite.name().equals(texture) && sprite.width()==sprite.height(),"wrong icon "+texture+" / "+sprite);
            }
            if(weapon) {
                var held=model.applyTransform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,new PoseStack(),false);
                require(held!=gui && held.isGui3d(),"weapon lost its held model "+texture);
            }
            checked++;
        }
        require(checked==8,"expected six weapon variants and two door paintings");
        System.out.println("FOLKLORE_ICONS_OK front_lit=8 weapons_3d=6 portraits=2");
        return expected.size();
    }
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-55,p.getBlockZ());
        w.setDayTime(3800);w.setWeatherParameters(20000,0,false,false);
        p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();
        p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.getAbilities().invulnerable=true;p.onUpdateAbilities();
        for(int x:new int[]{-12,0,12})for(int z:new int[]{-12,0,12,24})room(p,x,z);
        // The player places the two dings here through native interaction packets.
        put(p,0,0,-1,south("peach_altar"));
        for(int s:new int[]{-1,1}) {
            put(p,2*s,0,-1,south(s<0?"peach_armchair":"dark_oak_armchair"));
            put(p,s,0,1,block("polished_bluestone"));
        }
        put(p,0,0,1,INCENSE.get().defaultBlockState());
        ((IncenseEntity)w.getBlockEntity(at(0,0,1))).ignite(w);
        p.setItemInHand(MAIN_HAND,new ItemStack(ROUND.get()));
        camera(p,0,2.03,4.25,0,1,1);
        // Two ore grades meet the outcrop, leaving all exposed inclusions visible.
        for(int i=-4;i<=4;i++)for(int y=0;y<3;y++) {
            if(y==2 && Math.abs(i)<2)continue;
            w.setBlock(at(-12+i,y,-1), (i>0?Blocks.DEEPSLATE:Blocks.STONE).defaultBlockState(),3);
        }
        for(int i=-2;i<=2;i++) {
            var rock=i<0?Blocks.STONE:Blocks.DEEPSLATE;
            w.setBlock(at(-12+i,0,0),rock.defaultBlockState(),3);
            if(Math.abs(i)==1)put(p,-12+i,1,0,block(i<0?"cinnabar_ore":"deepslate_cinnabar_ore"));
            if(Math.abs(i)<=1)put(p,-12+i,i==0?1:2,0,block("cinnabar_cluster"));
        }
        for(int s:new int[]{-1,1}) {
            put(p,12+s,0,0,block("polished_bluestone"));
            put(p,12+s,1,0,south(s<0?"stone_lion_left":"stone_lion_right"));
            put(p,12+s,3,12,block("peach_carved_beam"));
            put(p,12+s,2,12,south(s<0?"bronze_bell":"wind_chime").setValue(GardenDecor.BEAM,true));
        }
        for(int i=-2;i<=2;i++)put(p,12+i,3,12,block("peach_carved_beam"));
        for(int i=-2;i<=2;i++)put(p,12+i,0,12,block("blue_bricks"));
        put(p,11,1,12,south("coin_mint"));put(p,13,1,12,south("coin_mint"));
        var mint=(Mint)w.getBlockEntity(at(13,1,12));
        mint.setItem(Mint.DIE,new ItemStack(Economy.MOLD.get()));
        mint.setItem(Mint.COPPER,new ItemStack(Items.COPPER_INGOT,16));mint.setItem(Mint.FUEL,new ItemStack(Items.COAL,3));
        for(int i=0;i<4;i++) {
            int x=i-2;put(p,x,1,11,south(HouseholdLights.CUTS.get(i)));
            frame(p,x,1,-13,item(CHARMS[i+4]));frame(p,x,2,-13,item(CHARMS[i]));
        }
        put(p,0,0,13,Firecrackers.SINGLE.get().defaultBlockState());
        put(p,-1,0,13,Firecrackers.SMALL.get().defaultBlockState());
        put(p,1,0,13,Firecrackers.STRING.get().defaultBlockState());
        for(int i=0;i<6;i++)frame(p,11+i%3,i/3+1,-13,arm(i));
        for(int i=0;i<3;i++) {
            var name=List.of("peach_red_canopy_bed","dark_oak_blue_canopy_bed","peach_plain_canopy_bed").get(i);
            put(p,-15+i*3,0,14,block(name));
            require(CanopyBed.complete(w,at(-15+i*3,0,14),block(name)),"partial bed "+name);
        }
        for(int i=0;i<5;i++) {
            var key=List.of("wooden_coffin","black_coffin","vermilion_coffin","warded_coffin","chained_coffin").get(i);
            var state=block(key).setValue(CoffinBlock.UP,i>=3).setValue(CoffinBlock.PAPER,i>=3?1:0);
            put(p,-14+i,0,-11,state);
        }
        put(p,-12,0,24,south("dark_oak_altar"));
        for(int s:new int[]{-1,1})put(p,-12+s*2,0,24,south("dark_oak_armchair"));
        for(int i=0;i<3;i++) {
            var state=south(List.of("nian_lion_mask","nian_head","nian_horn_stand").get(i)).setValue(KingHead.WALL,false);
            put(p,11+i,0,24,state);
            put(p,11+i,1,23,state.setValue(KingHead.WALL,true));
        }
        put(p,12,3,24,block("peach_carved_beam"));
        put(p,12,2,24,block("nian_lantern").setValue(PeachLantern.SUPPORT,PeachLantern.Mount.BEAM));
        var beast=Nian.TYPE.get().create(w);beast.setNoAi(true);beast.setPersistenceRequired();
        beast.setPos(at(0,0,24).getBottomCenter());beast.setYRot(0);beast.yBodyRot=beast.yHeadRot=0;
        require(w.addFreshEntity(beast),"Nian spawn");nianId=beast.getId();
    }
    private static void place(Minecraft mc,int x) {
        var support=at(x,0,1);
        require(mc.gameMode.useItemOn(mc.player,MAIN_HAND,new BlockHitResult(support.getBottomCenter().add(0,1,0),Direction.UP,support,false)).consumesAction(),"ding packet");
    }
    private static void light(ServerPlayer p,int x,int capacity) {
        var w=p.serverLevel();var pos=at(x,1,1);
        require(w.getBlockState(pos).getValue(IncenseBlock.Ding.FACING)==Direction.SOUTH,"placement orientation");
        var ding=(IncenseEntity)w.getBlockEntity(pos);ding.addAsh();
        for(int i=0;i<capacity;i++)ding.insert();
        require(ding.ignite(w),"ignition");
    }
    private static void pose(ServerPlayer p,int action) {
        var beast=(Nian)p.serverLevel().getEntity(nianId);var nbt=new CompoundTag();
        beast.addAdditionalSaveData(nbt);nbt.putInt("Action",action);beast.readAdditionalSaveData(nbt);
    }
    private static void checkDings(Minecraft mc) {
        for(int x:new int[]{-1,1}) {
            var s=mc.level.getBlockState(at(x,1,1));
            require(s.getValue(IncenseBlock.Ding.FACING)==Direction.SOUTH && s.getValue(IncenseBlock.BURNING)==(x<0?3:4),"client ding "+s);
        }
    }
    static void tick(Minecraft mc) throws Exception {
        if(FirecrackerPreview.failure!=null)throw new IllegalStateException("Collection preview",FirecrackerPreview.failure);
        if(FirecrackerPreview.pending)return;
        switch(++ticks) {
            case 12->{inspect(mc);mc.options.fov().set(49);run(mc,CollectionPreview::setup);}
            case 80->place(mc,-1);
            case 99->run(mc,p->{light(p,-1,3);p.setItemInHand(MAIN_HAND,new ItemStack(SQUARE.get()));});
            case 120->place(mc,1);
            case 139->run(mc,p->{
                light(p,1,4);p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
                // Creative flight can end on landing. Keep elevated shots at the requested eye height.
                p.setGameMode(GameType.SPECTATOR);camera(p,0,2.16,4.12,0,1.44,1);
            });
            case 185->{checkDings(mc);photo(mc,"collection_ding.png");run(mc,p->camera(p,-12.76,3.16,3.05,-12,1.68,0));}
            case 229->{photo(mc,"collection_ore.png");run(mc,p->camera(p,11.37,2.13,2.89,12,1.45,0));}
            case 268->{photo(mc,"collection_lions.png");run(mc,p->camera(p,11.54,2.58,15.18,12,2.05,12));}
            case 310->{require(mc.level.getBlockState(at(13,1,12)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"cold foundry");photo(mc,"collection_bells.png");run(mc,p->camera(p,-.5,1.67,13.32,-.5,1.5,10.5));}
            case 348->{photo(mc,"collection_papers.png");run(mc,p->camera(p,-.2,1.96,14.45,0,.12,13));}
            case 389->{photo(mc,"collection_crackers.png");run(mc,p->camera(p,-.5,2,-10.25,-.5,2,-13.5));}
            case 425->{photo(mc,"collection_charms.png");run(mc,p->camera(p,12,2,-10.65,12,2,-13.5));}
            case 465->{photo(mc,"collection_arms.png");run(mc,p->camera(p,-11.5,2.62,20.74,-11.5,1.43,13.2));}
            case 505->{photo(mc,"collection_beds.png");run(mc,p->camera(p,-16.41,2.18,17.67,-14.5,1.47,13.04));}
            case 541->{photo(mc,"collection_bed.png");run(mc,p->camera(p,-13.2,3.34,-7.11,-12,.86,-11.43));}
            case 581->{photo(mc,"collection_coffins.png");run(mc,p->camera(p,-13.18,1.84,28.2,-12,.8,24));}
            case 624->{photo(mc,"collection_altar.png");run(mc,p->camera(p,2.98,1.83,27.41,0,1.15,24));}
            case 666->{require(mc.level.getEntity(nianId) instanceof Nian,"Nian not tracked");photo(mc,"collection_nian.png");run(mc,p->{pose(p,5);camera(p,-1.72,1.91,27.6,0,1.12,24);});}
            case 686->{require(((Nian)mc.level.getEntity(nianId)).action()==5,"roar not synced");photo(mc,"collection_roar.png");run(mc,p->camera(p,11.31,1.75,28.2,12,1.55,24));}
            case 726->{
                for(int x=11;x<=13;x++) {
                    require(!mc.level.getBlockState(at(x,0,24)).getValue(KingHead.WALL),"floor trophy has a bracket");
                    require(mc.level.getBlockState(at(x,1,23)).getValue(KingHead.WALL),"wall trophy has no bracket");
                }
                photo(mc,"collection_souvenirs.png");mc.options.hideGui=false;mc.getToasts().clear();
                run(mc,p->{p.setGameMode(GameType.CREATIVE);camera(p,-12,1.65,27.85,-12,1.4,24);p.setItemInHand(MAIN_HAND,arm(0));p.setItemInHand(OFF_HAND,arm(1));});
            }
            case 769->{photo(mc,"collection_hands.png");run(mc,p->{p.setItemInHand(MAIN_HAND,arm(2));p.setItemInHand(OFF_HAND,ItemStack.EMPTY);});}
            case 805->{photo(mc,"collection_whisk.png");mc.options.hideGui=true;mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);run(mc,p->{camera(p,-12,1.65,25.74,-12,2.39,30);p.setItemInHand(OFF_HAND,arm(5));});}
            case 843->{
                photo(mc,"collection_third.png");mc.options.fov().set(35);
                run(mc,p->{
                    p.setItemInHand(MAIN_HAND,item("nian_lion_mask"));p.setItemInHand(OFF_HAND,ItemStack.EMPTY);
                    camera(p,-12,1.63,25.74,-12,1.87,30);
                });
            }
            case 867->{
                require(mc.player.getMainHandItem().is(Nian.MASK.get().asItem()),"mask not in hand");
                mc.gameMode.useItem(mc.player,MAIN_HAND);
            }
            case 905->{
                require(mc.player.getItemBySlot(EquipmentSlot.HEAD).is(Nian.MASK.get().asItem()),"mask not equipped");
                photo(mc,"collection_mask.png");mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                run(mc,p->camera(p,-12,1.63,28.4,-12,1.39,24));
            }
            case 946->{
                photo(mc,"collection_mask_back.png");mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui=false;mc.getToasts().clear();mc.options.guiScale().set(3);mc.resizeDisplay();
                // Headless windows can ignore cursor warps. Let the native screen draw with the pointer off the grid.
                NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Pre event)->{
                    if(event.getScreen() instanceof ContainerScreen chest) {
                        event.setCanceled(true);
                        chest.renderWithTooltip(event.getGuiGraphics(),0,0,event.getPartialTick());
                    }
                });
                run(mc,CollectionPreview::showSamples);
            }
            case 978->{
                int samples=inspectInventory(mc);
                photo(mc,"collection_inventory.png");
                System.out.println("FOLKLORE_COLLECTION_OK ding_packets=2 lit=7 bed_parts=54 charms=8 blades=5 nian=idle+roar mask=equipped trophies=3+3 inventory="+samples);
                mc.stop();
            }
        }
    }
}
