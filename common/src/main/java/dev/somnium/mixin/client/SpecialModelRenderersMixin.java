package dev.somnium.mixin.client;

import com.mojang.serialization.MapCodec;
import dev.somnium.Somnium;
import dev.somnium.client.DoublePlushRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O jogo não tem outro lugar para um item desenhado por código. */
@Mixin(SpecialModelRenderers.class)
public class SpecialModelRenderersMixin {
    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void somnium$addPlush(WritableRegistry<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> registry, CallbackInfo info) { Registry.register(registry, Somnium.id("double_plush"), DoublePlushRenderer.Held.Unbaked.CODEC); }
}
