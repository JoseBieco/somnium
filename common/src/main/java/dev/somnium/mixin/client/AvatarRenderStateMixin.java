package dev.somnium.mixin.client;

import java.util.List;

import dev.somnium.client.ShoulderOwls;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
abstract class AvatarRenderStateMixin implements ShoulderOwls.Carrier {
    @Unique
    private List<ShoulderOwls.Seat> somnium$owls = List.of();

    @Override
    public List<ShoulderOwls.Seat> somnium$owls() { return somnium$owls; }

    @Override
    public void somnium$owls(List<ShoulderOwls.Seat> owls) { somnium$owls = owls; }
}
