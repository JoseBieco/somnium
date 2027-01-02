package dev.somnium.client;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverClone;
import dev.somnium.item.WatchmakerLens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Nome, vida e armadura de quem está na mira, para quem tem a Lente do Relojoeiro na outra mão. */
public final class LensOverlay {
    private static final int UNDER_CROSSHAIR = 20, LINE = 10, PAD = 4, BACK = 0x90201828, NAME = 0xFFF3D274, INK = 0xFFE8E0EC;

    private LensOverlay() {}

    public static void extract(Minecraft mc, GuiGraphicsExtractor graphics) {
        LivingEntity target = mc.player == null || !mc.options.getCameraType().isFirstPerson() ? null : WatchmakerLens.target(mc.player);
        if (target == null) return;
        Component name = target.getDisplayName(), numbers = numbers(mc, target);
        int wide = Math.max(mc.font.width(name), mc.font.width(numbers)), middle = graphics.guiWidth() / 2, top = graphics.guiHeight() / 2 + UNDER_CROSSHAIR;
        graphics.fill(middle - wide / 2 - PAD, top - PAD, middle + (wide + 1) / 2 + PAD, top + 2 * LINE + PAD - 2, BACK);
        graphics.text(mc.font, name, middle - mc.font.width(name) / 2, top, NAME, false);
        graphics.text(mc.font, numbers, middle - mc.font.width(numbers) / 2, top + LINE, INK, false);
    }

    private static Component numbers(Minecraft mc, LivingEntity target) {
        // As cópias do Tecelão têm outra vida: com alguma por perto, a Lente não diz qual é o verdadeiro.
        if (target instanceof NightmareWeaver) for (var entity : mc.level.entitiesForRendering()) if (entity instanceof WeaverClone) return Component.translatable("somnium_insomnia_plane.watchmaker_lens.unsure");
        return Component.translatable("somnium_insomnia_plane.watchmaker_lens.numbers", Mth.ceil(target.getHealth()), Mth.ceil(target.getMaxHealth()), target.getArmorValue());
    }
}
