package dev.somnium.forge.test.mixin;

import net.minecraft.gametest.framework.GameTestServer;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** O servidor de GameTest do Forge pula o "servidor iniciando", que num servidor dedicado carrega as traduções dos mods. */
@Mixin(GameTestServer.class)
abstract class GameTestServerMixin {
    @Inject(method = "initServer", at = @At("RETURN"))
    private void somnium$starting(CallbackInfoReturnable<Boolean> cir) {
        ServerLifecycleHooks.handleServerStarting((GameTestServer) (Object) this);
    }
}
