package dev.somnium.forge;

import dev.somnium.Somnium;
import dev.somnium.SomniumClient;
import dev.somnium.platform.ClientRegistrar;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;

/** Só o cliente carrega esta classe. */
final class SomniumForgeClient {
    private SomniumForgeClient() {}

    static void init(BusGroup bus) {
        RegisterEvent.getBus(bus).addListener(event -> {
            if (!event.getRegistryKey().identifier().equals(BuiltInClientRegistries.ENTITY_RENDERER.key().identifier())) return;
            SomniumClient.init(new ClientRegistrar() {
                @Override
                public <T extends Entity> void renderer(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
                    Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
                }

                @Override
                public <T extends BlockEntity, S extends BlockEntityRenderState> void blockRenderer(BlockEntityType<T> type, BlockEntityRendererProvider<T, S> provider) {
                    Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
                }
            });
        });
    }
}
