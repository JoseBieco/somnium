package dev.somnium.mixin.client;

import dev.somnium.client.WakerOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class HudMixin {
    @Inject(method = "extractCameraOverlays", at = @At("TAIL"))
    private void somnium$waker(GuiGraphicsExtractor graphics, CallbackInfo ci) { WakerOverlay.extract(Minecraft.getInstance(), graphics); }
}
