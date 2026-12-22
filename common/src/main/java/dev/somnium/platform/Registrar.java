package dev.somnium.platform;

import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;

/** O que cada loader registra do seu jeito. Vários destes registros são privados no jogo. */
public interface Registrar {
    <R, T extends R> T register(Registry<R> registry, Identifier id, Supplier<T> factory);

    /** Aba do Criativo com todos os itens do mod, na ordem de registro. O título é a chave {@code itemGroup.<namespace>}. */
    void creativeTab(Identifier id, Supplier<ItemStack> icon);

    <T extends LivingEntity> void attributes(EntityType<T> type, AttributeSupplier.Builder attributes);

    <T extends Mob> void spawnPlacement(EntityType<T> type, SpawnPlacementType placement, Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> rule);

    /** Faz o jogo guardar a posição de cada bloco destes, para achá-los sem varrer o mundo. */
    void pointOfInterest(ResourceKey<PoiType> key, Block block);

    void flammable(Block block, int igniteOdds, int burnOdds);
}
