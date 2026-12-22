package dev.somnium.fabric;

import java.util.function.Supplier;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

public final class SomniumFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Somnium.init(new Registrar() {
            @Override
            public <R, T extends R> T register(Registry<R> registry, Identifier id, Supplier<T> factory) {
                return Registry.register(registry, id, factory.get());
            }
        });
    }
}
