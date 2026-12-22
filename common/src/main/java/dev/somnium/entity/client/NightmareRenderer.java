package dev.somnium.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.somnium.entity.NightmareMonster;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

public class NightmareRenderer<T extends NightmareMonster> extends GeoEntityRenderer<T, LivingEntityRenderState> {
    public NightmareRenderer(EntityRendererProvider.Context context, EntityType<T> type, float shadow) {
        super(context, type);
        shadowRadius = shadow;
    }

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
}
