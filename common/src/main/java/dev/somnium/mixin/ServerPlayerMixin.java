package dev.somnium.mixin;

import dev.somnium.travel.DreamTransitions;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    // Em doTick, e não em tick: o contador de sono sobe aqui, e o mundo checa se a noite passa antes do tick seguinte.
    @Inject(method = "doTick", at = @At("TAIL"))
    private void somnium$tickTransitions(CallbackInfo ci) {
        DreamTransitions.tick((ServerPlayer) (Object) this);
    }
}
