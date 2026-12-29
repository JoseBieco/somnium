package dev.somnium.forge;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryManager;

@Mod(Somnium.MOD_ID)
public final class SomniumForge {
    public SomniumForge(FMLJavaModLoadingContext context) {
        var bus = context.getModBusGroup();
        var registrar = new ForgeModRegistrar();
        RegisterEvent.getBus(bus).addListener(event -> { if (event.getRegistryKey() == Registries.BLOCK) registerAll(registrar); });
        EntityAttributeCreationEvent.BUS.addListener(event -> registrar.attributes.forEach(a -> a.accept(event)));
        SpawnPlacementRegisterEvent.BUS.addListener(event -> registrar.placements.forEach(p -> p.accept(event)));
        if (FMLEnvironment.dist == Dist.CLIENT) SomniumForgeClient.init(bus);
    }

    /**
     * O Forge abre cada registro só no evento dele, e o registro do mod usa blocos, itens e criaturas uns nos outros.
     * Abre todos, registra de uma vez e devolve cada um como estava.
     */
    private static void registerAll(Registrar registrar) {
        var opened = new ArrayList<ForgeRegistry<?>>();
        for (var key : BuiltInRegistries.REGISTRY.keySet()) {
            ForgeRegistry<?> registry = RegistryManager.ACTIVE.getRegistry(key);
            if (registry == null) continue;
            // isLocked() não conta a trava do registro do jogo; destravar quem já está aberto não faz nada.
            registry.unfreeze();
            if (!key.equals(Registries.BLOCK.identifier())) opened.add(registry);
        }
        Somnium.init(registrar);
        opened.forEach(ForgeRegistry::freeze);
    }

    private static final class ForgeModRegistrar implements Registrar {
        final List<Consumer<EntityAttributeCreationEvent>> attributes = new ArrayList<>();
        final List<Consumer<SpawnPlacementRegisterEvent>> placements = new ArrayList<>();

        @Override
        public <R, T extends R> T register(Registry<R> registry, Identifier id, Supplier<T> factory) {
            return Registry.register(registry, id, factory.get());
        }

        @Override
        public void creativeTab(Identifier id, Supplier<ItemStack> icon) {
            Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + id.getNamespace()))
                .icon(icon)
                .displayItems((parameters, output) -> BuiltInRegistries.ITEM.stream()
                    .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(id.getNamespace())).forEach(output::accept))
                .build());
        }

        @Override
        public <T extends LivingEntity> void attributes(EntityType<T> type, AttributeSupplier.Builder builder) {
            attributes.add(event -> event.put(type, builder.build()));
        }

        @Override
        public <T extends Mob> void spawnPlacement(EntityType<T> type, SpawnPlacementType placement, Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> rule) {
            placements.add(event -> event.register(type, placement, heightmap, rule, SpawnPlacementRegisterEvent.Operation.REPLACE));
        }

        @Override
        public void pointOfInterest(ResourceKey<PoiType> key, Block block) {
            // O Forge liga os estados ao tipo sozinho quando ele é registrado.
            Registry.register(BuiltInRegistries.POINT_OF_INTEREST_TYPE, key.identifier(),
                new PoiType(Set.copyOf(block.getStateDefinition().getPossibleStates()), 0, 1));
        }

        @Override
        public void flammable(Block block, int igniteOdds, int burnOdds) {
            ((FireBlock) Blocks.FIRE).setFlammable(block, igniteOdds, burnOdds);
        }
    }
}
