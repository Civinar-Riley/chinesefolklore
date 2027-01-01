package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Natural worldgen, the real inquiry menu, a timed rite and physical soul guidance. Test-only. */
final class GraveEventPreview {
    private static int ticks,movedAt;private static volatile boolean pending;private static volatile Throwable failure;
    private static GraveSites.Site site;private static BlockPos coffin;private static Direction entrance;
    private static WanderingGhost guided;private static Vec3 ghostStart;private static volatile boolean resolved;
    private static void photo(Minecraft mc,String name) throws Exception {
        try(var shot=Screenshot.takeScreenshot(mc.getMainRenderTarget())) {shot.writeToFile(new File(name));}
        System.out.println("FOLKLORE_GRAVE_PHOTO "+name);
    }
    private static void task(Minecraft mc,java.util.function.Consumer<ServerPlayer> action) {
        pending=true;var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            try {action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));}catch(Throwable e) {failure=e;}finally {pending=false;}
        });
    }
    private static void view(ServerPlayer p,Vec3 eyeBase,Vec3 target) {
        var d=target.subtract(eyeBase.add(0,p.getEyeHeight(),0));
        float yaw=(float)Math.toDegrees(Math.atan2(-d.x,d.z)),pitch=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));
        p.connection.teleport(eyeBase.x,eyeBase.y,eyeBase.z,yaw,pitch);
    }
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();var type=w.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(id("small_cemetery")).orElseThrow();var seen=new java.util.HashSet<BlockPos>();
        for(int i=0;i<36 && site==null;i++) {
            var origin=new BlockPos((i%6-3)*600,80,(i/6-3)*600);
            var found=w.getChunkSource().getGenerator().findNearestMapStructure(w,HolderSet.direct(type),origin,12,false);if(found==null || !seen.add(found.getFirst()))continue;
            var start=w.getChunkAt(found.getFirst()).getStartForStructure(type.value());
            System.out.println("FOLKLORE_GRAVE_CANDIDATE pos="+found.getFirst()+" pieces="+(start==null?0:start.getPieces().size())+" templates="+(start==null?"missing":start.getPieces().stream().map(Object::toString).toList()));
            if(start==null || start.getPieces().size()<2)continue;
            var b=GraveSites.physicalBounds(start);BlockPos candidateCoffin=null;
            for(int x=b.minX()>>4;x<=b.maxX()>>4;x++)for(int z=b.minZ()>>4;z<=b.maxZ()>>4;z++)w.getChunk(x,z);
            BlockPos stone=null;for(var at:BlockPos.betweenClosed(b.minX(),b.minY(),b.minZ(),b.maxX(),b.maxY()+2,b.maxZ())) {
                var state=w.getBlockState(at);if(state.is(Gravestone.STONE.get()))stone=at.immutable();
                if(state.is(CoffinBlock.WOOD.get()) && !state.getValue(CoffinBlock.HEAD) && at.getY()<b.minY()+4)candidateCoffin=at.immutable();
            }
            if(stone!=null && candidateCoffin!=null) {var candidate=GraveSites.get(w).find(w,stone);if(candidate!=null && candidate.chamber) {site=candidate;coffin=candidateCoffin;}}
        }
        if(site==null || coffin==null)throw new IllegalStateException("No naturally assembled crypt with a coffin");
        entrance=w.getBlockState(coffin).getValue(CoffinBlock.FACE).getOpposite();w.setDayTime(10600);w.setWeatherParameters(20000,0,false,false);p.setGameMode(GameType.SPECTATOR);
        var c=site.bounds.getCenter();view(p,new Vec3(c.getX()+15,site.anchor.getY()+10,c.getZ()+17),site.anchor.getCenter());movedAt=w.getServer().getTickCount();
        System.out.println("FOLKLORE_GRAVE_NATURAL_CRYPT key="+site.key+" event="+site.event+" anchor="+site.anchor+" altar="+site.altar+" coffin="+coffin+" pieces=2+");
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Cemetery preview failed",failure);if(pending)return;
        if(++ticks==12) {mc.options.fov().set(63);task(mc,GraveEventPreview::setup);return;}
        if(ticks==150 && (mc.getSingleplayerServer().getTickCount()-movedAt<120 || !mc.levelRenderer.hasRenderedAllSections())) {ticks--;return;}
        switch(ticks) {
            case 155->photo(mc,"grave_natural_crypt.png");
            case 165->task(mc,p->{var w=p.serverLevel();w.setDayTime(13000);view(p,coffin.relative(entrance,3).getBottomCenter().add(0,.1,0),coffin.getCenter().add(0,.35,0));});
            case 245->photo(mc,"grave_burial_chamber.png");
            case 255->task(mc,p->{
                p.setGameMode(GameType.CREATIVE);p.setPos(site.altar.getX()+.5,site.altar.getY(),site.altar.getZ()+1.5);
                var book=GraveSites.get(p.serverLevel());book.investigate(p,site,1);book.investigate(p,site,2);
                GraveSites.price(site).forEach((item,n)->p.getInventory().add(new ItemStack(item,n)));
                GraveMenu.open(p,site,site.altar);
            });
            case 290->{if(!(mc.screen instanceof GraveScreen))throw new IllegalStateException("Inquiry screen did not open");mc.options.hideGui=false;mc.getToasts().clear();}
            case 320->photo(mc,"grave_inquiry.png");
            case 330->{if(!(mc.player.containerMenu instanceof GraveMenu m))throw new IllegalStateException("Inquiry menu missing");mc.gameMode.handleInventoryButtonClick(m.containerId,10+(site.event==2?0:site.variant));}
            case 345->{mc.options.hideGui=true;task(mc,p->view(p,coffin.relative(entrance,3).getBottomCenter().add(0,.1,0),site.altar.getCenter().add(0,1,0)));}
            case 410->photo(mc,"grave_repose_rite.png");
            case 560->task(mc,p->{resolved=site.done && site.route==1;if(!resolved)throw new IllegalStateException("Timed repose rite did not finish");if(p.serverLevel().getBlockState(site.altar).getValue(Gravestone.RESULT)!=1)throw new IllegalStateException("Altar outcome missing");System.out.println("FOLKLORE_GRAVE_REPOSE_OK real_menu_packet=true timed_rite=true saved_outcome=true");});
            case 575->task(mc,p->{
                p.closeContainer();var w=p.serverLevel();w.setDayTime(18000);p.setGameMode(GameType.CREATIVE);
                var a=site.anchor.above(3);for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++) {w.setBlock(a.offset(x,-1,z),Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),2);for(int y=0;y<4;y++)w.setBlock(a.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                p.connection.teleport(a.getX()+.5,a.getY(),a.getZ()+3.5,180,0);p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(GraveRelics.LAMP_ITEM.get()));p.getInventory().add(new ItemStack(INCENSE.get()));
                guided=WanderingGhost.TYPE.get().create(w);guided.moveTo(a.getX()+.5,a.getY(),a.getZ()-.5,0,0);guided.setPersistenceRequired();guided.reveal(2400);w.addFreshEntity(guided);ghostStart=guided.position();
                if(!GraveRelics.LAMP_ITEM.get().interactLivingEntity(p.getOffhandItem(),p,guided,InteractionHand.OFF_HAND).consumesAction())throw new IllegalStateException("Physical offhand guidance failed");
            });
            case 630->task(mc,p->{if(guided.position().distanceTo(ghostStart)<.5 || guided.canAttack(p) || Handbook.knowledge(p).getInt("GraveLampFuel")>=1200)throw new IllegalStateException("Ghost did not follow with fuel use");System.out.println("FOLKLORE_GRAVE_GUIDANCE_OK moved="+guided.position().distanceTo(ghostStart)+" fuel="+Handbook.knowledge(p).getInt("GraveLampFuel"));});
            case 640->{mc.options.hideGui=false;mc.getToasts().clear();}
            case 660->photo(mc,"grave_offhand_guidance.png");
            case 680->{task(mc,p->{GraveRelics.stop(p.getUUID());guided.discard();});}
            case 695->{System.out.println("FOLKLORE_GRAVE_EVENTS_CLIENT_OK natural_worldgen=true actual_menu=true rite=true physical_guidance=true");mc.stop();}
        }
    }
    static void reload(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Cemetery reload failed",failure);if(pending)return;
        switch(++ticks) {
            case 20->task(mc,p->{
                var w=p.serverLevel();var book=GraveSites.get(w);
                site=book.sites.values().stream().filter(s->s.chamber && s.done).findFirst().orElseThrow(()->new IllegalStateException("Resolved natural crypt was not saved"));
                w.getChunkAt(site.altar);
                var known=Handbook.knowledge(p);int fuel=known.getInt("GraveLampFuel");
                if(site.route!=1 || site.clues!=3 || site.coffin==null || w.getBlockState(site.altar).getValue(Gravestone.RESULT)!=1
                        || !known.getCompound("GraveRewards").getBoolean(site.key) || fuel<=0 || fuel>=1200)throw new IllegalStateException("Saved outcome, personal claim or idle fuel was lost");
                int xp=p.totalExperience;var box=new net.minecraft.world.phys.AABB(site.altar).inflate(6);
                int before=w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,box).stream().mapToInt(e->e.getItem().getCount()).sum();
                book.finish(w,site);book.deliver(p);
                int after=w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,box).stream().mapToInt(e->e.getItem().getCount()).sum();
                if(before!=after || xp!=p.totalExperience || xp<30)throw new IllegalStateException("Restart allowed a duplicate reward");
                p.setGameMode(GameType.CREATIVE);p.connection.teleport(site.altar.getX()+.5,site.altar.getY(),site.altar.getZ()+1.5,180,0);
                var menu=new GraveMenu(91,p.getInventory(),site,site.altar);if(menu.clickMenuButton(p,20) || menu.clickMenuButton(p,10))throw new IllegalStateException("Resolved menu restarted the event");
                GraveMenu.open(p,site,site.altar);
                System.out.println("FOLKLORE_GRAVE_RELOAD_OK key="+site.key+" outcome=1 xp="+xp+" saved_fuel="+fuel+" duplicate_rewards=false");
            });
            case 55->{if(!(mc.screen instanceof GraveScreen) || mc.player.containerMenu instanceof GraveMenu m && m.data.get(GraveMenu.DONE)!=1)throw new IllegalStateException("Saved result screen missing");mc.options.hideGui=false;mc.getToasts().clear();mc.gui.getChat().clearMessages(true);}
            case 80->photo(mc,"grave_completed_reload.png");
            case 100->{mc.options.hideGui=true;task(mc,p->{
                p.closeContainer();p.setGameMode(GameType.SPECTATOR);var w=p.serverLevel();w.setDayTime(10500);
                var outward=w.getBlockState(site.coffin).getValue(CoffinBlock.FACE).getOpposite();
                for(int step=0;step<9;step++) {
                    var foot=site.coffin.relative(outward,step+3).above(step+1).getBottomCenter();
                    var body=new net.minecraft.world.phys.AABB(foot.x-.3,foot.y+.01,foot.z-.3,foot.x+.3,foot.y+1.8,foot.z+.3);
                    if(!w.noCollision(body))throw new IllegalStateException("Blocked natural crypt stair at "+foot);
                }
                var mouth=site.coffin.relative(outward,11).above(9).getBottomCenter();
                view(p,site.coffin.relative(outward,6).above(4).getBottomCenter(),mouth.add(0,.4,0));
                System.out.println("FOLKLORE_GRAVE_ENTRANCE_OK clear_stair_positions=9 mouth="+mouth);
            });}
            case 150->photo(mc,"grave_entrance.png");
            case 170->{System.out.println("FOLKLORE_GRAVE_RELOAD_CLIENT_OK actual_process_restart=true stair_passage=true");mc.stop();}
        }
    }
}
