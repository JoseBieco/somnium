package dev.somnium.journal;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** O Diário de Sonhos: só abre a tela. O que há nas páginas é do jogador. */
public class JournalItem extends Item {
    /** Preenchido só no cliente: o servidor não conhece telas. */
    public static Runnable screen = () -> {};

    public JournalItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) screen.run();
        else if (player instanceof ServerPlayer reader) Journal.recall(reader);
        player.playSound(SoundEvents.BOOK_PAGE_TURN, 1, 1);
        return InteractionResult.SUCCESS;
    }
}
