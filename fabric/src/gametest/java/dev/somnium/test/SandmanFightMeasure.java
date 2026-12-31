package dev.somnium.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import dev.somnium.block.SandFountainBlock.Water;
import dev.somnium.boss.BossHost.State;
import dev.somnium.boss.sandman.SandSheep;
import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanRules;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.boss.sandman.Whirlpool;
import dev.somnium.registry.SomniumEffects;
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

/** Mede a luta com o João Pestana; não faz parte da suíte. Diamante sem encantamento, meio segundo de reação e um erro em cinco. Lava o rosto com três grãos. */
public class SandmanFightMeasure {
    private static final int FIGHTS = 10, LIMIT = 7_000, REACTION = 10;
    private static final double RUN = 0.26, REACH = 3;

    @GameTest(maxTicks = LIMIT + 200)
    public void luta(GameTestHelper helper) {
        List<Fighter> fighters = new ArrayList<>();
        for (int i = 0; i < FIGHTS; i++) fighters.add(new Fighter(helper, SandmanGameTest.patio(helper, 760 + i), i));
        long start = System.nanoTime();
        WeaverGameTest.ticks(helper, now -> {
            fighters.forEach(fighter -> fighter.tick(now));
            if (now < LIMIT && fighters.stream().anyMatch(fighter -> fighter.end == 0)) return;
            var times = fighters.stream().map(fighter -> fighter.end == 0 ? LIMIT : fighter.end).sorted().toList();
            System.out.println("MEDE luta: ticks " + times + ", mediana " + (times.get(4) + times.get(5)) / 2 + ", mortes " + fighters.stream().map(fighter -> fighter.deaths).toList());
            Map<String, Integer> wounds = new TreeMap<>();
            Map<Attack, Integer> attacks = new TreeMap<>();
            fighters.forEach(fighter -> {
                fighter.wounds.forEach((cause, n) -> wounds.merge(cause, n, Integer::sum));
                fighter.attacks.forEach((kind, n) -> attacks.merge(kind, n, Integer::sum));
            });
            int count = attacks.values().stream().mapToInt(Integer::intValue).sum();
            System.out.println("MEDE dano sofrido x10 " + wounds + ", maçãs " + fighters.stream().map(fighter -> fighter.eaten).toList());
            System.out.println("MEDE areia: cochilos " + fighters.stream().map(fighter -> fighter.naps).toList() + ", lavadas " + fighters.stream().map(fighter -> fighter.washes).toList() + ", ticks de Olhos Limpos " + fighters.stream().map(fighter -> fighter.clear).toList());
            System.out.println("MEDE ataques " + attacks + ", o mais comum " + Math.round(100.0 * attacks.values().stream().mapToInt(Integer::intValue).max().orElse(0) / count) + "%");
            System.out.printf("MEDE custo: %.2f ms por tick e por luta%n", (System.nanoTime() - start) / 1e6 / now / FIGHTS);
            fighters.forEach(fighter -> SandmanGameTest.close(fighter.arena, fighter.player));
            helper.succeed();
        });
    }

    private static final class Fighter {
        private final NightmareArena arena;
        private final ServerPlayer player;
        private final RandomSource random;
        private final Map<String, Integer> wounds = new TreeMap<>();
        private final Map<Attack, Integer> attacks = new TreeMap<>();
        private int end, deaths, eaten, naps, washes, clear, apples = 8, swing, busy, seen;
        private boolean careless, asleep;
        private float health = 20;
        private double side = 1, height;
        private Attack before;
        private Vec3 spot;

        Fighter(GameTestHelper helper, NightmareArena arena, int seed) {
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
            SandmanGameTest.wake(arena, player, now);
            if (end > 0 || now < 21) return;
            if (SandmanGameTest.hub(arena).state() != State.FIGHTING) {
                end = now;
                return;
            }
            Sandman boss = SandmanGameTest.boss(arena);
            player.getFoodData().setFoodLevel(20);
            player.doTick();
            float total = player.getHealth() + player.getAbsorptionAmount();
            if (total < health) wounds.merge(boss.attack() == null ? "outro" : boss.attack().name(), Math.round((health - total) * 10), Integer::sum);
            health = total;
            if (player.isDeadOrDying()) revive();
            swing--;
            busy--;
            if (player.hasEffect(SomniumEffects.CLEAR_EYES)) clear++;
            if (boss.attack() != before) {
                seen = 0;
                careless = random.nextInt(5) == 0;
                side = random.nextBoolean() ? 1 : -1;
                before = boss.attack();
                if (before != null) attacks.merge(before, 1, Integer::sum);
            }
            seen++;
            height = 0;
            boolean nap = player.hasEffect(SomniumEffects.NAP);
            if (nap && !asleep) naps++;
            asleep = nap;
            if (busy <= 0 && !nap) act(boss);
            // Uma torre que brotou aqui o levou para cima.
            player.setPos(spot.add(0, height, 0));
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

        private void act(Sandman boss) {
            if (player.getHealth() < 9 && apples > 0 && !player.hasEffect(MobEffects.REGENERATION)) {
                apples--;
                eaten++;
                busy = 32;
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0));
                return;
            }
            Attack attack = boss.attack();
            boolean aware = !careless && seen > REACTION + SandmanRules.EARLY;
            Vec3 away = spot.subtract(boss.position()).multiply(1, 0, 1);
            Vec3 across = new Vec3(-away.z, 0, away.x).normalize().scale(side * 3);
            if (attack == null || !aware) {
                if (!wash()) strike(boss);
                return;
            }
            switch (attack) {
                case HANDFUL -> {
                    strike(boss);
                    SandmanGameTest.look(player, player.position().add(away)); // vira o rosto
                }
                case LUNGE -> { if (boss.attackTick() <= SandmanRules.warning(attack)) go(spot.add(across)); else strike(boss); }
                case SPIN -> {
                    Vec3 back = boss.position().subtract(Vec3.directionFromRotation(0, boss.getYRot()).scale(2));
                    if (SandmanRules.isFacing(boss.getYRot(), away.x, away.z)) go(away.length() < 3 ? spot.add(across).add(away.normalize()) : spot.add(across)); else { go(back); swingAt(boss); }
                }
                case CASTLES -> { go(spot.add(across)); swingAt(boss); }
                case TIDE -> {
                    Vec3 rim = SandmanGameTest.hub(arena).center();
                    rim = dev.somnium.boss.sandman.CourtLayout.fountains(arena.floor().above()).stream().map(basin -> Vec3.atBottomCenterOf(basin.north())).min(Comparator.comparingDouble(spot::distanceToSqr)).orElse(rim);
                    go(rim);
                    if (spot.subtract(rim).horizontalDistance() < 0.4) height = 1;
                }
                case WHIRL -> {
                    var hole = arena.level().getEntitiesOfClass(Whirlpool.class, player.getBoundingBox().inflate(Whirlpool.RADIUS)).stream().findFirst();
                    Vec3 out = hole.map(pool -> spot.subtract(pool.position()).multiply(1, 0, 1)).orElse(across);
                    if (hole.isEmpty() || out.length() < Whirlpool.MOUTH + 1.5) go(spot.add(out.length() < 0.1 ? across : out.normalize().scale(3))); else strike(boss);
                }
                case SHEEP -> {
                    var near = arena.level().getEntitiesOfClass(SandSheep.class, player.getBoundingBox().inflate(6)).stream().min(Comparator.comparingDouble(player::distanceToSqr));
                    if (near.isEmpty()) strike(boss);
                    else {
                        Vec3 way = Vec3.directionFromRotation(0, near.get().getYRot()), out = spot.subtract(near.get().position()).multiply(1, 0, 1);
                        Vec3 lateral = out.subtract(way.scale(out.dot(way)));
                        if (lateral.length() < 1.6) go(spot.add(lateral.length() < 0.1 ? new Vec3(-way.z, 0, way.x).scale(3) : lateral.normalize().scale(3)));
                        else swingAt(boss);
                    }
                }
                default -> strike(boss);
            }
        }

        /** Com três grãos vai à fonte mais próxima que tenha água; se todas estiverem soterradas, cava. */
        private boolean wash() {
            if (SandmanGameTest.hub(arena).eyes(player).grains() < SandmanRules.CLEAR_GRAINS) return false;
            int best = -1;
            for (Water kind : new Water[] {Water.FULL, Water.BURIED}) for (int i = 0; i < 4 && (best < 0 || SandmanGameTest.water(arena, best) == kind); i++)
                if (SandmanGameTest.water(arena, i) == kind && (best < 0 || spot.distanceToSqr(Vec3.atCenterOf(SandmanGameTest.fountain(arena, i))) < spot.distanceToSqr(Vec3.atCenterOf(SandmanGameTest.fountain(arena, best))))) best = i;
            if (best < 0) return false;
            Vec3 basin = Vec3.atBottomCenterOf(SandmanGameTest.fountain(arena, best));
            if (spot.subtract(basin).horizontalDistance() > 2.4) {
                go(basin);
                return true;
            }
            boolean full = SandmanGameTest.water(arena, best) == Water.FULL;
            if (full || seen % 4 == 0) SandmanGameTest.use(arena, player, SandmanGameTest.fountain(arena, best));
            if (full) washes++;
            return true;
        }

        private void go(Vec3 goal) {
            Vec3 step = goal.subtract(spot).multiply(1, 0, 1), next = spot.add(step.length() > RUN ? step.normalize().scale(RUN) : step), middle = arena.at(0, 1, 0);
            spot = new Vec3(Math.clamp(next.x, middle.x - 14.5, middle.x + 14.5), middle.y, Math.clamp(next.z, middle.z - 14.5, middle.z + 14.5));
        }

        private void strike(Sandman boss) {
            if (!player.getBoundingBox().inflate(REACH).intersects(boss.getBoundingBox())) go(boss.position());
            SandmanGameTest.look(player, boss.position());
            swingAt(boss);
        }

        private void swingAt(Sandman boss) {
            if (swing > 0 || !player.getBoundingBox().inflate(REACH).intersects(boss.getBoundingBox())) return;
            swing = 13;
            boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
        }
    }
}
