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

    /** Um lado de uma caixa comprida em Z, a {@code up} do eixo, com a luz do lugar. A textura se repete a cada bloco. */
    static void wall(PoseStack.Pose pose, VertexConsumer buffer, float width, float length, float up, int light) {
        float x = width / 2;
        for (float from = 0; from < length; from++) {
            float to = Math.min(length, from + 1), z0 = from - length / 2, z1 = to - length / 2;
            corner(pose, buffer, -x, up, z0, 0, 0, light);
            corner(pose, buffer, -x, up, z1, 0, to - from, light);
            corner(pose, buffer, x, up, z1, 1, to - from, light);
            corner(pose, buffer, x, up, z0, 1, 0, light);
        }
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v, int light) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float z, float u, float v, int color) {
        buffer.addVertex(pose, x, 0, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
