package dev.somnium.platform;

import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

public interface Registrar {
    <R, T extends R> T register(Registry<R> registry, Identifier id, Supplier<T> factory);
}
