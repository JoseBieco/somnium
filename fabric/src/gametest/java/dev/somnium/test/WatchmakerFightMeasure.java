package dev.somnium.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import dev.somnium.boss.BossHost.State;
import dev.somnium.boss.watchmaker.DrawerWatch;
import dev.somnium.boss.watchmaker.FloorSpring;
import dev.somnium.boss.watchmaker.MasterGear;
import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Mede a luta com o Relojoeiro Cego, travando sempre a Volta e nunca; não faz parte da suíte. Diamante sem encantamento, meio segundo de reação e um erro em cinco. */
public class WatchmakerFightMeasure {
    private static final int FIGHTS = 10, LIMIT = 7_000, REACTION = 10;
    private static final double RUN = 0.26, REACH = 3;

    @GameTest(maxTicks = LIMIT + 200)
    public void sempreTrava(GameTestHelper helper) { play(helper, 820, true); }

    @GameTest(maxTicks = LIMIT + 200)
    public void nuncaTrava(GameTestHelper helper) { play(helper, 830, false); }

    private static void play(GameTestHelper helper, int slot, boolean jams) {
        List<Fighter> fighters = new ArrayList<>();
        for (int i = 0; i < FIGHTS; i++) fighters.add(new Fighter(helper, WatchmakerGameTest.rose(helper, slot + i), i, jams));
        long start = System.nanoTime();
        WeaverGameTest.ticks(helper, now -> {
            fighters.forEach(fighter -> fighter.tick(now));
            if (now < LIMIT && fighters.stream().anyMatch(fighter -> fighter.end == 0)) return;
            var times = fighters.stream().map(fighter -> fighter.end == 0 ? LIMIT : fighter.end).sorted().toList();
            System.out.println((jams ? "MEDE trava " : "MEDE nunca ") + "luta: ticks " + times + ", mediana " + (times.get(4) + times.get(5)) / 2 + ", mortes " + fighters.stream().map(fighter -> fighter.deaths).toList());
            Map<String, Integer> wounds = new TreeMap<>();
            Map<Attack, Integer> attacks = new TreeMap<>();
            fighters.forEach(fighter -> {
                fighter.wounds.forEach((cause, n) -> wounds.merge(cause, n, Integer::sum));
                fighter.attacks.forEach((kind, n) -> attacks.merge(kind, n, Integer::sum));
            });
            int count = attacks.values().stream().mapToInt(Integer::intValue).sum();
            System.out.println((jams ? "MEDE trava " : "MEDE nunca ") + "dano sofrido x10 " + wounds + ", maçãs " + fighters.stream().map(fighter -> fighter.eaten).toList());
            System.out.println((jams ? "MEDE trava " : "MEDE nunca ") + "travadas " + fighters.stream().map(fighter -> fighter.jammed).toList() + ", voltas " + fighters.stream().map(fighter -> fighter.turned).toList());
            System.out.println((jams ? "MEDE trava " : "MEDE nunca ") + "ataques " + attacks + ", o mais comum " + Math.round(100.0 * attacks.values().stream().mapToInt(Integer::intValue).max().orElse(0) / count) + "%");
            System.out.printf((jams ? "MEDE trava " : "MEDE nunca ") + "custo: %.2f ms por tick e por luta%n", (System.nanoTime() - start) / 1e6 / now / FIGHTS);
            fighters.forEach(fighter -> WatchmakerGameTest.close(fighter.arena, fighter.player));
            helper.succeed();
        });
    }

    private static final class Fighter {
        private final NightmareArena arena;
        private final ServerPlayer player;
        private final RandomSource random;
        private final boolean jams;
        private final Map<String, Integer> wounds = new TreeMap<>();
        private final Map<Attack, Integer> attacks = new TreeMap<>();
        private int end, deaths, eaten, jammed, turned, turning, apples = 8, swing, busy, seen;
        private boolean careless;
        private float health = 20;
        private double side = 1;
        private Attack before;
        private Vec3 spot;

        Fighter(GameTestHelper helper, NightmareArena arena, int seed, boolean jams) {
            this.jams = jams;
            this.arena = arena;
            random = RandomSource.create(seed);
            player = arena.player(helper, 0, 5);
            spot = player.position();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        }

        void tick(int now) {
            WatchmakerGameTest.wake(arena, player, now);
            if (end > 0 || now < 21) return;
            if (WatchmakerGameTest.hub(arena).state() != State.FIGHTING) {
                end = now;
                return;
            }
            Watchmaker boss = WatchmakerGameTest.boss(arena);
            player.getFoodData().setFoodLevel(20);
            player.doTick();
            float total = player.getHealth() + player.getAbsorptionAmount();
            if (total < health) wounds.merge(boss.attack() == null ? "outro" : boss.attack().name(), Math.round((health - total) * 10), Integer::sum);
            health = total;
            if (player.isDeadOrDying()) revive();
            swing--;
            busy--;
            // A Volta o levou para outro lugar.
            if (player.position().subtract(spot).horizontalDistance() > 0.5) spot = new Vec3(player.getX(), spot.y, player.getZ());
            boolean coming = WatchmakerRules.isTurnComing(WatchmakerGameTest.hub(arena).turnTick());
            if (turning > 0 && !coming) {
                if (boss.isStunned()) jammed++; else turned++;
            }
            turning = coming ? turning + 1 : 0;
            if (boss.attack() != before) {
                seen = 0;
                careless = random.nextInt(5) == 0;
                side = random.nextBoolean() ? 1 : -1;
                before = boss.attack();
                if (before != null) attacks.merge(before, 1, Integer::sum);
            }
            seen++;
            Vec3 from = spot;
            if (busy <= 0) act(boss);
            player.setPos(spot);
            player.setSprinting(true);
            player.setKnownMovement(spot.subtract(from));
        }

        private void revive() {
            deaths++;
            player.deathTime = 0;
            player.setPose(Pose.STANDING);
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            health = 20;
            apples = 8;
            busy = 100;
            spot = arena.at(0, 1, 9);
        }

        private void act(Watchmaker boss) {
            if (player.getHealth() < 9 && apples > 0 && !player.hasEffect(MobEffects.REGENERATION)) {
                apples--;
                eaten++;
                busy = 32;
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0));
                return;
            }
            Attack attack = boss.attack();
            boolean aware = !careless && seen > REACTION;
            Vec3 away = spot.subtract(boss.position()).multiply(1, 0, 1);
            Vec3 across = new Vec3(-away.z, 0, away.x).normalize().scale(side * 3);
            if (attack != null && aware && dodge(boss, attack, across)) return;
            var watch = arena.level().getEntitiesOfClass(DrawerWatch.class, player.getBoundingBox().inflate(3)).stream().filter(one -> one.tickCount > REACTION).min(Comparator.comparingDouble(player::distanceToSqr));
            if (watch.isPresent() && !careless) {
                if (swing <= 0) {
                    SandmanGameTest.look(player, boss.position());
                    swing = 13;
                    watch.get().hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1);
                } else go(spot.add(spot.subtract(watch.get().position()).multiply(1, 0, 1).normalize().scale(3)));
                return;
            }
            if (jams && turning > REACTION) {
                var gear = WatchmakerGameTest.hub(arena).gears().stream().filter(one -> one.state() == MasterGear.State.TURN).min(Comparator.comparingDouble(player::distanceToSqr));
                if (gear.isPresent()) {
                    if (player.getBoundingBox().inflate(REACH).intersects(gear.get().getBoundingBox())) {
                        if (swing > 0) return;
                        swing = 13;
                        gear.get().hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
                    } else go(gear.get().position());
                    return;
                }
            }
            strike(boss);
        }

        /** @return se a resposta ocupou este tick */
        private boolean dodge(Watchmaker boss, Attack attack, Vec3 across) {
            int tick = boss.attackTick();
            switch (attack) {
                case PINCER -> {
                    if (tick > WatchmakerRules.warning(attack)) return false;
                    go(spot.add(across));
                    return true;
                }
                case HAMMER -> {
                    double angle = Math.toRadians(seen / 14 * 110 * side);
                    go(spot.add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3));
                    swingAt(boss);
                    return true;
                }
                case PENDULUM -> {
                    var pendulum = boss.pendulum();
                    Vec3 way = spot.subtract(pendulum.position()), axis = pendulum.side(), normal = new Vec3(-axis.z, 0, axis.x);
                    double far = way.dot(normal);
                    if (Math.abs(far) > 2.2) return false;
                    go(spot.add(normal.scale(far >= 0 ? 3 : -3)));
                    return true;
                }
                case GLASS -> {
                    if (tick > WatchmakerRules.warning(attack)) return false;
                    var sign = WatchmakerRules.Sign.values()[boss.lens().ordinal() - Watchmaker.Lens.SUN.ordinal()];
                    Vec3 middle = boss.center();
                    if (WatchmakerRules.sign(spot.x - middle.x, spot.z - middle.z) != sign) {
                        Vec3 best = null;
                        for (int i = 0; i < 12; i++) {
                            double angle = Math.toRadians(i * 30 + 15);
                            Vec3 at = middle.add(Math.cos(angle) * 5, 0, Math.sin(angle) * 5);
                            if (WatchmakerRules.sign(at.x - middle.x, at.z - middle.z) == sign && (best == null || spot.distanceToSqr(at) < spot.distanceToSqr(best))) best = at;
                        }
                        go(best);
                    } else swingAt(boss);
                    return true;
                }
                case INSTANT -> {
                    if (tick < WatchmakerRules.warning(attack) + 6) return false;
                    swingAt(boss);
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }

        private void go(Vec3 goal) {
            // Contorna a mola que estiver logo à frente.
            Vec3 ahead = spot.add(goal.subtract(spot).multiply(1, 0, 1).normalize());
            var spring = careless ? java.util.Optional.<FloorSpring>empty() : arena.level().getEntitiesOfClass(FloorSpring.class, player.getBoundingBox().inflate(2)).stream().filter(one -> one.position().subtract(ahead).horizontalDistance() < 1.3).findFirst();
            if (spring.isPresent()) {
                Vec3 out = spot.subtract(spring.get().position()).multiply(1, 0, 1).normalize();
                goal = spot.add(out).add(new Vec3(-out.z, 0, out.x).scale(side * 3));
            }
            Vec3 step = goal.subtract(spot).multiply(1, 0, 1), next = spot.add(step.length() > RUN ? step.normalize().scale(RUN) : step), middle = arena.at(0, 1, 0);
            spot = new Vec3(Math.clamp(next.x, middle.x - 13.2, middle.x + 13.2), middle.y, Math.clamp(next.z, middle.z - 13.2, middle.z + 13.2));
        }

        private void strike(Watchmaker boss) {
            if (!player.getBoundingBox().inflate(REACH).intersects(boss.getBoundingBox())) go(boss.position());
            SandmanGameTest.look(player, boss.position());
            swingAt(boss);
        }

        private void swingAt(Watchmaker boss) {
            if (swing > 0 || !player.getBoundingBox().inflate(REACH).intersects(boss.getBoundingBox())) return;
            swing = 13;
            boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
        }
    }
}
