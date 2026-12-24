package dev.somnium.entity;

import java.util.Map;

import com.google.common.collect.MapMaker;
import dev.somnium.item.OreGear;
import dev.somnium.registry.SomniumTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Uma peça da armadura do minério acalma as criaturas do bioma dele. Vale pela criatura, não pelo lugar. */
public enum Truce {
    DREAM, NIGHTMARE;

    public static final int BREAK_TICKS = 600, ALERT_RADIUS = 16;
    private static final int BOND_TICKS = 100;
    // Chaves fracas comparam por identidade: quem sai do servidor ou renasce é outro, e volta a ter trégua.
    private static final Map<Player, int[]> BONDS = new MapMaker().weakKeys().makeMap();

    private final Map<Player, Integer> broken = new MapMaker().weakKeys().makeMap();

    public OreGear gear() { return this == DREAM ? OreGear.LUNARITE : OreGear.UMBRITE; }

    public boolean calms(LivingEntity target) {
        if (!(target instanceof ServerPlayer player) || gear().pieces(player) == 0) return false;
        Integer until = broken.get(player);
        return until == null || now(player) >= until;
    }

    public void breakFor(ServerPlayer player) { broken.put(player, now(player) + BREAK_TICKS); }

    /** Chamado a cada tick em que alguém está perto de uma criatura em trégua com ele. */
    static void bond(ServerPlayer player) {
        int now = now(player);
        int[] bond = BONDS.computeIfAbsent(player, p -> new int[2]); // último tick, ticks seguidos
        if (bond[0] == now) return;
        bond[1] = bond[0] == now - 1 ? bond[1] + 1 : 1;
        bond[0] = now;
        if (bond[1] == BOND_TICKS) SomniumTriggers.TRUCE.trigger(player);
    }

    private static int now(ServerPlayer player) { return player.level().getServer().getTickCount(); }
}
