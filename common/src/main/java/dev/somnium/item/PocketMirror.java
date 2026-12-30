package dev.somnium.item;

import dev.somnium.entity.Reflection;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Deixa um {@link Reflection} de quem o usa. */
public class PocketMirror extends Item {
    public static final int USES = 32, COOLDOWN_TICKS = 1200, LAST_TICKS = 160;

    public PocketMirror(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer owner)) return InteractionResult.SUCCESS;
        owner.level().addFreshEntity(new Reflection(owner));
        owner.level().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 16, 0.3, 0.6, 0.3, 0.03);
        ItemStack mirror = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(mirror, COOLDOWN_TICKS);
        mirror.hurtAndBreak(1, player, hand);
        level.playSound(null, player.blockPosition(), SomniumSounds.of("item.pocket_mirror.use"), player.getSoundSource(), 1, 1);
        return InteractionResult.SUCCESS_SERVER;
    }
}
