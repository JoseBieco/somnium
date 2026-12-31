package dev.somnium.boss.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import dev.somnium.Somnium;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.entity.client.NightmareRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Serve ao Tecelão e aos clones, que são idênticos de propósito. */
public class WeaverRenderer extends NightmareRenderer<NightmareWeaver> {
    private static final double WINGS = 5;
    private static final DataTicket<Boolean> COLLAPSING = DataTicket.create("somnium_collapsing", Boolean.class);
    private static final DataTicket<Boolean> AWAKE = DataTicket.create("somnium_awake", Boolean.class);
    private static final Identifier COLLAPSE = Somnium.id("textures/entity/nightmare_weaver_collapse.png"), AWAKE_COLLAPSE = Somnium.id("textures/entity/nightmare_weaver_awake_collapse.png");

    /** O corpo de hoje ou, de olhos abertos, o outro. */
    private static final class Body extends DefaultedEntityGeoModel<NightmareWeaver> {
        private final DefaultedEntityGeoModel<NightmareWeaver> awake = new DefaultedEntityGeoModel<>(Somnium.id("nightmare_weaver_awake"));

        Body() { super(Somnium.id("nightmare_weaver")); }

        @Override
        public Identifier getModelResource(GeoRenderState state) { return isAwake(state) ? awake.getModelResource(state) : super.getModelResource(state); }

        @Override
        public Identifier getTextureResource(GeoRenderState state) { return isAwake(state) ? awake.getTextureResource(state) : super.getTextureResource(state); }

        @Override
        public Identifier getAnimationResource(NightmareWeaver weaver) { return weaver.isAwake() ? awake.getAnimationResource(weaver) : super.getAnimationResource(weaver); }
    }

    private static boolean isAwake(GeoRenderState state) { return state.getOrDefaultGeckolibData(AWAKE, false); }

    public WeaverRenderer(EntityRendererProvider.Context context) { super(context, new Body(), 1.5F); }

    @Override
    public void addRenderData(NightmareWeaver weaver, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
        state.addGeckolibData(COLLAPSING, weaver.phase() == 3);
        state.addGeckolibData(AWAKE, weaver.isAwake());
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) { return state.getOrDefaultGeckolibData(COLLAPSING, false) ? isAwake(state) ? AWAKE_COLLAPSE : COLLAPSE : super.getTextureLocation(state); }

    /** As asas passam muito do corpo; sem isto ele sumiria na borda da tela. */
    @Override
    protected AABB getBoundingBoxForCulling(NightmareWeaver weaver, float partialTick) { return weaver.getBoundingBox().inflate(WINGS); }
}
