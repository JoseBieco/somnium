package dev.somnium.registry;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import net.minecraft.world.item.ItemStack;

public final class SomniumItems {
    private SomniumItems() {}

    public static void register(Registrar registrar) {
        registrar.creativeTab(Somnium.id("somnium"), () -> new ItemStack(SomniumBlocks.NIGHTMARE_BED));
    }
}
