package dev.somnium.mixin.client;

import dev.somnium.client.CloudMovement;
import dev.somnium.client.Hush;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;aiStep()V"))
    private void somnium$cloudMovement(CallbackInfo ci) {
        CloudMovement.tick((LocalPlayer) (Object) this);
        Hush.tick((LocalPlayer) (Object) this);
    }
}
