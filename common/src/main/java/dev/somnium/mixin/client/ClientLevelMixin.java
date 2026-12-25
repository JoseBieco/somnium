package dev.somnium.mixin.client;

import dev.somnium.client.Hush;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.AmbientParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    /** A cinza do Pesadelo caindo dentro do quarto entregaria que ele não é uma casa. */
    @Redirect(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/AmbientParticle;canSpawn(Lnet/minecraft/util/RandomSource;)Z"))
    private boolean somnium$cleanAir(AmbientParticle particle, RandomSource random) {
        var player = Minecraft.getInstance().player;
        return particle.canSpawn(random) && !(Hush.on(player) && !player.level().canSeeSky(player.blockPosition()));
    }
}
