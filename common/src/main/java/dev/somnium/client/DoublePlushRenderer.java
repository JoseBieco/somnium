package dev.somnium.client;

import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import dev.somnium.block.DoublePlushBlockEntity;
import dev.somnium.boss.client.WashedSkin;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** A Pelúcia do Duplo, no chão e na mão: o boneco do jogador sentado, de cabeça grande e olhos fechados. */
public class DoublePlushRenderer implements BlockEntityRenderer<DoublePlushBlockEntity, DoublePlushRenderer.State> {
    public static class State extends BlockEntityRenderState {
        PlayerSkin skin = DefaultPlayerSkin.getDefaultSkin();
        float yaw;
    }

    private final Doll doll;
    private final PlayerSkinRenderCache skins;

    public DoublePlushRenderer(BlockEntityRendererProvider.Context context) {
        doll = new Doll(context.entityModelSet());
        skins = context.playerSkinRenderCache();
    }

    private static PlayerSkin skin(PlayerSkinRenderCache skins, @Nullable ResolvableProfile owner) { return owner == null ? DefaultPlayerSkin.getDefaultSkin() : skins.getOrDefault(owner).playerSkin(); }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(DoublePlushBlockEntity plush, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(plush, state, partialTick, camera, breaking);
        state.skin = skin(skins, plush.owner());
        state.yaw = plush.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) { doll.submit(state.skin, state.yaw, pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0); }

    /** Os dois feitios de jogador, já sentados. */
    private static final class Doll {
        private static final float SIZE = 0.6F, SEAT = 13F / 16;

        private final Model.Simple wide, slim;

        Doll(EntityModelSet models) {
            wide = sit(models.bakeLayer(ModelLayers.PLAYER));
            slim = sit(models.bakeLayer(ModelLayers.PLAYER_SLIM));
        }

        private static Model.Simple sit(ModelPart root) {
            root.getChild("head").setInitialPose(PartPose.rotation(0.12F, 0, 0.06F).scaled(1.35F));
            root.getChild("right_leg").setInitialPose(PartPose.offsetAndRotation(-2.2F, 11, 0, -1.45F, 0.3F, 0));
            root.getChild("left_leg").setInitialPose(PartPose.offsetAndRotation(2.2F, 11, 0, -1.45F, -0.3F, 0));
            root.getChild("right_arm").setInitialPose(PartPose.offsetAndRotation(-5, 2, 0, -0.55F, 0, 0.2F));
            root.getChild("left_arm").setInitialPose(PartPose.offsetAndRotation(5, 2, 0, -0.55F, 0, -0.2F));
            return new Model.Simple(root, RenderTypes::entityCutout);
        }

        private static void place(PoseStack pose, float yaw) {
            pose.translate(0.5F, SEAT * SIZE, 0.5F);
            pose.rotateDegrees(Axis.YP, 180 - yaw);
            pose.scale(-SIZE, -SIZE, SIZE);
        }

        void submit(PlayerSkin skin, float yaw, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline) {
            var model = skin.model() == PlayerModelType.SLIM ? slim : wide;
            pose.pushPose();
            place(pose, yaw);
            collector.submitModel(model, Unit.INSTANCE, pose, model.renderType(WashedSkin.of(skin, false)), light, overlay, outline);
            pose.popPose();
        }

        void extents(Consumer<Vector3fc> output) {
            var pose = new PoseStack();
            place(pose, 0);
            wide.resetPose();
            wide.root().getExtentsForGui(pose, output);
        }
    }

    /** Na mão, no inventário e no chão. O registro está em {@link dev.somnium.mixin.client.SpecialModelRenderersMixin}. */
    public static final class Held implements SpecialModelRenderer<PlayerSkin> {
        private final Doll doll;
        private final PlayerSkinRenderCache skins;

        private Held(BakingContext context) {
            doll = new Doll(context.entityModelSet());
            skins = context.playerSkinRenderCache();
        }

        @Override
        public PlayerSkin extractArgument(ItemStack stack) { return skin(skins, stack.get(DataComponents.PROFILE)); }

        @Override
        public void submit(@Nullable PlayerSkin skin, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
            doll.submit(skin == null ? DefaultPlayerSkin.getDefaultSkin() : skin, 180, pose, collector, light, overlay, outline);
        }

        @Override
        public void getExtents(Consumer<Vector3fc> output) { doll.extents(output); }

        public record Unbaked() implements SpecialModelRenderer.Unbaked<PlayerSkin> {
            public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

            @Override
            public SpecialModelRenderer<PlayerSkin> bake(BakingContext context) { return new Held(context); }

            @Override
            public MapCodec<Unbaked> type() { return CODEC; }
        }
    }
}
