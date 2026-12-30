package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static net.minecraft.core.Direction.*;
import static net.neoforged.neoforge.client.model.IQuadTransformer.*;
import java.util.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.*;

/** World-only joins. Bake once per resource reload, sample neighbours only while building a chunk mesh. */
@EventBusSubscriber(modid=ID, value=Dist.CLIENT)
public final class ConnectedSurfaces {
    private static final Direction[] FACES = Direction.values();
    private static final ModelProperty<Long> JOINS = new ModelProperty<>();
    private static final List<String> STONE = List.of("polished_bluestone", "meander_stone_bricks", "cloud_stone_bricks");

    @SubscribeEvent
    public static void bake(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        for (String name : STONE) {
            var sprite = id("block/connected/" + name);
            var sheet = event.getTextureGetter().apply(new Material(InventoryMenu.BLOCK_ATLAS, sprite));
            if (!sheet.contents().name().equals(sprite)) continue;
            var key = new ModelResourceLocation(id(name), "");
            var base = models.get(key);
            if (base instanceof SimpleBakedModel && base.getParticleIcon().contents().name().equals(id("block/"+name))) {
                models.put(key, new Stone(base, sheet));
            }
        }
        // Multipart models already share geometry across waterlogging and placement flags.
        for (var entry : BLOCKS.getEntries()) if (entry.get() instanceof LatticeBlock pane) {
            var cache = new IdentityHashMap<BakedModel, EnumMap<Axis, Panel>>();
            for (var state : pane.getStateDefinition().getPossibleStates()) {
                Axis axis = LatticeBlock.panelAxis(state);
                if (axis == null) continue;
                var key = BlockModelShaper.stateToModelLocation(state);
                models.computeIfPresent(key, (k, base) -> cache.computeIfAbsent(base, b -> new EnumMap<>(Axis.class))
                        .computeIfAbsent(axis, a -> new Panel(base, state, a)));
            }
        }
    }

    private static ModelData withJoins(ModelData data, long mask) {
        if (mask==0) return data;
        return data==ModelData.EMPTY ? ModelData.of(JOINS, mask) : data.derive().with(JOINS,mask).build();
    }

    private static BakedQuad copy(BakedQuad q, int[] vertices, TextureAtlasSprite sprite) {
        return new BakedQuad(vertices, q.getTintIndex(), q.getDirection(), sprite, q.isShade(), q.hasAmbientOcclusion());
    }

    private static final class Stone extends BakedModelWrapper<BakedModel> {
        // Clockwise in each face's own UV plane, including the reversed underside.
        private final Direction[][] edges = new Direction[6][];
        private final List<List<List<BakedQuad>>> faces = new ArrayList<>(6);

        Stone(BakedModel base, TextureAtlasSprite sheet) {
            super(base);
            var rng = RandomSource.create(0);
            for (var face : FACES) {
                var top = face==UP ? NORTH : face==DOWN ? SOUTH : UP;
                var right = face.getAxis()==Axis.Y ? EAST : face.getCounterClockWise();
                edges[face.ordinal()] = new Direction[]{top, right, top.getOpposite(), right.getOpposite()};
                var source = base.getQuads(null,face,rng,ModelData.EMPTY,null);
                var variants = new ArrayList<List<BakedQuad>>(Collections.nCopies(256, source));
                if (source.size()==1 && source.getFirst().getSprite()==base.getParticleIcon()) {
                    // tools/surfaces.py packs the 47 valid masks in ascending order, eight per row.
                    int tile = 0;
                    for (int mask=0; mask<256; mask++) {
                        if (((mask>>4) & ~corners(mask)) != 0) continue;
                        if (mask!=0) variants.set(mask, List.of(remap(source.getFirst(),sheet,tile)));
                        tile++;
                    }
                }
                faces.add(variants);
            }
        }

        private static int corners(int mask) {
            int sides = mask & 15;
            return sides & ((sides>>1) | (sides<<3));
        }

        private static BakedQuad remap(BakedQuad q, TextureAtlasSprite sheet, int tile) {
            int[] vertices = q.getVertices().clone();
            for (int j=UV0; j<vertices.length; j+=STRIDE) {
                float u = q.getSprite().getUOffset(Float.intBitsToFloat(vertices[j]));
                float v = q.getSprite().getVOffset(Float.intBitsToFloat(vertices[j+1]));
                vertices[j] = Float.floatToRawIntBits(sheet.getU((tile%8+u)/8));
                vertices[j+1] = Float.floatToRawIntBits(sheet.getV((tile/8+v)/6));
            }
            return copy(q,vertices,sheet);
        }

        private static boolean exposed(BlockAndTintGetter level, BlockPos p, BlockState state, Direction face) {
            return level.getBlockState(p).is(state.getBlock()) && Block.shouldRenderFace(state,level,p,face,p.relative(face));
        }

        @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos p, BlockState state, ModelData data) {
            long result = 0;
            for (var face : FACES) {
                if (!Block.shouldRenderFace(state,level,p,face,p.relative(face))) continue;
                var dirs = edges[face.ordinal()];
                int mask=0;
                for (int i=0;i<4;i++) if (exposed(level,p.relative(dirs[i]),state,face)) mask |= 1<<i;
                int possible=corners(mask);
                for (int i=0;i<4;i++) if ((possible & (1<<i))!=0 &&
                        exposed(level,p.relative(dirs[i]).relative(dirs[(i+1)%4]),state,face)) mask |= 16<<i;
                result |= (long)mask << (8*face.ordinal());
            }
            return withJoins(data,result);
        }

        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rng, ModelData data, RenderType layer) {
            Long joins = data.get(JOINS);
            if (joins==null || side==null) return super.getQuads(state,side,rng,data,layer);
            return faces.get(side.ordinal()).get((int)(joins >>> (side.ordinal()*8)) & 255);
        }
    }

    private static final class Panel extends BakedModelWrapper<BakedModel> {
        private final Axis axis;
        private final Direction[] edges;
        private final List<List<BakedQuad>> panels = new ArrayList<>(16);

        Panel(BakedModel base, BlockState state, Axis axis) {
            super(base);
            this.axis = axis;
            edges = axis==Axis.X ? new Direction[]{WEST,EAST,DOWN,UP} : new Direction[]{NORTH,SOUTH,DOWN,UP};
            var src = base.getQuads(state,null,RandomSource.create(0),ModelData.EMPTY,null);
            // The standard model is one double-sided openwork panel plus four solid frame pieces.
            if (src.size()!=26) return;
            for (int mask=0;mask<16;mask++) {
                var list=new ArrayList<BakedQuad>(src.size());
                for (BakedQuad q : src) {
                    var adjusted=rail(q,mask);
                    if (adjusted!=null) list.add(adjusted);
                }
                panels.add(List.copyOf(list));
            }
        }

        private BakedQuad rail(BakedQuad q,int mask) {
            if (mask==0) return q;
            int[] vertices=q.getVertices().clone();
            for (int side=0;side<4;side++) if ((mask & (1<<side))!=0) {
                int coordinate = side>=2 ? 1 : axis==Axis.X ? 0 : 2;
                float edge=side%2==0 ? 0 : 1;
                boolean cap=true;
                for (int j=POSITION+coordinate;j<vertices.length;j+=STRIDE) {
                    float v=Float.intBitsToFloat(vertices[j]);
                    float distance=Math.abs(v-edge);
                    if (distance>1e-5f) cap=false;
                    // Only the rail's inside lip moves. The square dragon medallion keeps all its UVs.
                    if (Math.abs(distance-1/16f)<1e-5f) vertices[j]=Float.floatToRawIntBits((v+edge)*.5f);
                }
                if (cap) return null;
            }
            return copy(q,vertices,q.getSprite());
        }

        @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos p, BlockState state, ModelData data) {
            if (panels.isEmpty()) return super.getModelData(level,p,state,data);
            int mask=0;
            for (int i=0;i<4;i++) {
                var other = level.getBlockState(p.relative(edges[i]));
                if (other.is(state.getBlock()) && LatticeBlock.panelAxis(other)==axis) mask |= 1<<i;
            }
            return withJoins(data,mask);
        }

        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rng, ModelData data, RenderType layer) {
            Long mask=data.get(JOINS);
            if (mask==null || side!=null || panels.isEmpty()) return super.getQuads(state,side,rng,data,layer);
            return panels.get(mask.intValue());
        }
    }
}
