package dev.somnium.client;

import dev.somnium.registry.SomniumEffects;
import java.util.ArrayDeque;
import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Na Clareira falsa o ambiente se cala, e cada passo volta meio segundo depois, de onde foi dado. */
public final class Hush {
    private static final int LATE = 10;
    private static final Queue<Step> STEPS = new ArrayDeque<>();
    private static int walked;
    private static boolean hushed;

    private record Step(int tick, Vec3 at, BlockSoundSet sound) {}

    private Hush() {}

    public static boolean on(@Nullable LocalPlayer player) { return player != null && player.hasEffect(SomniumEffects.HUSH); }

    public static void tick(LocalPlayer player) {
        int now = (int) player.moveDist;
        boolean stepped = now != walked;
        walked = now;
        boolean begins = on(player) && !hushed;
        hushed = on(player);
        // A música que já tocava não para sozinha; e, ao voltar ao mundo, a contagem dos passos recomeça.
        if (begins) {
            Minecraft.getInstance().getMusicManager().stopPlaying();
            STEPS.clear();
        }
        if (!hushed) {
            STEPS.clear();
            return;
        }
        BlockPos ground = player.getOnPos();
        if (stepped && player.onGround() && !player.isShiftKeyDown() && !player.level().getBlockState(ground).isAir()) STEPS.add(new Step(player.tickCount + LATE, player.position(), player.level().getBlockState(ground).getSounds(player.level())));
        while (!STEPS.isEmpty() && player.tickCount >= STEPS.peek().tick) {
            Step step = STEPS.poll();
            step.sound.stepSound().ifPresent(sound -> player.level().playLocalSound(step.at.x, step.at.y, step.at.z, sound.value(), SoundSource.PLAYERS, step.sound.volume() * 0.12F, step.sound.pitch() * 0.9F, false));
        }
    }
}
