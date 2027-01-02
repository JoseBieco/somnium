package dev.somnium.item;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A Corda do Despertador: zera a recarga dos itens de tempo do mod que o jogador carrega. */
public class WindingKey extends Item {
    public static final int USES = 32, COOLDOWN_TICKS = 2400;
    public static final TagKey<Item> WINDABLE = TagKey.create(Registries.ITEM, Somnium.id("windable"));

    public WindingKey(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer)) return InteractionResult.SUCCESS;
        var cooldowns = player.getCooldowns();
        boolean wound = false;
        for (ItemStack stack : player.getInventory()) {
            if (!stack.is(WINDABLE) || !cooldowns.isOnCooldown(stack)) continue;
            cooldowns.removeCooldown(cooldowns.getCooldownGroup(stack));
            wound = true;
        }
        if (!wound) {
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.winding_key.nothing"));
            return InteractionResult.FAIL;
        }
        ItemStack key = player.getItemInHand(hand);
        cooldowns.addCooldown(key, COOLDOWN_TICKS);
        key.hurtAndBreak(1, player, hand);
        level.playSound(null, player.blockPosition(), SomniumSounds.of("item.winding_key.use"), player.getSoundSource(), 1, 1);
        return InteractionResult.SUCCESS_SERVER;
    }
}
