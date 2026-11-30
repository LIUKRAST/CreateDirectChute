package net.liukrast.chute.content.block;

import net.liukrast.chute.registry.DirectChuteBlockEntityTypes;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.createmod.catnip.lang.Lang;
import net.liukrast.chute.DirectChuteConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.system.NonnullDefault;
import java.util.Map;
import java.util.List;
import java.util.EnumMap;
import java.util.ArrayList;
import net.minecraft.world.level.block.LevelEvent;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;

@NonnullDefault
public class DirectChuteBlock extends BaseEntityBlock implements IWrenchable, ProperWaterloggedBlock {

    public static final MapCodec<DirectChuteBlock> CODEC = simpleCodec(DirectChuteBlock::new);

    public static final DirectionProperty FACING = BlockStateProperties.FACING_HOPPER;
    public static final Property<Shape> SHAPE = EnumProperty.create("shape", Shape.class);


    public DirectChuteBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SHAPE, Shape.NORMAL)
                .setValue(FACING, Direction.DOWN)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if(level.isClientSide) return;
        for(int x = -1; x < 2; x++) {
            for(int y = -1; y < 2; y++) {
                for(int z = -1; z < 2; z++) {
                    BlockPos pos1 = pos.offset(x, y, z);
                    if(level.getBlockState(pos1).is(this)) {
                        level.invalidateCapabilities(pos1);
                    }
                }
            }
        }
        if(!oldState.is(this) || oldState.getValue(FACING) != state.getValue(FACING))
            refreshAround(level, pos);
        reschedule((ServerLevel) level, state, pos);
    }


    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = ProperWaterloggedBlock.withWater(context.getLevel(), super.getStateForPlacement(context), context.getClickedPos());
        if(state == null) return null;
        Direction face = context.getClickedFace();
        if(face.getAxis().isHorizontal() && !context.isSecondaryUseActive()) {
            Level level = context.getLevel();
            BlockPos pos = context.getClickedPos();
            return updateChuteState(state.setValue(FACING, face), level.getBlockState(pos.above()), level, pos);
        }
        return state;
    }


    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if(!stack.is(AllBlocks.ZINC_BLOCK.get().asItem()))
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        Shape shape = state.getValue(SHAPE);
        if(shape == Shape.INTERSECTION || shape == Shape.ENCASED)
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        if(level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        level.setBlockAndUpdate(pos, state.setValue(SHAPE, Shape.ENCASED));
        level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_HIT, SoundSource.BLOCKS, 0.5f, 1.05f);
        return ItemInteractionResult.SUCCESS;
    }


    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if(state.getValue(SHAPE) != Shape.ENCASED)
            return InteractionResult.PASS;
        Level level = context.getLevel();
        if(level.isClientSide)
            return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos();
        level.setBlockAndUpdate(pos, state.setValue(SHAPE, Shape.NORMAL));
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(AllBlocks.ZINC_BLOCK.getDefaultState()));
        return InteractionResult.SUCCESS;
    }


    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if(newState.is(state.getBlock())) return;
        refreshAround(level, pos);
    }

    private void refreshAround(Level level, BlockPos pos) {
        if(level.isClientSide) return;
        List<BlockPos> affected = new ArrayList<>();
        affected.add(pos.below());
        for(Direction direction : Direction.Plane.HORIZONTAL) {
            affected.add(pos.below().relative(direction));
            affected.add(pos.above().relative(direction));
        }
        for(BlockPos target : affected) {
            BlockState current = level.getBlockState(target);
            if(!current.is(this)) continue;
            BlockState updated = updateChuteState(current, level.getBlockState(target.above()), level, target);
            if(updated != current) level.setBlockAndUpdate(target, updated);
        }
    }

    public BlockState updateChuteState(BlockState state, BlockState above, BlockGetter level, BlockPos pos) {
        if(!state.is(this)) return state;
        Direction facing = state.getValue(FACING);
        boolean vertical = facing == Direction.DOWN;

        if(!vertical && !level.getBlockState(pos.below().relative(facing.getOpposite())).is(this))
            return state.setValue(FACING, Direction.DOWN).setValue(SHAPE, Shape.NORMAL);

        Map<Direction, Boolean> connections = new EnumMap<>(Direction.class);
        int amount = 0;
        for(Direction direction : Direction.Plane.HORIZONTAL) {
            BlockState input = level.getBlockState(pos.above().relative(direction));
            boolean connected = input.is(this) && input.getValue(FACING) == direction;
            connections.put(direction, connected);
            if(connected) amount++;
        }

        Shape shape = state.getValue(SHAPE);
        if(vertical)
            return state.setValue(SHAPE, amount == 0 ? (shape == Shape.INTERSECTION ? Shape.NORMAL : shape) : Shape.INTERSECTION);
        if(amount == 0)
            return state.setValue(SHAPE, Shape.INTERSECTION);
        if(connections.get(Direction.NORTH) && connections.get(Direction.SOUTH))
            return state.setValue(SHAPE, Shape.INTERSECTION);
        if(connections.get(Direction.EAST) && connections.get(Direction.WEST))
            return state.setValue(SHAPE, Shape.INTERSECTION);
        boolean verticalAbove = above.is(this) && above.getValue(FACING) == Direction.DOWN;
        boolean funnelAbove = above.getBlock() instanceof FunnelBlock && FunnelBlock.getFunnelFacing(above) == Direction.DOWN;
        if(amount == 1 && connections.get(facing) && !verticalAbove && !funnelAbove)
            return state.setValue(SHAPE, shape == Shape.ENCASED ? Shape.ENCASED : Shape.NORMAL);
        return state.setValue(SHAPE, Shape.INTERSECTION);
    }


    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        level.invalidateCapabilities(pos);
        if(level.isClientSide) return;
        reschedule((ServerLevel) level, state, pos);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, SHAPE, WATERLOGGED);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        var above = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
        var below = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.below(), Direction.UP);
        reschedule(level, state, pos);
        if(above == null || below == null) return;
        extract(above, below);
    }

    public void extract(IItemHandler above, IItemHandler below) {
        int itemsMoved = 0;

        for (int srcSlot = 0; srcSlot < above.getSlots(); srcSlot++) {
            ItemStack stackInSlot = above.getStackInSlot(srcSlot);
            if (stackInSlot.isEmpty()) continue;
            int remainingToTransfer = getExtractionRate() - itemsMoved;
            if (remainingToTransfer <= 0) break;
            ItemStack simulatedExtract = above.extractItem(srcSlot, remainingToTransfer, true);
            if (simulatedExtract.isEmpty()) continue;
            ItemStack remainingAfterInsert = simulatedExtract.copy();
            for (int dstSlot = 0; dstSlot < below.getSlots(); dstSlot++) {
                remainingAfterInsert = below.insertItem(dstSlot, remainingAfterInsert, true);
                if (remainingAfterInsert.isEmpty()) break;
            }

            int insertedCount = simulatedExtract.getCount() - remainingAfterInsert.getCount();
            if (insertedCount > 0) {
                ItemStack extracted = above.extractItem(srcSlot, insertedCount, false);
                ItemStack remaining = extracted.copy();
                for (int dstSlot = 0; dstSlot < below.getSlots(); dstSlot++) {
                    remaining = below.insertItem(dstSlot, remaining, false);
                    if (remaining.isEmpty()) break;
                }

                itemsMoved += insertedCount;
                if (itemsMoved >= getExtractionRate()) break;
            }
        }
    }

    public void reschedule(ServerLevel level, BlockState state, BlockPos pos) {
        if(level.getBlockEntity(pos) != null) return;
        if(!this.shouldTick(level, state, pos)) return;
        level.scheduleTick(pos, state.getBlock(), DirectChuteConfig.TICK_UPDATE.getAsInt());
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean shouldTick(ServerLevel level, BlockState state, BlockPos pos) {
        var dir = state.getValue(FACING);
        if(dir.getAxis().isHorizontal()) return false;
        return !level.getBlockState(pos.below()).is(this);
    }

    public int getExtractionRate() {
        return DirectChuteConfig.EXTRACTION_RATE.getAsInt();
    }

    @Override
    public VoxelShape getShape(BlockState p_220053_1_, BlockGetter p_220053_2_, BlockPos p_220053_3_,
                               CollisionContext p_220053_4_) {
        return DirectChuteShapes.getShape(p_220053_1_);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState p_220071_1_, BlockGetter p_220071_2_, BlockPos p_220071_3_,
                                        CollisionContext p_220071_4_) {
        return DirectChuteShapes.getCollisionShape(p_220071_1_);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        return level.isClientSide ? null : createTickerHelper(blockEntityType, DirectChuteBlockEntityTypes.DIRECT_CHUTE.get(), ($,$1,state1,be) -> be.tick(state1));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if(!DirectChuteConfig.BLOCK_ENTITY.getAsBoolean()) return null;
        return new DirectChuteBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    public enum Shape implements StringRepresentable {
        INTERSECTION, NORMAL, ENCASED;

        @Override
        public String getSerializedName() {
            return Lang.asId(name());
        }
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return fluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        updateWater(level, state, pos);
        BlockState updated = super.updateShape(state, direction, neighborState, level, pos, neighborPos);
        if(direction != Direction.UP) return updated;
        return updateChuteState(updated, neighborState, level, pos);
    }

}
