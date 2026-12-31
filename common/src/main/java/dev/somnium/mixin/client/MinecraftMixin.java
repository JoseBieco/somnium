package dev.somnium.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.somnium.client.BossMusic;
import dev.somnium.client.CrossingOverlay;
import dev.somnium.client.SandOverlay;
import dev.somnium.client.LucidityOutline;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
    private boolean somnium$lucidity(boolean glowing, Entity entity) { return glowing || LucidityOutline.shows(((Minecraft) (Object) this).player, entity); }

    @ModifyReturnValue(method = "getSituationalMusic", at = @At("RETURN"))
    private @Nullable Music somnium$bossMusic(@Nullable Music normal) { return BossMusic.pick((Minecraft) (Object) this, normal); }

    /** Aqui, e não no jogador: durante o carregamento ele não anda. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void somnium$crossing(CallbackInfo ci) {
        var mc = (Minecraft) (Object) this;
        if (mc.isPaused()) return;
        CrossingOverlay.tick(mc);
        SandOverlay.tick(mc);
    }
}
