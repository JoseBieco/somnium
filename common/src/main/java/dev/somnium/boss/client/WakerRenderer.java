package dev.somnium.boss.client;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.somnium.boss.waker.Waker;
import dev.somnium.entity.client.NightmareRenderer;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** A cada pulso o corpo encolhe um instante: é o aviso de que o golpe agora vale mais. */
public class WakerRenderer extends NightmareRenderer<Waker> {
    private static final DataTicket<Float> PULSE = DataTicket.create("somnium_pulse", Float.class);
    private static final float DEPTH = 0.12F, TICKS = 5;

    public WakerRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.WAKER, 1.2F); }

    @Override
    public void addRenderData(Waker boss, @Nullable Void related, LivingEntityRenderState state, float partialTick) { state.addGeckolibData(PULSE, boss.pulseAge(partialTick)); }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
        float left = Math.max(0, 1 - pass.renderState().getOrDefaultGeckolibData(PULSE, TICKS) / TICKS) * DEPTH;
        bones.ifPresent("face", bone -> bone.setScaleX(1 + left).setScaleY(1 + left));
        bones.ifPresent("body", bone -> bone.setScaleY(1 - left));
    }

    /** As pernas e os sinos passam da caixa da entidade. */
    @Override
    protected AABB getBoundingBoxForCulling(Waker boss, float partialTick) { return boss.getBoundingBox().inflate(3); }
}
