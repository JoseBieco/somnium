package dev.somnium.mixin.client;

import java.util.concurrent.CompletableFuture;

import com.mojang.blaze3d.platform.NativeImage;
import dev.somnium.boss.client.WashedSkin;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.core.ClientAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Depois daqui a aparência só existe na placa de vídeo, e O Duplo precisa dos pontos dela para desbotá-la. */
@Mixin(SkinTextureDownloader.class)
abstract class SkinTextureDownloaderMixin {
    @Inject(method = "registerTextureInManager", at = @At("HEAD"))
    private void somnium$keep(ClientAsset.Texture asset, NativeImage image, CallbackInfoReturnable<CompletableFuture<ClientAsset.Texture>> cir) { WashedSkin.keep(asset.texturePath(), image); }
}
