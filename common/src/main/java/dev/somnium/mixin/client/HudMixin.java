package dev.somnium.mixin.client;

import dev.somnium.client.CrossingOverlay;
import dev.somnium.client.LensOverlay;
import dev.somnium.client.SandOverlay;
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
    private void somnium$waker(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SandOverlay.extract(Minecraft.getInstance(), graphics);
        WakerOverlay.extract(Minecraft.getInstance(), graphics);
        LensOverlay.extract(Minecraft.getInstance(), graphics);
    }

    /** Por cima de tudo, e também com a interface escondida. */
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void somnium$crossing(GuiGraphicsExtractor graphics, CallbackInfo ci) { CrossingOverlay.extract(Minecraft.getInstance(), graphics); }
}
