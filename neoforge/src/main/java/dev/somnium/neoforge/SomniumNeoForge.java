package dev.somnium.neoforge;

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
import net.minecraft.network.codec.ByteBufCodecs;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Somnium.MOD_ID)
public final class SomniumNeoForge {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Somnium.MOD_ID);

    /** Corujas nos ombros. Sem conexão (jogador ainda carregando), o envio quebraria; a entrada no mundo sincroniza tudo. */
    public static final Supplier<AttachmentType<Integer>> OWLS = ATTACHMENTS.register("owls",
        () -> AttachmentType.builder(() -> 0).sync((holder, to) -> to.connection != null, ByteBufCodecs.VAR_INT).build());

    public SomniumNeoForge(IEventBus bus) {
        ATTACHMENTS.register(bus);
        var registrar = new NeoForgeRegistrar();
        // Uma vez só: todos os registros estão abertos ao mesmo tempo, e o BLOCK já vem depois dos atributos.
        bus.addListener(RegisterEvent.class, event -> { if (event.getRegistryKey() == Registries.BLOCK) Somnium.init(registrar); });
        bus.addListener(EntityAttributeCreationEvent.class, event -> registrar.attributes.forEach(a -> a.accept(event)));
        bus.addListener(RegisterSpawnPlacementsEvent.class, event -> registrar.placements.forEach(p -> p.accept(event)));
    }

    private static final class NeoForgeRegistrar implements Registrar {
        final List<Consumer<EntityAttributeCreationEvent>> attributes = new ArrayList<>();
        final List<Consumer<RegisterSpawnPlacementsEvent>> placements = new ArrayList<>();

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
            placements.add(event -> event.register(type, placement, heightmap, rule, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        }

        @Override
        public void pointOfInterest(ResourceKey<PoiType> key, Block block) {
            // O NeoForge liga os estados ao tipo sozinho quando ele é registrado.
            Registry.register(BuiltInRegistries.POINT_OF_INTEREST_TYPE, key.identifier(),
                new PoiType(Set.copyOf(block.getStateDefinition().getPossibleStates()), 0, 1));
        }

        @Override
        public void flammable(Block block, int igniteOdds, int burnOdds) {
            ((FireBlock) Blocks.FIRE).setFlammable(block, igniteOdds, burnOdds);
        }
    }
}
