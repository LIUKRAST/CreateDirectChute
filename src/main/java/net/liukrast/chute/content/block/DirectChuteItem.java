package net.liukrast.chute.content.block;

import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class DirectChuteItem extends BlockItem {
    public DirectChuteItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Level level = context.getLevel();
        BlockPos placedOnPos = context.getClickedPos().relative(face.getOpposite());
        if(!(level.getBlockState(placedOnPos).getBlock() instanceof DirectChuteBlock) || context.isSecondaryUseActive() || face.getAxis().isVertical())
            return super.place(context);

        BlockPos correctPos = context.getClickedPos().above();
        BlockState existing = level.getBlockState(correctPos);
        if(existing.canBeReplaced())
            return super.place(BlockPlaceContext.at(context, correctPos, face));
        if(!(existing.getBlock() instanceof DirectChuteBlock block) || level.isClientSide)
            return InteractionResult.FAIL;
        if(existing.getValue(DirectChuteBlock.FACING) != Direction.DOWN)
            return InteractionResult.FAIL;
        BlockState diagonal = block.updateChuteState(existing.setValue(DirectChuteBlock.FACING, face), level.getBlockState(correctPos.above()), level, correctPos);
        level.setBlockAndUpdate(correctPos, ProperWaterloggedBlock.withWater(level, diagonal, correctPos));
        return InteractionResult.SUCCESS;
    }
}
