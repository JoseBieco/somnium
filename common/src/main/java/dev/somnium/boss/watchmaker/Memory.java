package dev.somnium.boss.watchmaker;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Os últimos {@link WatchmakerRules#TURN_BACK} ticks de alguém: o que a Volta desfaz e o Eco repete. */
public final class Memory {
    /** @param far veio de um projétil: vale de qualquer distância */
    public record Blow(float damage, boolean far, LivingEntity victim) {}

    public record Moment(Vec3 at, float yaw, float pitch, float health, boolean sneaking, List<Blow> blows) {}

    private final Deque<Moment> moments = new ArrayDeque<>();
    private List<Blow> blows = new ArrayList<>();

    /** Fica no próximo instante guardado. */
    public void blow(Blow blow) { blows.add(blow); }

    public void record(Vec3 at, float yaw, float pitch, float health, boolean sneaking) {
        moments.add(new Moment(at, yaw, pitch, health, sneaking, blows));
        blows = new ArrayList<>();
        if (moments.size() > WatchmakerRules.TURN_BACK) moments.removeFirst();
    }

    public boolean isEmpty() { return moments.isEmpty(); }

    public Moment oldest() { return moments.getFirst(); }

    public List<Moment> all() { return List.copyOf(moments); }

    public void clear() {
        moments.clear();
        blows = new ArrayList<>();
    }
}
