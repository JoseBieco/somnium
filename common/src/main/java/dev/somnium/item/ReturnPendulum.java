package dev.somnium.item;

import dev.somnium.travel.Rewind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class ReturnPendulum extends Item {
    public ReturnPendulum(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (!Rewind.isActive(player)) Rewind.save(player);
        else if (!Rewind.manual(player, player.getItemInHand(hand))) return InteractionResult.FAIL;
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.SUCCESS;
    }
}
