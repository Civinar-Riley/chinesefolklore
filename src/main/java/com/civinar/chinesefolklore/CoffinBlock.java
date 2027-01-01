package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

@EventBusSubscriber(modid=ID)
public final class CoffinBlock extends Block implements EntityBlock {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty UP=BooleanProperty.create("upright"), HEAD=BooleanProperty.create("head"), OPEN=BlockStateProperties.OPEN;
    static final IntegerProperty PAPER=IntegerProperty.create("seal",0,2);
    static final DeferredBlock<CoffinBlock> WOOD=block("wooden_coffin",()->new CoffinBlock(3));
    static final DeferredBlock<CoffinBlock> BLACK=block("black_coffin",()->new CoffinBlock(7));
    static final DeferredBlock<CoffinBlock> RED=block("vermilion_coffin",()->new CoffinBlock(7));
    static final DeferredBlock<CoffinBlock> WARD=block("warded_coffin",()->new CoffinBlock(0));
    static final DeferredBlock<CoffinBlock> ROYAL=BLOCKS.register("chained_coffin",()->new CoffinBlock(-1));
    static final Supplier<BlockEntityType<Coffin>> TYPE=ENTITIES.register("coffin",()->BlockEntityType.Builder.of(
            Coffin::new,WOOD.get(),BLACK.get(),RED.get(),WARD.get(),ROYAL.get()).build(null));
    static void register() { Coffin.register(); }
    final int days;
    CoffinBlock(int days) {
        super((days<0?Properties.ofFullCopy(Blocks.BEDROCK).noLootTable():Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS))
                .noOcclusion().pushReaction(PushReaction.BLOCK));
        this.days=days;
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH).setValue(UP,false)
                .setValue(HEAD,false).setValue(OPEN,false).setValue(PAPER,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACE,UP,HEAD,OPEN,PAPER); }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState s,Mirror m) { return rotate(s,m.getRotation(s.getValue(FACE))); }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx) {
        int height=days>=0 && s.getValue(OPEN)?10:14;
        if (!s.getValue(UP)) return box(0,0,0,16,height,16);
        return switch(s.getValue(FACE)) {
            case NORTH -> box(0,0,0,16,16,height);
            case EAST -> box(16-height,0,0,16,16,16);
            case SOUTH -> box(0,0,16-height,16,16,16);
            default -> box(0,0,0,height,16,16);
        };
    }
    static Direction axis(BlockState s) { return s.getValue(UP)?Direction.UP:s.getValue(FACE); }
    static BlockPos foot(BlockState s,BlockPos pos) { return s.getValue(HEAD)?pos.relative(axis(s).getOpposite()):pos; }
    static boolean pair(BlockState a,BlockState b) {
        return b.is(a.getBlock()) && a.getValue(FACE)==b.getValue(FACE) && a.getValue(UP)==b.getValue(UP)
                && a.getValue(HEAD)!=b.getValue(HEAD);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var s=defaultBlockState().setValue(FACE,ctx.getHorizontalDirection()).setValue(UP,days<0 || ctx.isSecondaryUseActive()).setValue(PAPER,days<0 ? 1 : 0);
        var w=ctx.getLevel(); var other=ctx.getClickedPos().relative(axis(s));
        if (w.isOutsideBuildHeight(other) || !w.hasChunkAt(other) || !w.getWorldBorder().isWithinBounds(other)
                || !w.getBlockState(other).canBeReplaced() || !w.isUnobstructed(s,other,CollisionContext.empty())
                || ctx.getPlayer()!=null && !w.mayInteract(ctx.getPlayer(),other)) return null;
        return s;
    }
    @Override public void setPlacedBy(Level w,BlockPos pos,BlockState s,LivingEntity who,ItemStack stack) {
        w.setBlock(pos.relative(axis(s)),s.setValue(HEAD,true),UPDATE_ALL);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s) { return s.getValue(HEAD)?null:new Coffin(pos,s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level w,BlockState s,BlockEntityType<T> type) {
        if (s.getValue(HEAD) || type!=TYPE.get()) return null;
        if (w.isClientSide) return (level,pos,state,entity)->((Coffin)entity).animateLid();
        if (days<0) return null;
        return (level,pos,state,entity)->((Coffin)entity).checkDeadline((ServerLevel)level);
    }
    @Override protected void onRemove(BlockState s,Level w,BlockPos pos,BlockState next,boolean moving) {
        if (next.is(this) && s.getValue(HEAD)==next.getValue(HEAD) && axis(s)==axis(next)) return;
        if (w instanceof ServerLevel world) {
            if (days<0 && !s.getValue(HEAD)) KingTrials.get(world).removeSite(world,pos);
            if (days>=0 && !s.getValue(HEAD) && w.getBlockEntity(pos) instanceof Coffin c) c.broken(world);
            var other=pos.relative(s.getValue(HEAD)?axis(s).getOpposite():axis(s));
            if (pair(s,w.getBlockState(other))) w.removeBlock(other,false);
        }
        super.onRemove(s,w,pos,next,moving);
    }
    // Sneaking normally skips block interaction when either hand holds an item.
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getUseBlock()!=TriState.DEFAULT || event.getUseItem()==TriState.FALSE) return;
        var stack=event.getItemStack();
        if ((stack.is(Fuzhou.SEAL.get()) || stack.is(Rites.BELL.get()) || stack.is(Rites.NAIL.get()))
                && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof CoffinBlock)
            event.setUseBlock(TriState.TRUE);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState s,Level w,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if (days<0) {
            if (w instanceof ServerLevel world) KingRitual.use(world,foot(s,pos),player,hand);
            return ItemInteractionResult.sidedSuccess(w.isClientSide);
        }
        if (!stack.isEmpty() && !stack.is(Fuzhou.SEAL.get()) && !stack.is(Rites.BELL.get()) && !stack.is(Rites.NAIL.get()))
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (stack.isEmpty() && (hand!=InteractionHand.MAIN_HAND || player.getOffhandItem().is(Rites.BELL.get())
                || player.getOffhandItem().is(Rites.NAIL.get()) || player.getOffhandItem().is(Fuzhou.SEAL.get())))
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        var at=foot(s,pos); var head=at.relative(axis(s));
        if (player.isSpectator() || !w.mayInteract(player,at) || !w.mayInteract(player,head)) return ItemInteractionResult.FAIL;
        if (w instanceof ServerLevel world && w.getBlockEntity(at) instanceof Coffin c && pair(c.getBlockState(),w.getBlockState(head)))
            c.interact(world,player,hand);
        return ItemInteractionResult.sidedSuccess(w.isClientSide);
    }
    @Override public boolean isBed(BlockState s,BlockGetter w,BlockPos pos,LivingEntity sleeper) {
        return days>=0 && !s.getValue(UP) && s.getValue(HEAD) && w.getBlockEntity(foot(s,pos)) instanceof Coffin c && c.empty();
    }
    @Override public void setBedOccupied(BlockState s,Level w,BlockPos pos,LivingEntity sleeper,boolean occupied) {
        if (w.getBlockEntity(foot(s,pos)) instanceof Coffin c) c.sleeper=occupied?sleeper:null;
    }
    @Override public Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState s,EntityType<?> type,LevelReader w,BlockPos pos,float yaw) {
        if (!isBed(s,w,pos,null) || !w.dimensionType().bedWorks()) return Optional.empty();
        return BedBlock.findStandUpPosition(type,w,pos,s.getValue(FACE),yaw).map(v->ServerPlayer.RespawnPosAngle.of(v,pos));
    }
}
