package dev.somnium.client;

import dev.somnium.boss.sandman.SandmanRules;
import dev.somnium.registry.SomniumEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** A areia do João Pestana pesa nas pálpebras: cada grão as fecha um pouco, e o meio da tela fica sempre livre. */
public final class SandOverlay {
    /** Abertura com 0 a 4 grãos. Cobrem 0, 15, 30, 46 e 58% da tela. */
    private static final float[] OPEN = {1, 0.69F, 0.59F, 0.48F, 0.4F};
    private static final float SPEED = 0.04F, ASLEEP = 0.12F;
    private static final int PIP = 3, PIP_GAP = 2, UNDER_CROSSHAIR = 12, GOLD = 0xFFFFDC78, EMPTY = 0x60000000;

    private static float open = 1, before = 1;

    private SandOverlay() {}

    public static void tick(Minecraft mc) {
        var sand = mc.player == null ? null : mc.player.getEffect(SomniumEffects.SAND);
        int grains = sand == null ? 0 : Math.min(sand.getAmplifier() + 1, OPEN.length - 1);
        // Sem efeitos de distorção, as pálpebras são só uma borda parada.
        boolean still = mc.options.screenEffectScale().get() == 0;
        boolean napping = mc.player != null && mc.player.hasEffect(SomniumEffects.NAP);
        float target = still ? OPEN[napping || grains > 0 ? 1 : 0] : napping ? ASLEEP : OPEN[grains];
        before = open;
        open = still ? target : Mth.approach(open, target, SPEED);
    }

    /** Quantos grãos já entraram, sob a mira: o quinto faz cochilar. */
    private static void extractGrains(Minecraft mc, GuiGraphicsExtractor graphics) {
        var sand = mc.player == null ? null : mc.player.getEffect(SomniumEffects.SAND);
        if (sand == null) return;
        int count = SandmanRules.NAP_GRAINS, left = (graphics.guiWidth() - count * (PIP + PIP_GAP) + PIP_GAP) / 2, top = graphics.guiHeight() / 2 + UNDER_CROSSHAIR;
        for (int i = 0; i < count; i++) {
            int x = left + i * (PIP + PIP_GAP);
            graphics.fill(x, top, x + PIP, top + PIP, i <= sand.getAmplifier() ? GOLD : EMPTY);
        }
    }

    public static void extract(Minecraft mc, GuiGraphicsExtractor graphics) {
        float now = Mth.lerp(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), before, open);
        if (now < 1) CrossingOverlay.extractLids(graphics, graphics.guiWidth(), graphics.guiHeight(), now);
        extractGrains(mc, graphics);
    }
}
