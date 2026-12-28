package dev.somnium.mixin.client;

import dev.somnium.client.CrossingOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quem atravessa continua caindo enquanto o outro lado carrega. */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void somnium$keepFalling(GuiGraphicsExtractor graphics, CallbackInfo ci) { if (CrossingOverlay.covers()) ci.cancel(); }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void somnium$fall(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!CrossingOverlay.covers()) return;
        CrossingOverlay.extract(Minecraft.getInstance(), graphics);
        ci.cancel();
    }
}
