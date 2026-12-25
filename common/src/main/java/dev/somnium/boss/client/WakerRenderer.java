package dev.somnium.boss.client;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.somnium.Somnium;
import dev.somnium.boss.waker.Waker;
import dev.somnium.entity.client.NightmareRenderer;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** A cada pulso o corpo encolhe um instante: é o aviso de que o golpe agora vale mais. */
public class WakerRenderer extends NightmareRenderer<Waker> {
    private static final DataTicket<Float> PULSE = DataTicket.create("somnium_pulse", Float.class);
    private static final DataTicket<Float> LIFE = DataTicket.create("somnium_life", Float.class);
    private static final Identifier FURIOUS = Somnium.id("textures/entity/waker_furious.png");
    /** Os ponteiros são as sobrancelhas: quanto caem com sono, em graus, o longo e o curto. */
    private static final float LONG_DROOP = -25, SHORT_DROOP = 31, DROWSY = 0.66F, ANGRY = 0.33F;
    private static final float DEPTH = 0.12F, TICKS = 5;

    public WakerRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.WAKER, 1.2F); }

    @Override
    public void addRenderData(Waker boss, @Nullable Void related, LivingEntityRenderState state, float partialTick) { 
        state.addGeckolibData(PULSE, boss.pulseAge(partialTick));
        state.addGeckolibData(LIFE, boss.act() == Waker.Act.SLEEP ? 0.5F : boss.getHealth() / boss.getMaxHealth());
    }

    /** Sonolento, atento, furioso. Dormindo, a animação cuida do rosto. */
    private static float droop(float life) { return life > DROWSY ? 1 : life > ANGRY ? 0.4F : -0.4F; }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) { return state.getOrDefaultGeckolibData(LIFE, 1F) <= ANGRY ? FURIOUS : super.getTextureLocation(state); }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
        float left = Math.max(0, 1 - pass.renderState().getOrDefaultGeckolibData(PULSE, TICKS) / TICKS) * DEPTH;
        bones.ifPresent("face", bone -> bone.setScaleX(1 + left).setScaleY(1 + left));
        float droop = droop(pass.renderState().getOrDefaultGeckolibData(LIFE, 1F));
        bones.ifPresent("brow_long", bone -> bone.setRotZ(bone.getRotZ() + (float) Math.toRadians(LONG_DROOP * droop)));
        bones.ifPresent("brow_short", bone -> bone.setRotZ(bone.getRotZ() + (float) Math.toRadians(SHORT_DROOP * droop)));
        bones.ifPresent("body", bone -> bone.setScaleY(1 - left));
    }

    /** As pernas e os sinos passam da caixa da entidade. */
    @Override
    protected AABB getBoundingBoxForCulling(Waker boss, float partialTick) { return boss.getBoundingBox().inflate(3); }
}
