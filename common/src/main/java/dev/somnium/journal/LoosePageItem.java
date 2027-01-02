package dev.somnium.journal;

import dev.somnium.registry.SomniumItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Uma página arrancada. O Diário a copia, e ela não se gasta: serve a quem mais estiver junto. */
public class LoosePageItem extends Item {
    public LoosePageItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!Journal.carried(player)) {
            if (player instanceof ServerPlayer reader) reader.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.journal.no_book"));
            return InteractionResult.FAIL;
        }
        // Sem número, a do Criativo vale pela próxima que falta. O cliente a procura sozinho com -1.
        Integer number = player.getItemInHand(hand).get(SomniumItems.LOOSE_PAGE_NUMBER);
        if (level.isClientSide()) JournalItem.screen.accept(number != null ? number : -1);
        else if (player instanceof ServerPlayer reader) Journal.keepLoose(reader, number != null ? number : Journal.missingLoose(reader.getStats()));
        player.playSound(SoundEvents.BOOK_PAGE_TURN, 1, 1);
        return InteractionResult.SUCCESS;
    }
}
