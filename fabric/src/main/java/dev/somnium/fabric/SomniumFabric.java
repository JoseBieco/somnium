package dev.somnium.fabric;

import java.util.function.Supplier;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public final class SomniumFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Somnium.init(new Registrar() {
            @Override
            public <R, T extends R> T register(Registry<R> registry, Identifier id, Supplier<T> factory) {
                return Registry.register(registry, id, factory.get());
            }

            @Override
            public void creativeTab(Identifier id, Supplier<ItemStack> icon) {
                Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, FabricCreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + id.getNamespace()))
                    .icon(icon)
                    .displayItems((parameters, output) -> BuiltInRegistries.ITEM.stream()
                        .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(id.getNamespace())).forEach(output::accept))
                    .build());
            }

            @Override
            public void flammable(Block block, int igniteOdds, int burnOdds) {
                FlammableBlockRegistry.getDefaultInstance().add(block, igniteOdds, burnOdds);
            }
        });
    }
}
