package dev.somnium.fabric;

import dev.somnium.SomniumClient;
import dev.somnium.platform.ClientRegistrar;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class SomniumFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SomniumClient.init(new ClientRegistrar() {
            @Override
            public <T extends Entity> void renderer(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
                Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
            }
        });
    }
}
