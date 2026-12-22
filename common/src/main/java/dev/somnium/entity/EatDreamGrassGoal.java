package dev.somnium.entity;

import java.util.EnumSet;

import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;

/** O objetivo de comer da ovelha, no mesmo ritmo, para a Grama Onírica: o do jogo só conhece a grama comum. */
public class EatDreamGrassGoal extends Goal {
    private static final int DURATION = 40, BITE = 4;
    private final MistRam ram;
    private int ticks;

    public EatDreamGrassGoal(MistRam ram) {
        this.ram = ram;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private BlockPos grass() { return ram.blockPosition().below(); }

    private boolean onGrass() { return ram.level().getBlockState(grass()).is(SomniumBlocks.DREAM_GRASS_BLOCK); }

    @Override
    public boolean canUse() { return ram.getRandom().nextInt(adjustedTickDelay(ram.isBaby() ? 50 : 1000)) == 0 && onGrass(); }

    @Override
    public boolean canContinueToUse() { return ticks > 0; }

    @Override
    public void start() {
        ticks = adjustedTickDelay(DURATION);
        ram.triggerAnim("action", "eat");
        ram.getNavigation().stop();
    }

    @Override
    public void stop() { ticks = 0; }

    @Override
    public void tick() {
        ticks = Math.max(0, ticks - 1);
        if (ticks != adjustedTickDelay(BITE) || !onGrass()) return;
        ServerLevel level = getServerLevel(ram);
        if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            LevelEvent.playParticlesAndSoundDestroyBlock(ram, level, grass(), SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState());
            level.setBlock(grass(), SomniumBlocks.DREAM_DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        ram.ate();
    }
}
