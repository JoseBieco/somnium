package dev.somnium.mixin.client;

import dev.somnium.registry.SomniumEffects;
import java.util.Collection;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
    /** O inventário mostra até os efeitos escondidos, e "Silêncio" entregaria que o quarto é falso. Os avisos da travessia e da areia são só da tela. */
    @Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getActiveEffects()Ljava/util/Collection;"))
    private Collection<MobEffectInstance> somnium$secret(LocalPlayer player) {
        return player.getActiveEffects().stream().filter(effect -> !effect.is(SomniumEffects.HUSH) && !effect.is(SomniumEffects.CROSSING) && !effect.is(SomniumEffects.SAND) && !effect.is(SomniumEffects.NAP)).toList();
    }
}
