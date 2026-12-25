package dev.somnium.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.somnium.entity.OwlPerch;
import dev.somnium.entity.OwlWatch;
import dev.somnium.entity.PillowOwl;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/** As Corujas nos ombros de cada jogador. O jogo só desenha papagaios ali; estas são criaturas de mentira, que só existem na tela. */
public final class ShoulderOwls {
    private static final float SIZE = 0.62F, ASIDE = 0.4F, CROUCH = 0.2F;
    private static final int LOOK_EVERY = 5;

    /** Uma Coruja pronta para desenhar, e de que lado. */
    public record Seat(EntityRenderState owl, boolean left) {}

    /** O que o desenho do jogador guarda entre os dois passos. */
    public interface Carrier {
        List<Seat> somnium$owls();

        void somnium$owls(List<Seat> owls);
    }

    /** Ficam no próprio jogador e somem com ele: num mapa à parte, cada mundo visitado ficaria na memória. */
    public interface Host {
        Dolls somnium$dolls();
    }

    public static final class Dolls {
        final PillowOwl[] owls = new PillowOwl[2];
        int looked = -LOOK_EVERY, warned = -1;
        float turn;
    }

    private ShoulderOwls() {}

    public static List<Seat> extract(Player player, float bodyYaw, float partialTick) {
        int perched = ((OwlPerch) player).somnium$owls();
        if (perched == 0) return List.of();
        Dolls dolls = ((Host) player).somnium$dolls();
        if (player.tickCount - dolls.looked >= LOOK_EVERY || player.tickCount < dolls.looked) {
            dolls.looked = player.tickCount;
            Mob threat = OwlWatch.threat(player);
            int id = threat == null ? -1 : threat.getId();
            if (id != -1 && id != dolls.warned) for (PillowOwl owl : dolls.owls) if (owl != null) owl.triggerAnim("action", "hoot");
            dolls.warned = id;
            dolls.turn = threat == null ? 0 : Mth.wrapDegrees((float) (Mth.atan2(threat.getZ() - player.getZ(), threat.getX() - player.getX()) * Mth.RAD_TO_DEG) - 90 - bodyYaw);
        }
        List<Seat> seats = new ArrayList<>(2);
        for (int i = 0; i < 2; i++) {
            if ((perched & (i == 0 ? OwlPerch.LEFT : OwlPerch.RIGHT)) == 0) continue;
            PillowOwl owl = dolls.owls[i];
            if (owl == null || owl.level() != player.level()) {
                dolls.owls[i] = owl = SomniumEntities.PILLOW_OWL.create(player.level(), EntitySpawnReason.LOAD);
                owl.setId(-2 - player.getId() * 2 - i); // negativo: nenhuma criatura do mundo usa
            }
            if (owl.tickCount != player.tickCount) {
                owl.tickCount = player.tickCount;
                owl.yBodyRotO = owl.yBodyRot;
                owl.yBodyRot = Mth.rotLerp(0.3F, owl.yBodyRot, 180 + dolls.turn);
                owl.yHeadRot = owl.yHeadRotO = owl.yBodyRot;
            }
            owl.setOldPosAndRot(player.position(), 0, 0);
            owl.setPos(player.position());
            owl.setOnGround(true);
            seats.add(new Seat(Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(owl, partialTick), i == 0));
        }
        return seats;
    }

    /** No espaço do modelo do jogador, de cabeça para baixo e com a origem na altura dos ombros. */
    public static void submit(List<Seat> seats, PoseStack pose, SubmitNodeCollector collector, boolean crouching) {
        var mc = Minecraft.getInstance();
        for (Seat seat : seats) {
            pose.pushPose();
            pose.translate(seat.left ? ASIDE : -ASIDE, crouching ? CROUCH : 0, 0);
            pose.scale(-SIZE, -SIZE, SIZE);
            seat.owl.shadowPieces.clear();
            mc.getEntityRenderDispatcher().submit(seat.owl, mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState, 0, 0, 0, pose, collector);
            pose.popPose();
        }
    }
}
