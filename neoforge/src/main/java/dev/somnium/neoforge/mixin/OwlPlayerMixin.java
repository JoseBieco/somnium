package dev.somnium.neoforge.mixin;

import dev.somnium.entity.OwlPerch;
import dev.somnium.neoforge.SomniumNeoForge;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/** O NeoForge recusa dado sincronizado criado por mixin; aqui o mesmo número viaja num anexo. */
@Mixin(Player.class)
abstract class OwlPlayerMixin implements OwlPerch {
    @Override
    public int somnium$owls() {
        Integer owls = ((Player) (Object) this).getExistingDataOrNull(SomniumNeoForge.OWLS.get());
        return owls == null ? 0 : owls;
    }

    @Override
    public void somnium$perch(int side, boolean owl) {
        int before = somnium$owls(), after = owl ? before | side : before & ~side;
        if (after != before) ((Player) (Object) this).setData(SomniumNeoForge.OWLS.get(), after);
    }
}
