package dev.somnium.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.model.GeoModel;
import net.minecraft.core.registries.BuiltInRegistries;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** Renderizador comum aos monstros do Pesadelo. */
public class NightmareRenderer<T extends LivingEntity & GeoAnimatable> extends GeoEntityRenderer<T, LivingEntityRenderState> {
    public NightmareRenderer(EntityRendererProvider.Context context, EntityType<T> type, float shadow) { this(context, new DefaultedEntityGeoModel<>(BuiltInRegistries.ENTITY_TYPE.getKey(type)), shadow); }

    protected NightmareRenderer(EntityRendererProvider.Context context, GeoModel<T> model, float shadow) {
        super(context, model);
        shadowRadius = shadow;
        withRenderLayer(new GlowLayer<>(this) {
            @Override
            protected @Nullable RenderType getRenderType(LivingEntityRenderState state) { return glows(state) ? super.getRenderType(state) : null; }
        });
    }

    /** Se os pontos acesos da textura aparecem agora. */
    protected boolean glows(LivingEntityRenderState state) { return true; }

    /** A morte tem animação própria; o tombo do jogo atrapalharia. */
    @Override
    protected float getDeathMaxRotation(GeoRenderState state) { return 0; }

    /** O GeckoLib só desenha o contorno do Brilho em quem está invisível; aqui ele vale sempre. */
    @Override
    public void submitRenderTasks(RenderPassInfo<LivingEntityRenderState> pass, OrderedSubmitNodeCollector tasks, @Nullable RenderType type) {
        super.submitRenderTasks(pass, tasks, type);
        LivingEntityRenderState state = pass.renderState();
        if (state.appearsGlowing() && type != null && !type.isOutline()) super.submitRenderTasks(pass, tasks, RenderTypes.outline(getTextureLocation(state)));
    }

    /** Só a face virada para a câmera: nas peças sem espessura, frente e verso ficam no mesmo plano e riscariam a textura. */
    @Override
    public @Nullable RenderType getRenderType(LivingEntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
