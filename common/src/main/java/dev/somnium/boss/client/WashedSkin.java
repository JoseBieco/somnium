package dev.somnium.boss.client;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;
import dev.somnium.Somnium;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/** A aparência de um jogador como O Duplo a mostra: virada no espelho, com as cores lavadas e, até o fim da luta, de olhos fechados. */
public final class WashedSkin {
    private static final int SIZE = 64, EYES_Y = 12, PALE = 0xFFCEC8E8, LASH = 0xFF967A8C;
    private static final float GREY = 0.6F, FADE = 0.28F;
    /** Os olhos na posição do jogo, dois pontos de cada lado. */
    private static final int[] EYES = {9, 10, 13, 14};
    /** Diferença de cor até a testa que ainda parece um olho. */
    private static final int CONTRAST = 60;

    /** Quantas aparências guarda; as mais antigas de um servidor cheio saem, e a delas aparece sem lavar. */
    private static final int KEPT = 128;

    private static final Map<Identifier, int[]> PIXELS = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Identifier, int[]> eldest) { return size() > KEPT; }
    });
    private static final Map<Identifier, Identifier> MADE = new HashMap<>();

    private WashedSkin() {}

    public static void keep(Identifier texture, NativeImage image) { if (image.getWidth() == SIZE && image.getHeight() == SIZE) PIXELS.put(texture, image.getPixels()); }

    /** @return a textura pronta; a própria aparência, se não deu para lê-la */
    public static Identifier of(PlayerSkin skin, boolean awake) {
        Identifier source = skin.body().texturePath();
        return MADE.computeIfAbsent(source.withSuffix(awake ? "/awake" : "/asleep"), key -> {
            int[] pixels = PIXELS.computeIfAbsent(source, WashedSkin::read);
            if (pixels.length == 0) return source;
            Identifier made = Somnium.id("the_double/" + key.getPath());
            try (var image = new NativeImage(SIZE, SIZE, false)) {
                int[] washed = wash(pixels, skin.model() == PlayerModelType.SLIM, awake);
                for (int i = 0; i < washed.length; i++) image.setPixel(i % SIZE, i / SIZE, washed[i]);
                Minecraft.getInstance().getTextureManager().registerProvider(made, new ExternalTextureProvider(TextureResources.from2dImage(made::toString, image)));
            }
            return made;
        });
    }

    /** As aparências do próprio jogo são arquivos dele. */
    private static int[] read(Identifier texture) {
        var file = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (file.isEmpty()) return new int[0];
        try (var stream = file.get().open(); var image = NativeImage.read(stream)) {
            return image.getWidth() == SIZE && image.getHeight() == SIZE ? image.getPixels() : new int[0];
        } catch (IOException e) {
            Somnium.LOG.warn("Aparência ilegível: {}", texture, e);
            return new int[0];
        }
    }

    /** Em pontos ARGB, de 64 por 64. */
    static int[] wash(int[] skin, boolean slim, boolean awake) {
        int[] face = skin.clone();
        if (!awake) shutEyes(face);
        int[] out = new int[SIZE * SIZE];
        int arm = slim ? 3 : 4;
        for (int layer = 0; layer < 2; layer++) {
            box(face, out, layer * 32, 0, layer * 32, 0, 8, 8, 8);
            box(face, out, 16, 16 + layer * 16, 16, 16 + layer * 16, 8, 12, 4);
        }
        int[][] right = {{40, 16, arm}, {40, 32, arm}, {0, 16, 4}, {0, 32, 4}}, left = {{32, 48, arm}, {48, 48, arm}, {16, 48, 4}, {0, 48, 4}};
        for (int i = 0; i < right.length; i++) {
            box(face, out, right[i][0], right[i][1], left[i][0], left[i][1], right[i][2], 12, 4);
            box(face, out, left[i][0], left[i][1], right[i][0], right[i][1], right[i][2], 12, 4);
        }
        for (int i = 0; i < out.length; i++) out[i] = pale(out[i]);
        return out;
    }

    /** Copia uma caixa do modelo virada: cada face de trás para diante, e os dois lados trocados. */
    private static void box(int[] from, int[] to, int u, int v, int toU, int toV, int w, int h, int d) {
        flip(from, to, u + d, v, toU + d, toV, w, d);
        flip(from, to, u + d + w, v, toU + d + w, toV, w, d);
        flip(from, to, u + d, v + d, toU + d, toV + d, w, h);
        flip(from, to, u + 2 * d + w, v + d, toU + 2 * d + w, toV + d, w, h);
        flip(from, to, u, v + d, toU + d + w, toV + d, d, h);
        flip(from, to, u + d + w, v + d, toU, toV + d, d, h);
    }

    private static void flip(int[] from, int[] to, int u, int v, int toU, int toV, int w, int h) { for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) to[(toV + y) * SIZE + toU + w - 1 - x] = from[(v + y) * SIZE + u + x]; }

    /** Só onde os olhos estão no lugar de costume: em outras aparências, as rachaduras bastam. */
    private static void shutEyes(int[] skin) {
        for (int side = 0; side < 2; side++) {
            int brow = skin[(EYES_Y - 1) * SIZE + EYES[side * 2]];
            if (apart(skin[EYES_Y * SIZE + EYES[side * 2]], brow) < CONTRAST && apart(skin[EYES_Y * SIZE + EYES[side * 2 + 1]], brow) < CONTRAST) return;
        }
        for (int x : EYES) {
            int brow = skin[(EYES_Y - 1) * SIZE + x];
            skin[EYES_Y * SIZE + x] = ARGB.srgbLerp(0.35F, brow, LASH);
            skin[(EYES_Y + 1) * SIZE + x] = LASH;
            // a camada de fora, por cima dos olhos, os abriria de novo
            skin[EYES_Y * SIZE + x + 32] = 0;
        }
    }

    private static int apart(int a, int b) { return Math.abs(ARGB.red(a) - ARGB.red(b)) + Math.abs(ARGB.green(a) - ARGB.green(b)) + Math.abs(ARGB.blue(a) - ARGB.blue(b)); }

    private static int pale(int color) {
        int grey = (int) (ARGB.red(color) * 0.3F + ARGB.green(color) * 0.59F + ARGB.blue(color) * 0.11F), alpha = ARGB.alpha(color);
        int washed = ARGB.srgbLerp(FADE, ARGB.srgbLerp(GREY, ARGB.opaque(color), ARGB.color(255, grey, grey, grey)), PALE);
        return ARGB.color(alpha, washed);
    }
}
