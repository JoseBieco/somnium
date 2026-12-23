package dev.somnium.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;

final class Quads {
    private Quads() {}

    /** Plano deitado, comprido em Z e centrado na origem, sempre aceso. A textura se estica em Z de {@code v0} a {@code v1}. */
    static void flat(PoseStack.Pose pose, VertexConsumer buffer, float width, float length, float v0, float v1, int color) {
        float x = width / 2, z = length / 2;
        vertex(pose, buffer, -x, -z, 0, v0, color);
        vertex(pose, buffer, -x, z, 0, v1, color);
        vertex(pose, buffer, x, z, 1, v1, color);
        vertex(pose, buffer, x, -z, 1, v0, color);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float z, float u, float v, int color) {
        buffer.addVertex(pose, x, 0, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
