package dev.somnium.boss.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.somnium.boss.sandman.Sandman;
import dev.somnium.entity.client.NightmareRenderer;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** A ampulheta do peito marca a vida: a areia passa de cima para baixo. */
public class SandmanRenderer extends NightmareRenderer<Sandman> {
    private static final DataTicket<Float> LIFE = DataTicket.create("somnium_sand", Float.class);
    private static final float LEAST = 0.08F;

    public SandmanRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.SANDMAN, 0.8F); }

    @Override
    public void addRenderData(Sandman boss, @Nullable Void related, LivingEntityRenderState state, float partialTick) { state.addGeckolibData(LIFE, boss.act() == Sandman.Act.REST ? 0F : boss.getHealth() / boss.getMaxHealth()); }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
        float life = pass.renderState().getOrDefaultGeckolibData(LIFE, 1F);
        bones.ifPresent("sand_top", bone -> bone.setScaleY(Math.max(LEAST, life)));
        bones.ifPresent("sand_low", bone -> bone.setScaleY(Math.max(LEAST, 1 - life)));
    }

    /** O guarda-chuva e o gorro passam da caixa da entidade. */
    @Override
    protected AABB getBoundingBoxForCulling(Sandman boss, float partialTick) { return boss.getBoundingBox().inflate(4); }
}
