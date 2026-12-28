package dev.somnium.client;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.travel.DreamTransitions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * A travessia vista por quem atravessa: a pessoa se deita, os olhos se fecham, ela cai por um vazio lilás (ou sobe por um
 * dourado, ao acordar) e abre os olhos do outro lado. O vazio cobre o carregamento, dure quanto durar.
 */
public final class CrossingOverlay {
    /** Em ticks: fechar os olhos, o mínimo de queda depois de chegar, fechar de novo, abrir, e abrir de susto quando se desiste. */
    private static final int CLOSE = 26, REST = 10, SHUT = 5, OPEN = 24, STARTLE = 7, BLINK = 13;
    private static final Identifier LID = Somnium.id("textures/gui/eyelid.png");
    private static final Identifier[] BITS = {bit("slumber_feather"), bit("spectral_gear"), bit("loose_page"), bit("slumber_feather"), bit("astral_clock"), bit("dream_hourglass")};
    private static final int BIT_COUNT = 30, STREAKS = 40;

    private static int age = -1, landed = -1, opening = -1;
    private static boolean waking, cancelled, spent;
    private static @Nullable SoundInstance sound;

    private CrossingOverlay() {}

    private static Identifier bit(String item) { return Somnium.id("textures/item/" + item + ".png"); }

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            if (mc.level == null) age = -1;
            return;
        }
        var effect = mc.player.getEffect(SomniumEffects.CROSSING);
        boolean here = effect != null && (effect.getAmplifier() & DreamTransitions.LANDED) != 0;
        if (!here) spent = false;
        if (age < 0) {
            if (effect != null && !spent) begin(mc, (effect.getAmplifier() & DreamTransitions.WAKING) != 0, here);
            return;
        }
        age++;
        if (opening >= 0) {
            if (++opening >= SHUT + (cancelled ? STARTLE : OPEN)) age = -1;
            return;
        }
        if (landed >= 0) landed++;
        else if (here) landed = 0;
        // Na troca de dimensão o jogador é outro, e o aviso pode chegar um pouco depois dele.
        else if (effect == null && !(mc.gui.screen() instanceof LevelLoadingScreen)) {
            opening = 0;
            cancelled = true;
            if (sound != null) mc.getSoundManager().stop(sound);
        }
        if (landed >= REST && age >= CLOSE + REST && !(mc.gui.screen() instanceof LevelLoadingScreen)) {
            opening = 0;
            spent = true;
            play(mc, waking ? "block.false_awakening.wake" : "travel.arrive");
        }
    }

    /** @param here quem é levado sem aviso, como pelo Despertador, já começa de olhos fechados */
    private static void begin(Minecraft mc, boolean wakes, boolean here) {
        age = here ? CLOSE : 0;
        landed = opening = -1;
        waking = wakes;
        cancelled = false;
        sound = play(mc, waking ? "travel.rise" : "travel.fall");
    }

    private static SoundInstance play(Minecraft mc, String name) {
        var instance = SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of(name)), 1, 0.7F);
        mc.getSoundManager().play(instance);
        return instance;
    }

    /** Se o vazio já cobre o mundo, e portanto a tela de carregamento. */
    public static boolean covers() { return age >= CLOSE && opening < SHUT; }

    /** Quanto a pessoa está deitada, de 0 a 1. */
    public static float lying(float partial) {
        if (age < 0) return 0;
        float down = ease((age + partial) / (CLOSE - 2));
        if (opening >= 0) down *= 1 - ease((opening + partial - SHUT) / (cancelled ? STARTLE : OPEN));
        return down * motion();
    }

    /** A opção de Efeitos de distorção do jogo. Em zero, só os olhos se fecham e se abrem. */
    private static float motion() { return Minecraft.getInstance().options.screenEffectScale().get().floatValue(); }

    static float ease(float t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float bump(float time, float at, float half) { return Math.max(0, 1 - Math.abs(time - at) / half); }

    /** Quanto os olhos estão abertos, de 0 a 1. */
    private static float open(float time, float after) {
        if (after >= SHUT) {
            float since = after - SHUT;
            return cancelled ? ease(since / STARTLE) : ease(since / (BLINK - 3)) * (1 - 0.85F * bump(since, BLINK, 3));
        }
        float open = time < CLOSE ? (1 - ease((time - 15) / (CLOSE - 15))) * (1 - 0.75F * bump(time, 9, 4)) : motion() == 0 ? 0 : ease((time - CLOSE) / 8);
        return after < 0 ? open : open * (1 - ease(after / SHUT));
    }

    public static void extract(Minecraft mc, GuiGraphicsExtractor graphics) {
        if (age < 0) return;
        float partial = mc.isPaused() ? 0 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float time = age + partial, after = opening < 0 ? -1 : opening + partial;
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        graphics.nextStratum();
        if (covers()) extractVoid(graphics, width, height, time);
        else if (after >= SHUT && !cancelled) {
            float haze = 1 - ease((after - SHUT) / BLINK);
            // A vista embaça até a segunda piscada, que esconde o momento em que ela clareia.
            if (after - SHUT < BLINK && mc.gui.screen() == null && motion() > 0) {
                graphics.blurBeforeThisStratum();
                graphics.nextStratum();
            }
            graphics.fill(0, 0, width, height, ARGB.color((int) (110 * haze), waking ? 0xFFE3A6 : 0xB79BE6));
        }
        extractLids(graphics, width, height, open(time, after));
    }

    private static void extractVoid(GuiGraphicsExtractor graphics, int width, int height, float time) {
        graphics.fillGradient(0, 0, width, height, waking ? 0xFFFFE9B8 : 0xFF342260, waking ? 0xFFD98A6A : 0xFF9678CD);
        if (motion() == 0) return;
        var random = RandomSource.create(7);
        // Caindo, tudo sobe por você; acordando, tudo fica para baixo.
        float way = waking ? 1 : -1;
        for (int i = 0; i < STREAKS; i++) {
            int x = random.nextInt(Math.max(1, width));
            float speed = 0.06F + random.nextFloat() * 0.08F;
            int y = (int) (wrap(random.nextFloat() + way * time * speed) * (height + 40)) - 20;
            graphics.fill(x, y, x + 1, y + (int) (speed * 200), waking ? 0x60FFFFFF : 0x50E6DCFF);
        }
        for (int i = 0; i < BIT_COUNT; i++) {
            float x = random.nextFloat() * width, start = random.nextFloat(), near = random.nextFloat(), spin = (random.nextFloat() - 0.5F) * 0.35F, size = height * (0.06F + 0.12F * near * near);
            float y = wrap(start + way * time * (0.02F + 0.045F * near)) * (height + 2 * size) - size;
            graphics.pose().pushMatrix();
            graphics.pose().translate(x, y).rotate(spin * time).scale(size / 16);
            graphics.blit(GuiPipeline.TEXTURED, BITS[i % BITS.length], -8, -8, 0, 0, 16, 16, 16, 16, ARGB.white(0.55F + 0.45F * near));
            graphics.pose().popMatrix();
        }
    }

    private static float wrap(float value) { return value - (float) Math.floor(value); }

    /** A pálpebra de baixo é a de cima de cabeça para baixo. */
    private static void extractLids(GuiGraphicsExtractor graphics, int width, int height, float open) {
        if (open >= 1) return;
        int tall = Math.round(height * 0.9F), shut = Math.round(height * 0.52F - tall * 0.75F), top = Math.round(shut + (-tall - shut) * open);
        for (int side = 0; side < 2; side++) {
            graphics.pose().pushMatrix();
            if (side == 1) graphics.pose().translate(width, height).rotate((float) Math.PI);
            graphics.blit(GuiPipeline.TEXTURED, LID, 0, top, 0, 0, width, tall, width, tall);
            graphics.pose().popMatrix();
        }
    }
}
