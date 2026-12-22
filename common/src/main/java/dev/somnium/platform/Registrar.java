package dev.somnium.platform;

import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** O que cada loader registra do seu jeito. Vários destes registros são privados no jogo. */
public interface Registrar {
    <R, T extends R> T register(Registry<R> registry, Identifier id, Supplier<T> factory);

    /** Aba do Criativo com todos os itens do mod, na ordem de registro. O título é a chave {@code itemGroup.<namespace>}. */
    void creativeTab(Identifier id, Supplier<ItemStack> icon);

    void flammable(Block block, int igniteOdds, int burnOdds);
}
