package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;

/** Final resident portrait, populated from the real temple structure. */
final class TaoistPreview {
    private static int ticks;private static volatile boolean pending;private static volatile Throwable failure;
    private static void setup(Minecraft mc) {
        pending=true;var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            try {
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var w=p.serverLevel();
                var base=new BlockPos((p.getBlockX()&~15)-1,-60,(p.getBlockZ()&~15)-1);
                w.setDayTime(4500);w.setWeatherParameters(20000,0,false,false);p.setGameMode(GameType.SPECTATOR);
                var template=w.getStructureManager().get(id("taoist_temple/courtyard")).orElseThrow();
                if (!template.placeInWorld(w,base,base,new StructurePlaceSettings(),w.random,2))throw new IllegalStateException("temple placement");
                var residents=w.getEntitiesOfClass(Taoist.class,new AABB(base).expandTowards(30,14,34));
                if (residents.size()!=4 || residents.stream().filter(Taoist::elder).count()!=1
                        || residents.stream().anyMatch(n->!n.resident || !n.isPersistenceRequired() || !w.noCollision(n)))
                    throw new IllegalStateException("invalid generated temple residents");
                residents.sort(Comparator.comparing((Taoist n)->!n.elder()));
                for (int i=0;i<residents.size();i++) {
                    var n=residents.get(i);n.setNoAi(true);n.moveTo(base.getX()+12.8+i*1.8,base.getY()+2,base.getZ()+18.5,0,0);
                    n.setYHeadRot(0);n.setYBodyRot(0);
                }
                p.connection.teleport(base.getX()+15.5,base.getY()+2.45,base.getZ()+26,180,4);
                System.out.println("FOLKLORE_TAOIST_TEMPLATE_OK elder=1 young=3 persistent=true collision_free=true");
            } catch(Throwable e) {failure=e;}finally {pending=false;}
        });
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Taoist preview failed",failure);if(pending)return;
        switch(++ticks) {
            case 12->{mc.options.fov().set(55);setup(mc);}
            case 100->{mc.options.hideGui=true;mc.getToasts().clear();}
            case 150->photo(mc,"taoist_residents.png");
            case 175->{System.out.println("FOLKLORE_TAOIST_CLIENT_OK actual_template=true screenshots=1");mc.stop();}
        }
    }
}
