package dev.somnium.item;

import dev.somnium.boss.bogeyman.ThrownHanger;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** O Cabide do Papão: vai, fere, volta ferindo e cai de novo na mão. */
public class BogeymanHanger extends Item {
    public static final int USES = 250;

    public BogeymanHanger(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer thrower)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand).copy();
        player.setItemInHand(hand, ItemStack.EMPTY);
        ThrownHanger.fling(server, thrower, stack, hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : player.getInventory().getSelectedSlot());
        level.playSound(null, player.blockPosition(), SomniumSounds.of("item.bogeyman_hanger.throw"), player.getSoundSource(), 0.8F, 1);
        return InteractionResult.SUCCESS_SERVER;
    }
}
