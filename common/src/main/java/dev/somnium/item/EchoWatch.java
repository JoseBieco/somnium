package dev.somnium.item;

import java.util.Map;
import java.util.WeakHashMap;

import dev.somnium.boss.watchmaker.Echo;
import dev.somnium.boss.watchmaker.Memory;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** O Relógio de Eco: grava os próximos {@link WatchmakerRules#TURN_BACK} ticks de quem o usa, e depois um Eco os repete. */
public class EchoWatch extends Item {
    public static final int USES = 48, COOLDOWN_TICKS = 1200;

    private record Take(ServerLevel level, Memory memory, int[] ticks) {}

    /** Quem está gravando. Não vai para o disco: quem sai do jogo perde a gravação. */
    private static final Map<ServerPlayer, Take> TAKES = new WeakHashMap<>();

    public EchoWatch(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer owner)) return InteractionResult.SUCCESS;
        if (TAKES.containsKey(owner)) return InteractionResult.FAIL;
        TAKES.put(owner, new Take(owner.level(), new Memory(), new int[1]));
        ItemStack watch = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(watch, COOLDOWN_TICKS);
        watch.hurtAndBreak(1, player, hand);
        level.playSound(null, player.blockPosition(), SomniumSounds.of("block.watch_hub.wind"), player.getSoundSource(), 1, 1.3F);
        owner.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.echo_watch.recording"));
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Quem sai do jogo gravando. */
    public static void forget(ServerPlayer player) { TAKES.remove(player); }

    public static void tick(ServerPlayer player) {
        Take take = TAKES.get(player);
        if (take == null) return;
        if (!player.isAlive() || player.level() != take.level) {
            TAKES.remove(player);
            return;
        }
        take.memory.record(player.position(), player.getYRot(), player.getXRot(), player.getHealth(), player.isShiftKeyDown());
        if (++take.ticks[0] % 5 == 0) take.level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 3, 0.3, 0.5, 0.3, 0);
        if (take.ticks[0] < WatchmakerRules.TURN_BACK) return;
        TAKES.remove(player);
        Echo.of(take.level, player, take.memory.all(), null);
        take.level.playSound(null, player.blockPosition(), SomniumSounds.of("entity.watchmaker.turn"), player.getSoundSource(), 0.6F, 1.4F);
    }

    /** Todo golpe de quem está gravando, menos os de um Eco ou de um Duplo. */
    public static void onHurt(LivingEntity victim, DamageSource source, float damage) {
        // A própria explosão fere, mas não é golpe: o Eco não a devolve ao dono.
        if (!(source.getEntity() instanceof ServerPlayer player) || victim == player || source.getDirectEntity() instanceof dev.somnium.entity.PlayerImage) return;
        Take take = TAKES.get(player);
        if (take != null) take.memory.blow(new Memory.Blow(damage, source.getDirectEntity() != player, victim));
    }
}
