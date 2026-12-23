package dev.somnium.item;

import dev.somnium.registry.SomniumItems;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Uma Elytra que decola e ganha velocidade sozinha, sem foguete. O cliente move ({@code CloudMovement}) e o servidor cobra, os dois pela mesma conta. */
public final class TwilightWings {
    /** Sobe cerca de 8 blocos. */
    public static final double LAUNCH_SPEED = 1.19;
    /** Quanto da descida sobra a quem plana agachado. */
    public static final double SLOW_DESCENT = 0.6;
    public static final int COOLDOWN_TICKS = 200;
    /** Ticks entre duas batidas de asa. */
    public static final int BEAT_TICKS = 40;
    /** Quanto cada batida empurra, e a velocidade que ela não passa: a de um foguete. */
    private static final double BEAT_PUSH = 0.8, BEAT_LIMIT = 1.7;
    private static final int LAUNCH_COST = 4;

    private TwilightWings() {}

    public static boolean isWorn(LivingEntity entity) { return entity.getItemBySlot(EquipmentSlot.CHEST).is(SomniumItems.TWILIGHT_WINGS); }

    /** Se um pulo agachado, do chão, vira impulso agora. */
    public static boolean canLaunch(Player player) {
        ItemStack wings = player.getItemBySlot(EquipmentSlot.CHEST);
        return isWorn(player) && wings.getMaxDamage() - wings.getDamageValue() > LAUNCH_COST && !player.getCooldowns().isOnCooldown(wings) && !player.isInLiquid() && !player.isPassenger();
    }

    /** Se um pulo dado agora, em voo, vira batida. {@code opened} são os ticks de voo que separam a batida do pulo que abriu as asas. */
    public static boolean canBeat(Player player, int opened) {
        return isWorn(player) && player.isFallFlying() && player.getFallFlyingTicks() >= opened;
    }

    /** O movimento depois de uma batida. */
    public static Vec3 beat(Vec3 motion, Vec3 look) {
        Vec3 pushed = motion.add(look.scale(BEAT_PUSH));
        double limit = Math.max(BEAT_LIMIT, motion.length());
        return pushed.length() > limit ? pushed.normalize().scale(limit) : pushed;
    }

    /** O servidor recebeu a tecla de pulo de quem voa: o cliente já ganhou a velocidade. */
    public static void onBeat(ServerPlayer player) {
        player.getItemBySlot(EquipmentSlot.CHEST).hurtAndBreak(1, player, EquipmentSlot.CHEST);
        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 10, 0.9, 0.1, 0.9, 0.05);
        level.playSound(null, player.blockPosition(), SomniumSounds.of("item.twilight_wings.launch"), SoundSource.PLAYERS, 0.5F, 1.25F);
    }

    /** O servidor viu o jogador sair do chão. */
    public static void onJump(ServerPlayer player) {
        if (!player.getLastClientInput().shift() || !canLaunch(player) || !(player.level() instanceof ServerLevel level)) return;
        ItemStack wings = player.getItemBySlot(EquipmentSlot.CHEST);
        player.getCooldowns().addCooldown(wings, COOLDOWN_TICKS);
        wings.hurtAndBreak(LAUNCH_COST, player, EquipmentSlot.CHEST);
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 20, 0.4, 0.1, 0.4, 0.08);
        level.playSound(null, player.blockPosition(), SomniumSounds.of("item.twilight_wings.launch"), SoundSource.PLAYERS, 0.8F, 1);
    }
}
