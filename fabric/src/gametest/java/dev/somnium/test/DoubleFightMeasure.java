package dev.somnium.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import dev.somnium.boss.BossHost.State;
import dev.somnium.boss.mirror.DoubleRules;
import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.boss.mirror.Furniture;
import dev.somnium.boss.mirror.MirrorLayout;
import dev.somnium.boss.mirror.TheDouble;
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

/** Mede a luta com O Duplo, por quem logo entende o espelho e por quem só o entende quando o móvel brilha; não faz parte da suíte. Diamante sem encantamento, meio segundo de reação e um erro em cinco. */
public class DoubleFightMeasure {
    private static final int FIGHTS = 10, LIMIT = 7_000, REACTION = 10;
    private static final double RUN = 0.26, REACH = 3;

    @GameTest(maxTicks = LIMIT + 200)
    public void entende(GameTestHelper helper) { play(helper, 900, true, 1); }

    @GameTest(maxTicks = LIMIT + 200)
    public void demoraAEntender(GameTestHelper helper) { play(helper, 910, false, 1); }

    /** Em dupla: um guia o reflexo, o outro bate pela moldura. */
    @GameTest(maxTicks = LIMIT + 200)
    public void dupla(GameTestHelper helper) { play(helper, 920, true, 2); }

    private static void play(GameTestHelper helper, int slot, boolean knows, int size) {
        List<Fighter> fighters = new ArrayList<>();
        for (int i = 0; i < FIGHTS; i++) {
            var arena = DoubleGameTest.room(helper, slot + i);
            for (int n = 0; n < size; n++) fighters.add(new Fighter(helper, arena, i + n * 100, knows, n));
        }
        String who = size > 1 ? "MEDE dupla " : knows ? "MEDE entende " : "MEDE demora ";
        long start = System.nanoTime();
        WeaverGameTest.ticks(helper, now -> {
            fighters.forEach(fighter -> fighter.tick(now));
            if (now < LIMIT && fighters.stream().anyMatch(fighter -> fighter.end == 0)) return;
            var times = fighters.stream().filter(fighter -> fighter.n == 0).map(fighter -> fighter.end == 0 ? LIMIT : fighter.end).sorted().toList();
            System.out.println(who + "luta: ticks " + times + ", mediana " + (times.get(4) + times.get(5)) / 2 + ", mortes " + fighters.stream().map(fighter -> fighter.deaths).toList());
            Map<String, Integer> wounds = new TreeMap<>();
            Map<Attack, Integer> attacks = new TreeMap<>();
            fighters.forEach(fighter -> {
                fighter.wounds.forEach((cause, n) -> wounds.merge(cause, n, Integer::sum));
                fighter.attacks.forEach((kind, n) -> attacks.merge(kind, n, Integer::sum));
            });
            int count = attacks.values().stream().mapToInt(Integer::intValue).sum();
            System.out.println(who + "dano sofrido x10 " + wounds + ", maçãs " + fighters.stream().map(fighter -> fighter.eaten).toList());
            System.out.println(who + "quebras " + fighters.stream().map(fighter -> fighter.breaks).toList());
            System.out.println(who + "ataques " + attacks + ", o mais comum " + Math.round(100.0 * attacks.values().stream().mapToInt(Integer::intValue).max().orElse(0) / count) + "%");
            System.out.printf(who + "custo: %.2f ms por tick e por luta%n", (System.nanoTime() - start) / 1e6 / now / FIGHTS);
            if (size > 1) System.out.println(who + "ticks de duelo do lado sem porta " + fighters.stream().mapToInt(fighter -> fighter.beyond).sum() / size + ", mirando em quem está do outro lado do vidro " + fighters.stream().mapToInt(fighter -> fighter.wrong).sum() / size);
            for (int i = 0; i < fighters.size(); i += size) DoubleGameTest.close(fighters.get(i).arena, fighters.subList(i, i + size).stream().map(fighter -> fighter.player).toArray(ServerPlayer[]::new));
            helper.succeed();
        });
    }

    private static final class Fighter {
        private final NightmareArena arena;
        private final ServerPlayer player;
        private final RandomSource random;
        private final boolean knows;
        private final Map<String, Integer> wounds = new TreeMap<>();
        private final Map<Attack, Integer> attacks = new TreeMap<>();
        private final int n;
        private int beyond, wrong, end, deaths, eaten, breaks, apples = 8, swing, busy, seen;
        private boolean careless, dueling;
        private float health = 20;
        private double side = 1;
        private Attack before;
        private Vec3 spot;

        Fighter(GameTestHelper helper, NightmareArena arena, int seed, boolean knows, int n) {
            this.n = n;
            this.knows = knows;
            this.arena = arena;
            random = RandomSource.create(seed);
            player = arena.player(helper, 4 * n, 5 + 2 * n);
            spot = player.position();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        }

        void tick(int now) {
            DoubleGameTest.wake(arena, player, now);
            if (end > 0 || now < 21) return;
            if (DoubleGameTest.hub(arena).state() != State.FIGHTING) {
                end = now;
                return;
            }
            TheDouble boss = DoubleGameTest.boss(arena);
            player.getFoodData().setFoodLevel(20);
            player.doTick();
            float total = player.getHealth() + player.getAbsorptionAmount();
            if (total < health) wounds.merge(boss.attack() == null ? "outro" : boss.attack().name(), Math.round((health - total) * 10), Integer::sum);
            health = total;
            if (player.isDeadOrDying()) revive();
            if (boss.isDueling() && boss.layout().side(boss.position()) < 0) {
                beyond++;
                if (boss.target() != null && boss.layout().side(boss.target().position()) > 0) wrong++;
            }
            swing--;
            busy--;
            // A Troca o levou para outro lugar.
            if (player.position().subtract(spot).horizontalDistance() > 0.5) spot = new Vec3(player.getX(), spot.y, player.getZ());
            if (boss.isDueling() && !dueling) breaks++;
            dueling = boss.isDueling();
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
            spot = boss().layout().at(0, boss().layout().side(spot) * 9);
        }

        private TheDouble boss() { return DoubleGameTest.boss(arena); }

        private void act(TheDouble boss) {
            if (player.getHealth() < 9 && apples > 0 && !player.hasEffect(MobEffects.REGENERATION)) {
                apples--;
                eaten++;
                busy = 32;
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0));
                return;
            }
            boolean aware = !careless && seen > REACTION;
            Vec3 away = spot.subtract(boss.position()).multiply(1, 0, 1), across = new Vec3(-away.z, 0, away.x).normalize().scale(side * 3);
            if (boss.attack() != null && aware && dodge(boss, boss.attack(), across)) return;
            MirrorLayout layout = boss.layout();
            if (boss.isLeading() && boss.reflected() != player) return;
            if (boss.isLeading()) {
                spot = spot.add(boss.drag(spot)); // no servidor de teste não há cliente que o puxe
                var piece = boss.furniture().stream().filter(one -> one.isStanding() && !one.isHole()).min(Comparator.comparingDouble(player::distanceToSqr));
                if (piece.isEmpty()) return;
                if (!player.getBoundingBox().inflate(REACH - 1).intersects(piece.get().getBoundingBox())) go(piece.get().position());
                else if (swing <= 0) {
                    swing = 13;
                    piece.get().hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
                }
                return;
            }
            if (!boss.isDueling() && boss.act().mirrors() && boss.reflected() == player) {
                var piece = boss.furniture().stream().filter(one -> one.isStanding() && (knows || one.isLit())).min(Comparator.comparingDouble(boss::distanceToSqr));
                // Quem não entendeu bate no reflexo pela moldura.
                if (piece.isPresent()) go(layout.mirror(piece.get().position()));
                else strike(boss);
                return;
            }
            strike(boss);
        }

        /** @return se a resposta ocupou este tick */
        private boolean dodge(TheDouble boss, Attack attack, Vec3 across) {
            int tick = boss.attackTick();
            MirrorLayout layout = boss.layout();
            switch (attack) {
                case HAND -> {
                    if (Math.abs(layout.across(spot)) > DoubleRules.NEAR + 0.5) return false;
                    go(layout.at(layout.along(spot), layout.side(spot) * 5));
                    return true;
                }
                case SHARDS -> {
                    if (tick < 14) return false;
                    go(tick < 20 ? spot.add(across) : spot);
                    return true;
                }
                case CHARGE -> {
                    if (tick < 10 || tick > 28) return false;
                    go(spot.add(across));
                    return true;
                }
                case SHOT -> {
                    go(spot.add(across));
                    return true;
                }
                case GUARD -> {
                    Vec3 behind = boss.position().subtract(Vec3.directionFromRotation(0, boss.getYRot()).scale(2));
                    Vec3 way = spot.subtract(boss.position());
                    if (Vec3.directionFromRotation(0, boss.getYRot()).dot(way) < -0.8) swingAt(boss);
                    else go(way.horizontalDistance() < 2 ? spot.add(across) : behind.add(across.scale(0.4)));
                    return true;
                }
                case SHADOW -> {
                    if (tick < 24) return true;
                    SandmanGameTest.look(player, boss.position());
                    if (tick > DoubleRules.warning(attack)) swingAt(boss);
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }

        private void go(Vec3 goal) {
            Vec3 step = goal.subtract(spot).multiply(1, 0, 1), next = spot.add(step.length() > RUN ? step.normalize().scale(RUN) : step);
            spot = boss().layout().clamp(next, boss().layout().side(spot));
        }

        private void strike(TheDouble boss) {
            if (!player.getBoundingBox().inflate(REACH - 1).intersects(boss.getBoundingBox())) go(boss.position());
            SandmanGameTest.look(player, boss.position());
            swingAt(boss);
        }

        private void swingAt(TheDouble boss) {
            if (swing > 0 || !player.getBoundingBox().inflate(REACH - 1).intersects(boss.getBoundingBox())) return;
            swing = 13;
            boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
        }
    }
}
