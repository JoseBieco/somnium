package dev.somnium.mixin.client;

import dev.somnium.client.CrossingOverlay;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow public abstract Entity entity();
    @Shadow public abstract Vec3 position();
    @Shadow public abstract float xRot();
    @Shadow public abstract float yRot();
    @Shadow protected abstract void setRotation(float yRot, float xRot);
    @Shadow protected abstract void setPosition(Vec3 position);

    /** Quem atravessa se deita: os olhos descem e se voltam para o alto. Quem dorme numa cama comum já está deitado. */
    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void somnium$lieDown(float partial, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        float lying = CrossingOverlay.lying(partial);
        if (lying == 0 || entity() != mc.player || mc.player.isSleeping() || !mc.options.getCameraType().isFirstPerson()) return;
        setRotation(yRot(), Mth.lerp(lying, xRot(), -55));
        setPosition(position().subtract(0, mc.player.getEyeHeight() * 0.55 * lying, 0));
    }
}
