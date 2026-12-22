package dev.somnium.client;

import dev.somnium.registry.SomniumBlocks;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import org.joml.Vector4f;

/** Com a câmera dentro da Névoa Solidificada, a neblina do jogo se fecha em volta dela. */
public final class MistVision {
    private static final float REACH = 4.5F;
    /** Quanto falta fechar ou abrir por tick: leva cerca de meio segundo. */
    private static final float SPEED = 0.12F;
    private static final Vector4f COLOR = new Vector4f(0.50F, 0.45F, 0.60F, 1);
    private static float density;

    private MistVision() {}

    public static void apply(FogData fog, Camera camera, ClientLevel level, float ticks) {
        boolean inside = !camera.entity().isSpectator() && level.getBlockState(camera.blockPosition()).is(SomniumBlocks.SOLID_MIST);
        density = Math.clamp(density + (inside ? SPEED : -SPEED) * ticks, 0, 1);
        if (density == 0) return;
        float eased = 1 - (1 - density) * (1 - density);
        fog.environmentalStart = lerp(eased, fog.environmentalStart, Math.min(fog.environmentalStart, 0));
        fog.environmentalEnd = close(eased, fog.environmentalEnd);
        fog.skyEnd = close(eased, fog.skyEnd);
        fog.cloudEnd = close(eased, fog.cloudEnd);
        // Metade da cor vem do lugar, para a Névoa não brilhar no Pesadelo nem escurecer o Sonho.
        fog.color.lerp(new Vector4f(COLOR).add(fog.color).mul(0.5F), eased);
    }

    /** Fecha mais devagar perto do fim: de 1000 blocos a 4 em linha reta, só o último instante apareceria. */
    private static float close(float amount, float end) {
        float far = Math.min(end, 96);
        return amount == 0 || far <= REACH ? end : far * (float) Math.pow(REACH / far, amount);
    }

    private static float lerp(float amount, float from, float to) { return from + (to - from) * amount; }
}
