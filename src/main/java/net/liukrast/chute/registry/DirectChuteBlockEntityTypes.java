package net.liukrast.chute.registry;

import net.liukrast.chute.DirectChute;
import net.liukrast.chute.DirectChuteConfig;
import net.liukrast.chute.content.block.DirectChuteBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class DirectChuteBlockEntityTypes {
    private DirectChuteBlockEntityTypes() {}

    private static final DeferredRegister<BlockEntityType<?>> REGISTER = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, DirectChute.CONSTANTS.getModId());

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DirectChuteBlockEntity>> DIRECT_CHUTE = REGISTER.register(
            "direct_chute",
            () -> BlockEntityType.Builder.of(
                    (pos, state) -> DirectChuteConfig.BLOCK_ENTITY.getAsBoolean() ? new DirectChuteBlockEntity(pos, state) : null,
                    DirectChuteBlocks.DIRECT_CHUTE.get()
            ).build(null)
    );

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }
}
