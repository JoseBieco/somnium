package dev.somnium.item;

import dev.somnium.registry.SomniumItems;
import dev.somnium.sound.BellEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Um sino que se leva na mão. A recarga vem do componente {@code use_cooldown}. */
public class SpectralHandBellItem extends Item {
    public SpectralHandBellItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SomniumItems.HAND_BELL_RING, SoundSource.PLAYERS, 1, 1);
            BellEffects.ring(server, player.position(), BellEffects.Source.HAND_BELL, player instanceof ServerPlayer ringer ? ringer : null);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResult.SUCCESS;
    }
}
