package dev.somnium.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.somnium.Somnium;
import dev.somnium.boss.mirror.DoubleRules;
import dev.somnium.boss.mirror.MirrorLayout;
import dev.somnium.boss.mirror.TheDouble;
import dev.somnium.boss.mirror.TheDouble.Act;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O Duplo tem o corpo, a armadura e a arma de quem ele reflete, tirados do próprio jogador na tela: por isso o reflexo
 * não atrasa com a rede, e nenhum item precisa ser copiado.
 */
public class DoubleRenderer extends EntityRenderer<TheDouble, DoubleRenderer.State> {
    private static final int GLOW = 0xF000F0;

    public static class State extends EntityRenderState {
        final BodyState body = new BodyState();
        boolean slim;
    }

    /** Só daqui para dentro: o jogo desenharia por conta própria, com o desenhista dos jogadores, um estado destes. */
    public static class BodyState extends AvatarRenderState {
        Act act = Act.MIRROR;
        int cracks;
        float time;
    }

    private final Body wide, slim;

    public DoubleRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
        wide = new Body(context, false);
        slim = new Body(context, true);
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    @SuppressWarnings("unchecked")
    public void extractRenderState(TheDouble boss, State state, float partialTick) {
        super.extractRenderState(boss, state, partialTick);
        BodyState body = state.body;
        AbstractClientPlayer player = boss.reflected() instanceof AbstractClientPlayer seen ? seen : null;
        AbstractClientPlayer look = player != null ? player : Minecraft.getInstance().player;
        if (look != null) ((AvatarRenderer<AbstractClientPlayer>) entityRenderDispatcher.<AbstractClientPlayer>getRenderer(look)).extractRenderState(look, body, partialTick);
        // sem ninguém diante dele, como no Diário, é quem olha
        if (look != null) flip(look, body);
        else if (body.skin == null) body.skin = DefaultPlayerSkin.getDefaultSkin();
        if (player != null && boss.act().mirrors()) reflect(boss, player, state, partialTick);
        else own(boss, body, partialTick);
        state.y -= boss.depth(partialTick);
        body.act = boss.act();
        body.time = boss.tickCount + partialTick;
        body.cracks = body.act == Act.REST ? 4 : body.act == Act.MIRROR ? 0 : DoubleRules.cracks(boss.getHealth(), boss.getMaxHealth());
        body.lightCoords = state.lightCoords;
        body.outlineColor = state.outlineColor;
        body.isInvisible = state.isInvisible;
        body.isInvisibleToPlayer = state.isInvisible;
        body.hasRedOverlay = boss.hurtTime > 0;
        body.nameTag = state.nameTag = null;
        body.scoreText = null;
        body.displayFireAnimation = false;
        body.isSpectator = false;
        body.deathTime = 0;
        body.arrowCount = body.stingerCount = 0;
        body.showCape = false;
        state.slim = body.skin.model() == PlayerModelType.SLIM;
    }

    /** A mão direita dele é a esquerda de quem se olha. */
    private void flip(AbstractClientPlayer player, BodyState body) {
        var arm = body.rightArmPose;
        body.rightArmPose = body.leftArmPose;
        body.leftArmPose = arm;
        var held = body.rightHandItemStack;
        body.rightHandItemStack = body.leftHandItemStack;
        body.leftHandItemStack = held;
        wide.items().updateForLiving(body.rightHandItemState, body.rightHandItemStack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, player);
        wide.items().updateForLiving(body.leftHandItemState, body.leftHandItemStack, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, player);
        body.mainArm = body.mainArm.getOpposite();
        boolean sleeve = body.showLeftSleeve, pants = body.showLeftPants;
        body.showLeftSleeve = body.showRightSleeve;
        body.showRightSleeve = sleeve;
        body.showLeftPants = body.showRightPants;
        body.showRightPants = pants;
    }

    private static void reflect(TheDouble boss, AbstractClientPlayer player, State state, float partialTick) {
        MirrorLayout layout = boss.layout();
        Vec3 at = layout.mirror(player.getPosition(partialTick));
        state.x = at.x;
        state.y = at.y;
        state.z = at.z;
        state.body.bodyRot = layout.mirrorYaw(state.body.bodyRot);
        state.body.yRot = -state.body.yRot;
    }

    /** Solto, ele anda por conta própria. */
    private static void own(TheDouble boss, BodyState body, float partialTick) {
        body.bodyRot = Mth.rotLerp(partialTick, boss.yBodyRotO, boss.yBodyRot);
        body.yRot = body.xRot = 0;
        body.ageInTicks = boss.tickCount + partialTick;
        body.walkAnimationPos = boss.walkAnimation.position(partialTick);
        body.walkAnimationSpeed = boss.walkAnimation.speed(partialTick);
        body.pose = Pose.STANDING;
        body.isCrouching = body.isFallFlying = body.isVisuallySwimming = body.isPassenger = body.isUsingItem = body.isInWater = body.isAutoSpinAttack = false;
        body.swimAmount = body.swingAnimation = 0;
        body.currentSwing = null;
        body.scale = body.ageScale = 1;
        body.bedOrientation = null;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.isInvisible) (state.slim ? slim : wide).submit(state.body, pose, collector, camera);
    }

    private static class Body extends LivingEntityRenderer<TheDouble, AvatarRenderState, PlayerModel> {
        Body(EntityRendererProvider.Context context, boolean slim) {
            super(context, new Gestures(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim), 0);
            addLayer(new HumanoidArmorLayer<>(this, ArmorModelSet.bake(slim ? ModelLayers.PLAYER_SLIM_ARMOR : ModelLayers.PLAYER_ARMOR, context.getModelSet(), part -> new Gestures(part, slim)), context.getEquipmentRenderer()));
            addLayer(new PlayerItemInHandLayer<>(this));
            addLayer(new Cracks(this));
        }

        net.minecraft.client.renderer.item.ItemModelResolver items() { return itemModelResolver; }

        @Override
        public AvatarRenderState createRenderState() { return new BodyState(); }

        @Override
        public Identifier getTextureLocation(AvatarRenderState state) { return WashedSkin.of(state.skin, ((BodyState) state).act == Act.REST); }

        /** Como o jogo faz com os jogadores: o modelo é um pouco maior que eles. */
        @Override
        protected void scale(AvatarRenderState state, PoseStack pose) { pose.scale(0.9375F, 0.9375F, 0.9375F); }

        @Override
        protected boolean shouldShowName(TheDouble boss, double distance) { return false; }
    }

    /** Luz lilás pelas rachaduras. No fim, também nos olhos. */
    private static class Cracks extends RenderLayer<AvatarRenderState, PlayerModel> {
        private static final Identifier[] TEXTURES = {Somnium.id("textures/entity/the_double_cracks_1.png"), Somnium.id("textures/entity/the_double_cracks_2.png"), Somnium.id("textures/entity/the_double_cracks_3.png"), Somnium.id("textures/entity/the_double_cracks_4.png")};

        Cracks(Body parent) { super(parent); }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
            int cracks = ((BodyState) state).cracks;
            if (cracks > 0 && !state.isInvisible) collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.eyes(TEXTURES[cracks - 1]), GLOW, OverlayTexture.NO_OVERLAY, state.outlineColor);
        }
    }

    /** O modelo do jogador, com os gestos da luta por cima. */
    private static class Gestures extends PlayerModel {
        Gestures(net.minecraft.client.model.geom.ModelPart root, boolean slim) { super(root, slim); }

        @Override
        public void setupAnim(AvatarRenderState state) {
            super.setupAnim(state);
            if (!(state instanceof BodyState body)) return;
            var main = getArm(body.mainArm);
            var other = getArm(body.mainArm.getOpposite());
            int side = body.mainArm == HumanoidArm.RIGHT ? 1 : -1;
            float sway = Mth.sin(body.time * 0.2F);
            switch (body.act) {
                case STUMBLE -> {
                    main.xRot = other.xRot = -1.2F + Mth.sin(body.time) * 0.7F;
                    main.zRot = side * 0.9F;
                    other.zRot = -side * 0.9F;
                    this.head.xRot += 0.4F;
                }
                case LEAD -> {
                    other.xRot = -1.5F;
                    other.yRot = side * (0.3F + sway * 0.25F);
                }
                case CROSS -> {
                    main.xRot = other.xRot = -1.6F;
                    main.yRot = other.yRot = 0;
                }
                case DAZED -> {
                    this.head.xRot = 0.6F + sway * 0.1F;
                    this.head.zRot = sway * 0.2F;
                    main.xRot = other.xRot = sway * 0.1F;
                }
                case READY -> {
                    main.xRot = -2.7F;
                    main.yRot = -side * 0.3F;
                    other.xRot = 0.5F;
                }
                case CHARGE, STRIKE -> {
                    main.xRot = -1.2F;
                    main.yRot = -side * 0.2F;
                    other.xRot = 0.7F;
                }
                case GUARD -> {
                    main.xRot = other.xRot = -1.4F;
                    main.yRot = -side * 0.8F;
                    other.yRot = side * 0.8F;
                }
                case AIM -> {
                    main.xRot = other.xRot = -Mth.HALF_PI;
                    main.yRot = -side * 0.1F;
                    other.yRot = side * 0.5F;
                }
                default -> {}
            }
        }
    }
}
