package dev.somnium.mixin;

import dev.somnium.entity.DistortedVex;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void somnium$amethyst(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> result) {
        if ((Object) this == Items.AMETHYST_SHARD && DistortedVex.chime(level, player, player.getItemInHand(hand))) result.setReturnValue(InteractionResult.SUCCESS);
    }
}
