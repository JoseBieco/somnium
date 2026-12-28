package dev.somnium.neoforge;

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
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(value = Somnium.MOD_ID, dist = Dist.CLIENT)
public final class SomniumNeoForgeClient {
    public SomniumNeoForgeClient(IEventBus bus) {
        bus.addListener(RegisterEvent.class, event -> {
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
