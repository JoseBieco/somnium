package dev.somnium.client;

import dev.somnium.Somnium;
import dev.somnium.boss.waker.Waker;
import dev.somnium.registry.SomniumEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/** A luta com o Despertador na tela: um olho que se abre a cada Toque ouvido, e a borda que clareia enquanto ele toca. */
public final class WakerOverlay {
    private static final Identifier GLOW = Somnium.id("textures/gui/waker_dawn.png");
    private static final Identifier[] EYES = {Somnium.id("textures/gui/waker_eye_0.png"), Somnium.id("textures/gui/waker_eye_1.png"), Somnium.id("textures/gui/waker_eye_2.png")};
    private static final int WIDTH = 32, HEIGHT = 16, TOP = 24;
    private static final double NEAR = 24;
    /** Clarão fixo por Toque já ouvido, e quanto o Toque em curso soma. O pulso leva um segundo inteiro: nada pisca. */
    private static final float PER_MARK = 0.14F, RINGING = 0.9F, PULSE_TICKS = 20;

    private WakerOverlay() {}

    public static void extract(Minecraft mc, GuiGraphicsExtractor graphics) {
        if (mc.level == null || mc.player == null) return;
        Waker boss = fighting(mc);
        if (boss == null) return;
        var heard = mc.player.getEffect(SomniumEffects.WAKING);
        int marks = heard == null ? 0 : Math.min(heard.getAmplifier() + 1, EYES.length - 1);
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float glow = glow(marks, boss.act() == Waker.Act.RING ? boss.actAge(partial) : 0, boss.tickCount + partial);
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        if (glow > 0) graphics.blit(GuiPipeline.TEXTURED, GLOW, 0, 0, 0, 0, width, height, width, height, ARGB.white(glow));
        graphics.blit(GuiPipeline.TEXTURED, EYES[marks], (width - WIDTH) / 2, TOP, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT, -1);
    }

    /** @param ringing há quantos ticks ele toca; 0 se não toca */
    static float glow(int marks, float ringing, float time) {
        float rise = Math.clamp(ringing / 100, 0, 1), pulse = 0.65F + 0.35F * (float) Math.sin(time / PULSE_TICKS * Math.PI * 2);
        return Math.min(1, marks * PER_MARK + (ringing > 0 ? (0.25F + 0.75F * rise) * RINGING * pulse : 0));
    }

    private static @Nullable Waker fighting(Minecraft mc) {
        for (var entity : mc.level.entitiesForRendering()) if (entity instanceof Waker boss && boss.act() != Waker.Act.SLEEP && boss.distanceToSqr(mc.player) < NEAR * NEAR) return boss;
        return null;
    }
}
