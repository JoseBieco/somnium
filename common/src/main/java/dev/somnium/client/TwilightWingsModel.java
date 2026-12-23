package dev.somnium.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

/**
 * Asas de dois ossos. Fechadas, o punho sobe acima do ombro e a ponta desce dobrada nas costas; em voo, os dois se alinham para o lado.
 * Numa asa, y corre do ombro à ponta e x vai da borda da frente (0) à de trás.
 */
public final class TwilightWingsModel extends ElytraModel {
    private static final float CLOSED_Z = -0.2617994F, OPEN_Z = -Mth.HALF_PI, BEAT_LENGTH = 12;
    private final ModelPart left, right;

    private TwilightWingsModel(ModelPart root) {
        super(root);
        left = root.getChild("left_wing");
        right = root.getChild("right_wing");
    }

    public static TwilightWingsModel create(boolean baby) {
        MeshDefinition mesh = new MeshDefinition();
        for (boolean mirror : new boolean[] {false, true}) {
            PartDefinition wing = mesh.getRoot().addOrReplaceChild(mirror ? "right_wing" : "left_wing", box(mirror, 0, 0, -1, 0, -1, 2, 11, 2), PartPose.offset(mirror ? -2.5F : 2.5F, 2, 1));
            wing.addOrReplaceChild("web", box(mirror, 0, 24, -11, 0, 0, 11, 12, 0), PartPose.ZERO);
            wing.addOrReplaceChild("tip", box(mirror, 10, 0, -0.5F, 0, -0.5F, 1, 20, 1).texOffs(16, 0).addBox(-0.5F, -3, -0.5F, 1, 3, 1).texOffs(24, 0).addBox(mirror ? 0 : -14, 0, 0.1F, 14, 21, 0), PartPose.offset(0, 10.5F, 0));
        }
        LayerDefinition layer = LayerDefinition.create(mesh, 64, 64);
        return new TwilightWingsModel((baby ? layer.apply(BABY_TRANSFORMER) : layer).bakeRoot());
    }

    private static CubeListBuilder box(boolean mirror, int u, int v, float x, float y, float z, float width, float height, float depth) {
        return CubeListBuilder.create().texOffs(u, v).mirror(mirror).addBox(mirror ? -x - width : x, y, z, width, height, depth);
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        float open = state.isFallFlying ? Math.clamp((state.elytraRotZ - CLOSED_Z) / (OPEN_Z - CLOSED_Z), 0, 1) : 0;
        float flap = Mth.sin(state.ageInTicks * 0.12F) * 0.08F;
        if (state instanceof AvatarRenderState avatar && Minecraft.getInstance().player != null && avatar.id == Minecraft.getInstance().player.getId()) {
            float beat = CloudMovement.sinceBeat(state.ageInTicks) / BEAT_LENGTH;
            if (beat >= 0 && beat < 1) flap -= Mth.sin(beat * Mth.TWO_PI) * (1 - beat) * 0.9F; // sobe rápido, desce com força e assenta
        }
        pose(left, 1, open, flap, state.isCrouching);
        pose(right, -1, open, flap, state.isCrouching);
    }

    private static void pose(ModelPart wing, int side, float open, float flap, boolean crouching) {
        ModelPart tip = wing.getChild("tip"), web = wing.getChild("web");
        wing.y = crouching ? 5 : 2;
        wing.zRot = side * Mth.lerp(open, -2.7F, -1.75F);
        wing.xRot = Mth.lerp(open, crouching ? 0.45F : 0.2F, 0.12F + flap);
        wing.yRot = side * Mth.lerp(open, 0.35F, 0.55F); // inclinada também em voo: de perfil, a asa sumiria para quem a usa
        tip.zRot = side * Mth.lerp(open, 2.55F, 0.3F);
        tip.xRot = open * (flap * 1.4F - 0.1F);
        web.visible = open > 0.05F;
        web.xScale = open;
        web.zRot = side * open * 0.12F;
    }
}
