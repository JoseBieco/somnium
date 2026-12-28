package dev.somnium.mixin.client;

import dev.somnium.client.ShoulderOwls;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin implements ShoulderOwls.Host {
    @Unique
    private final ShoulderOwls.Dolls somnium$dolls = new ShoulderOwls.Dolls();

    @Override
    public ShoulderOwls.Dolls somnium$dolls() { return somnium$dolls; }
}
