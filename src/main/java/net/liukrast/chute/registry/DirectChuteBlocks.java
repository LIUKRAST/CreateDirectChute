package net.liukrast.chute.registry;

import com.simibubi.create.AllBlocks;
import net.liukrast.chute.DirectChute;
import net.liukrast.chute.content.block.DirectChuteBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class DirectChuteBlocks {
    private DirectChuteBlocks() {}

    private static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(DirectChute.CONSTANTS.getModId());

    public static final DeferredBlock<Block> DIRECT_CHUTE = REGISTER.register("direct_chute", () -> new DirectChuteBlock(BlockBehaviour.Properties.ofFullCopy(AllBlocks.ZINC_BLOCK.get())));

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }
}
