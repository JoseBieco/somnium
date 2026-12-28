package dev.somnium.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.somnium.client.ShoulderOwls;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ParrotOnShoulderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParrotOnShoulderLayer.class)
abstract class ParrotOnShoulderLayerMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("TAIL"))
    private void somnium$owls(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yaw, float pitch, CallbackInfo ci) {
        ShoulderOwls.submit(((ShoulderOwls.Carrier) state).somnium$owls(), pose, collector, state.isCrouching);
    }
}
