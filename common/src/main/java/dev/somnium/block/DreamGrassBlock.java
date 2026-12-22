package dev.somnium.block;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SpreadingSnowyBlock;

/** O construtor do jogo é protegido; todo o comportamento de espalhar já vem dele. */
public class DreamGrassBlock extends SpreadingSnowyBlock {
    public DreamGrassBlock(Properties properties, ResourceKey<Block> dirt) {
        super(properties, dirt);
    }
}
