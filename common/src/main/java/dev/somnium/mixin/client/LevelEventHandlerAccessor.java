package dev.somnium.mixin.client;

import java.util.Map;

import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelEventHandler.class)
public interface LevelEventHandlerAccessor {
    /** Os discos e caixinhas que este jogador ouve agora. */
    @Accessor("playingJukeboxSongs")
    Map<BlockPos, SoundInstance> somnium$songs();
}
