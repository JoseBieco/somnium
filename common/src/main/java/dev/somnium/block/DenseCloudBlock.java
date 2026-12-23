package dev.somnium.block;

import dev.somnium.registry.SomniumTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class DenseCloudBlock extends Block {
    private static final double BRAVE_FALL = 15;

    public DenseCloudBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        entity.causeFallDamage(fallDistance, 0, level.damageSources().fall());
        if (fallDistance > BRAVE_FALL && entity instanceof ServerPlayer player) SomniumTriggers.CLOUD_LANDING.trigger(player);
    }
}
