package net.liukrast.chute;

import com.simibubi.create.AllCreativeModeTabs;
import net.liukrast.chute.content.CombinedItemHandler;
import net.liukrast.chute.registry.DirectChuteBlockEntityTypes;
import net.liukrast.chute.registry.DirectChuteBlocks;
import net.liukrast.chute.registry.DirectChuteItems;
import net.liukrast.constants.Constants;
import net.liukrast.chute.content.block.DirectChuteBlock;
import net.minecraft.core.Direction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

@Mod("direct_chute")
public class DirectChute {

    public static final Constants CONSTANTS = Constants.of("direct_chute");

    public DirectChute(IEventBus modEventBus, ModContainer container) {

        DirectChuteBlocks.register(modEventBus);
        DirectChuteItems.register(modEventBus);
        DirectChuteBlockEntityTypes.register(modEventBus);

        modEventBus.register(this);
        container.registerConfig(ModConfig.Type.SERVER, DirectChuteConfig.SPEC);
    }

    @SubscribeEvent
    private void buildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == AllCreativeModeTabs.BASE_CREATIVE_TAB.getKey()) event.accept(DirectChuteItems.DIRECT_CHUTE);
    }

    @SubscribeEvent
    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, blockEntity, context) -> {
            if(context != Direction.DOWN) return null;
            List<IItemHandler> handlers = new ArrayList<>();

            var facing = state.getValue(DirectChuteBlock.FACING);
            var shape = state.getValue(DirectChuteBlock.SHAPE);
            if(facing.getAxis().isVertical() || shape == DirectChuteBlock.Shape.INTERSECTION) {
                var cap1 = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.above(), context);
                if(cap1 != null) handlers.add(cap1);
                Direction dir = Direction.NORTH;
                for(int i = 0; i < 4; i++) {
                    dir = dir.getClockWise();
                    var pos1 = pos.relative(dir).above();
                    var state1 = level.getBlockState(pos1);
                    if(state1.is(state.getBlock()) && state1.getValue(DirectChuteBlock.FACING) == dir) {
                        var cap2 = level.getCapability(Capabilities.ItemHandler.BLOCK, pos1, context);
                        if(cap2 != null) handlers.add(cap2);
                    }
                }
            } else if(facing.getAxis().isHorizontal()) {
                var cap1 = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.above().relative(facing), context);
                if(cap1 != null) handlers.add(cap1);
            }
            if(handlers.isEmpty()) return null;
            return new CombinedItemHandler(handlers.toArray(IItemHandler[]::new));
        }, DirectChuteBlocks.DIRECT_CHUTE.get());
    }
}
