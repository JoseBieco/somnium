package dev.somnium.mixin.client;

import dev.somnium.client.Hush;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BiomeAmbientSoundsHandler.class)
public abstract class BiomeAmbientSoundsHandlerMixin {
    @Shadow @Final private LocalPlayer player;
    @Shadow @Final private Object2ObjectArrayMap<Holder<SoundEvent>, BiomeAmbientSoundsHandler.LoopSoundInstance> loopSounds;
    @Shadow private @Nullable Holder<SoundEvent> previousLoopSound;

    /** O que já toca some aos poucos; esquecer qual era faz o jogo retomá-lo na saída. */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void somnium$hush(CallbackInfo ci) {
        if (!Hush.on(player)) return;
        if (previousLoopSound != null) loopSounds.values().forEach(BiomeAmbientSoundsHandler.LoopSoundInstance::fadeOut);
        previousLoopSound = null;
        loopSounds.values().removeIf(sound -> sound.isStopped());
        ci.cancel();
    }
}
