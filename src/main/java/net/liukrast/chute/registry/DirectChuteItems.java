package net.liukrast.chute.registry;

import net.liukrast.chute.DirectChute;
import net.liukrast.chute.content.block.DirectChuteItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class DirectChuteItems {
    private DirectChuteItems() {}

    private static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(DirectChute.CONSTANTS.getModId());

    public static final DeferredItem<BlockItem> DIRECT_CHUTE = REGISTER.register("direct_chute", () -> new DirectChuteItem(DirectChuteBlocks.DIRECT_CHUTE.get(), new Item.Properties()));

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }
}
