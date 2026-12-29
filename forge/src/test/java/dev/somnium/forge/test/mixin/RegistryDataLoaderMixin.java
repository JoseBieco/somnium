package dev.somnium.forge.test.mixin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.somnium.forge.test.ForgeGameTests;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryLoadTask;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RegistryDataLoader.class)
abstract class RegistryDataLoaderMixin {
    /** A última etapa antes de os registros de datapack fecharem. */
    @Inject(method = "lambda$load$2(Ljava/util/List;Ljava/util/Map;Ljava/lang/Void;)Lnet/minecraft/core/RegistryAccess$Frozen;", at = @At("HEAD"))
    @SuppressWarnings("unchecked")
    private static void somnium$tests(List<RegistryLoadTask<?>> tasks, Map<ResourceKey<?>, Exception> errors, Void ignored, CallbackInfoReturnable<RegistryAccess.Frozen> cir) {
        var registries = new HashMap<ResourceKey<?>, WritableRegistry<?>>();
        for (var task : tasks) {
            var registry = ((RegistryLoadTaskAccessor) task).somnium$registry();
            registries.put(registry.key(), registry);
        }
        var instances = (Registry<GameTestInstance>) registries.get(Registries.TEST_INSTANCE);
        if (instances != null) ForgeGameTests.registerInstances(instances, (Registry<TestEnvironmentDefinition<?>>) registries.get(Registries.TEST_ENVIRONMENT));
    }
}
