package dev.somnium.client;

import dev.somnium.enchantment.SomniumEnchantments;
import dev.somnium.item.CloudMantle;
import dev.somnium.item.TwilightWings;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.AABB;

/** Pulo extra e planar do Manto de Nuvem, e Passo de Nuvem. Roda antes da física do jogador local. */
public final class CloudMovement {
    private static final double JUMP_SPEED = 0.46, GLIDE_SPEED = 0.1;
    private static final int STEP_TICKS_PER_LEVEL = 6;

    private static boolean jumped, wasJumping;
    private static int glided, step;
    /** Idade do jogador na última batida de asa. */
    private static int beatAge = -TwilightWings.BEAT_TICKS;

    private CloudMovement() {}

    /** Ticks desde a última batida do jogador local, para a animação das asas. */
    public static float sinceBeat(float age) { return age - beatAge; }

    public static void tick(LocalPlayer player) {
        if (player.tickCount < beatAge) beatAge = -TwilightWings.BEAT_TICKS; // renasceu
        boolean jump = player.input.keyPresses.jump(), pressed = jump && !wasJumping;
        wasJumping = jump;
        if (pressed && !player.getAbilities().flying && player.tickCount - beatAge >= TwilightWings.BEAT_TICKS && TwilightWings.canBeat(player, 4)) {
            beatAge = player.tickCount;
            player.setDeltaMovement(TwilightWings.beat(player.getDeltaMovement(), player.getLookAngle()));
        }
        // O pulo comum, logo a seguir, não baixa uma velocidade maior que a dele.
        if (jump && player.onGround() && player.input.keyPresses.shift() && !player.getAbilities().flying && TwilightWings.canLaunch(player)) {
            var motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, TwilightWings.LAUNCH_SPEED, motion.z);
            step = 0;
            return;
        }
        if (CloudMantle.isSupported(player) || player.getAbilities().flying || player.isFallFlying()) {
            jumped = false;
            glided = 0;
            step = player.onGround() && !jump && isLeavingEdge(player) ? STEP_TICKS_PER_LEVEL * SomniumEnchantments.level(player, EquipmentSlot.FEET, SomniumEnchantments.CLOUD_STEP) : 0;
        }
        if (jump) step = 0;
        if (step > 0) {
            step--;
            setFall(player, 0);
            return;
        }
        if (CloudMantle.isSupported(player) || player.getAbilities().flying || player.isFallFlying() || !CloudMantle.isWorn(player)) return;
        if (pressed && !jumped) {
            jumped = true;
            var motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, Math.max(motion.y, JUMP_SPEED), motion.z);
            for (int i = 0; i < 8; i++) player.level().addParticle(ParticleTypes.CLOUD, player.getRandomX(0.8), player.getY(), player.getRandomZ(0.8), 0, -0.05, 0);
        } else if (jump && player.getDeltaMovement().y < 0 && glided < CloudMantle.GLIDE_TICKS) {
            glided++;
            setFall(player, GLIDE_SPEED);
        }
    }

    private static void setFall(LocalPlayer player, double max) {
        var motion = player.getDeltaMovement();
        if (motion.y < -max) player.setDeltaMovement(motion.x, -max, motion.z);
    }

    /** Sem chão até 1 bloco abaixo: descer um degrau não é sair de uma borda. */
    private static boolean isLeavingEdge(LocalPlayer player) {
        AABB box = player.getBoundingBox();
        return player.level().noCollision(player, box.setMinY(box.minY - 1));
    }
}
