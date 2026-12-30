package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

/** A freestanding bronze gong; only a struck gong schedules a reset. */
final class Gong extends Block {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty RINGING=BooleanProperty.create("ringing");
    static final DeferredBlock<Gong> BLOCK=block("bronze_gong",Gong::new);
    static final Supplier<SoundEvent> SOUND=EscortBell.SOUNDS.register("bronze_gong",()->SoundEvent.createVariableRangeEvent(id("bronze_gong")));
    static void register() {}
    Gong() {super(Properties.of().strength(2.5f).sound(SoundType.COPPER).noOcclusion());registerDefaultState(stateDefinition.any().setValue(FACE,Direction.NORTH).setValue(RINGING,false));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(FACE,RINGING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {return c.getClickedFace()==Direction.UP?defaultBlockState().setValue(FACE,c.getHorizontalDirection().getOpposite()):null;}
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {return w.getBlockState(p.below()).isFaceSturdy(w,p.below(),Direction.UP);}
    @Override protected BlockState updateShape(BlockState s,Direction d,BlockState other,LevelAccessor w,BlockPos p,BlockPos from) {return d==Direction.DOWN && !canSurvive(s,w,p)?Blocks.AIR.defaultBlockState():s;}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {return s.getValue(FACE).getAxis()==Direction.Axis.Z?box(1,0,5,15,16,11):box(5,0,1,11,16,15);}
    @Override protected BlockState rotate(BlockState s,Rotation r) {return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m) {return s.setValue(FACE,m.mirror(s.getValue(FACE)));}
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState s,Level w,BlockPos p,Player who,InteractionHand hand,BlockHitResult hit) {
        if(!stack.is(Items.STICK))return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return ring(w,p,who,hit)?ItemInteractionResult.sidedSuccess(w.isClientSide):ItemInteractionResult.FAIL;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos p,Player who,BlockHitResult hit) {
        if(!who.getMainHandItem().isEmpty())return InteractionResult.PASS;
        return ring(w,p,who,hit)?InteractionResult.sidedSuccess(w.isClientSide):InteractionResult.FAIL;
    }
    static boolean ring(Level w,BlockPos p,Player who,BlockHitResult hit) {
        if(who.isSpectator() || !who.mayBuild() || !w.mayInteract(who,p) || !who.mayUseItemAt(p,hit.getDirection(),who.getMainHandItem()))return false;
        var s=w.getBlockState(p);if(!s.is(BLOCK.get()))return false;
        if(!w.isClientSide && !s.getValue(RINGING)) {
            w.setBlock(p,s.setValue(RINGING,true),UPDATE_CLIENTS);w.scheduleTick(p,BLOCK.get(),10);
            w.playSound(null,p,SOUND.get(),SoundSource.BLOCKS,1.2f,1);
            w.gameEvent(who,GameEvent.BLOCK_ACTIVATE,p);
            SpringFestival.gong((ServerLevel)w,p,who);
        }
        return true;
    }
    @Override protected void tick(BlockState s,ServerLevel w,BlockPos p,RandomSource r) {w.setBlock(p,s.setValue(RINGING,false),UPDATE_CLIENTS);}
}
