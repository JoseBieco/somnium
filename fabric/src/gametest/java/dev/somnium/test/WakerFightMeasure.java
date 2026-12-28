package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import dev.somnium.boss.waker.ClockHand;
import dev.somnium.boss.waker.DawnHubBlockEntity.State;
import dev.somnium.boss.waker.RollingGear;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerBird;
import dev.somnium.boss.waker.WakerPart;
import dev.somnium.boss.waker.WakerRules;
import dev.somnium.boss.waker.WakerRules.Attack;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Mede a luta com o Despertador; não faz parte da suíte. Diamante sem encantamento, meio segundo de reação e um erro em
 * cinco. Metade dos golpes espera o compasso.
 */
public class WakerFightMeasure {
    private static final int FIGHTS = 10, LIMIT = 7_000, REACTION = 10;
    private static final double RUN = 0.26, REACH = 3;

    @GameTest(maxTicks = LIMIT + 200)
    public void luta(GameTestHelper helper) {
        List<Fighter> fighters = new ArrayList<>();
        for (int i = 0; i < FIGHTS; i++) fighters.add(new Fighter(helper, WakerGameTest.mirante(helper, 540 + i), i));
        long start = System.nanoTime();
        WeaverGameTest.ticks(helper, now -> {
            fighters.forEach(fighter -> fighter.tick(now));
            if (now < LIMIT && fighters.stream().anyMatch(fighter -> fighter.end == 0)) return;
            var times = fighters.stream().map(fighter -> fighter.end == 0 ? LIMIT : fighter.end).sorted().toList();
            System.out.println("MEDE luta: ticks " + times + ", mediana " + (times.get(4) + times.get(5)) / 2 + ", mortes " + fighters.stream().map(fighter -> fighter.deaths).toList() + ", acordados " + fighters.stream().filter(fighter -> fighter.woken).count());
            Map<String, Integer> wounds = new TreeMap<>();
            fighters.forEach(fighter -> fighter.wounds.forEach((cause, n) -> wounds.merge(cause, n, Integer::sum)));
            System.out.println("MEDE dano sofrido x10 " + wounds + ", maçãs " + fighters.stream().map(fighter -> fighter.eaten).toList());
            Map<Attack, Integer> attacks = new TreeMap<>();
            fighters.forEach(fighter -> fighter.attacks.forEach((kind, n) -> attacks.merge(kind, n, Integer::sum)));
            int count = attacks.values().stream().mapToInt(Integer::intValue).sum();
            System.out.println("MEDE ataques " + attacks + ", o mais comum " + Math.round(100.0 * attacks.values().stream().mapToInt(Integer::intValue).max().orElse(0) / count) + "%, Toques " + fighters.stream().map(fighter -> fighter.rings).toList() + ", calados " + fighters.stream().map(fighter -> fighter.silenced).toList());
            System.out.printf("MEDE custo: %.2f ms por tick e por luta%n", (System.nanoTime() - start) / 1e6 / now / FIGHTS);
            fighters.forEach(fighter -> WakerGameTest.close(fighter.arena, fighter.player));
            helper.succeed();
        });
    }

    private static final class Fighter {
        private final NightmareArena arena;
        private final ServerPlayer player;
        private final RandomSource random;
        private final Map<String, Integer> wounds = new TreeMap<>();
        private final Map<Attack, Integer> attacks = new TreeMap<>();
        private int end, deaths, eaten, rings, silenced, apples = 8, swing, busy, seen, bell, air;
        private boolean careless, woken, started, patient, ringing;
        private float health = 20;
        private double side = 1;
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
            WakerGameTest.wake(arena, player, now);
            if (end > 0 || now < 21) return;
            woken = player.level() != arena.level();
            if (woken || WakerGameTest.hub(arena).state() != State.FIGHTING) {
                end = now;
                return;
            }
            Waker boss = WakerGameTest.boss(arena);
            player.getFoodData().setFoodLevel(20);
            player.doTick();
            float total = player.getHealth() + player.getAbsorptionAmount();
            if (total < health) wounds.merge(boss.attack() == null ? "outro" : boss.attack().name(), Math.round((health - total) * 10), Integer::sum);
            health = total;
            if (player.isDeadOrDying()) revive();
            swing--;
            busy--;
            air--;
            if (boss.isRinging() != ringing) {
                ringing = boss.isRinging();
                seen = 0;
                careless = random.nextInt(5) == 0;
                if (ringing) rings++;
                else if (boss.isStunned()) silenced++;
            }
            if (boss.attack() != before) {
                seen = 0;
                careless = random.nextInt(5) == 0;
                side = random.nextBoolean() ? 1 : -1;
                before = boss.attack();
                if (before != null) attacks.merge(before, 1, Integer::sum);
            }
            seen++;
            if (busy <= 0) act(boss);
            // Não lê as partículas das Badaladas: quem não erra desta vez fica fora do alcance, como se mudasse de fatia.
            player.setPos(spot.add(0, before == Attack.HOURS && !careless ? 4 : air > 0 ? 1 : 0, 0));
        }

        private void revive() {
            deaths++;
            player.deathTime = 0;
            player.setPose(net.minecraft.world.entity.Pose.STANDING);
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            health = 20;
            apples = 8;
            busy = 100;
            spot = arena.at(0, 1, 9);
        }

        private void act(Waker boss) {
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
            int late = attack == null ? 0 : boss.attackTick() - WakerRules.warning(attack);
            if (boss.isRinging() || attack == Attack.SNOOZE) {
                if (seen > REACTION) strike(boss, careless ? null : bell % 2 == 0 ? WakerPart.Kind.LEFT_BELL : WakerPart.Kind.RIGHT_BELL);
                return;
            }
            if (aware && attack == Attack.WIND) {
                strike(boss, WakerPart.Kind.KEY);
                return;
            }
            if (aware && attack == Attack.HAMMER && late > 0 && air <= 0 && Math.abs(WeaverGameTest.flat(spot, boss.position()) - 0.45 * (late + 3)) < 1.2) air = 9;
            if (aware && attack == Attack.SPRING && late > -10 && late < 15) {
                go(spot.add(side * 2, 0, side));
                return;
            }
            if (aware && attack == Attack.HANDS && late > 0) {
                hands();
                return;
            }
            if (!careless) for (Entity thing : arena.level().getEntities(player, player.getBoundingBox().inflate(2.2), thing -> thing instanceof WakerBird || thing instanceof RollingGear)) {
                if (swing > 0) break;
                player.setYRot((float) (random.nextFloat() * 360));
                thing.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1);
                swing = 13;
            }
            if (attack != Attack.HOURS) strike(boss, null);
        }

        /** À frente do longo, pulando o curto. */
        private void hands() {
            Vec3 out = spot.subtract(arena.at(0, 1, 0));
            double at = Math.toDegrees(Math.atan2(out.z, out.x));
            for (var hand : arena.level().getEntitiesOfClass(ClockHand.class, player.getBoundingBox().inflate(20))) {
                double gap = WakerRules.wrap(at - (hand.getYRot() + 90));
                if (!hand.isLong()) {
                    if (Math.abs(gap) < 22 && air <= 0) air = 9;
                } else if (Math.abs(gap) < 60) {
                    double want = Math.toRadians(at + (gap >= 0 ? 6 : -6));
                    go(arena.at(3.5 * Math.cos(want), 1, 3.5 * Math.sin(want)));
                }
            }
        }

        private void go(Vec3 goal) {
            Vec3 step = goal.subtract(spot).multiply(1, 0, 1), middle = arena.at(0, 1, 0), out = spot.add(step.length() > RUN ? step.normalize().scale(RUN) : step).subtract(middle);
            spot = middle.add(out.length() > 11.5 ? out.normalize().scale(11.5) : out);
        }

        private void strike(Waker boss, WakerPart.Kind part) {
            Entity goal = part == null ? boss : WakerGameTest.part(arena, part);
            if (!player.getBoundingBox().inflate(REACH).intersects(goal.getBoundingBox())) {
                go(goal.position());
                return;
            }
            if (swing > 0 || part == null && patient && !boss.isOnBeat()) return;
            swing = 13;
            patient = random.nextBoolean();
            if (part != null && part.isBell()) bell++;
            goal.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
        }
    }
}
