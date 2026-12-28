package dev.somnium.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import dev.somnium.block.GiantLampBlock;
import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanRules;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.GrabbingArm;
import dev.somnium.boss.bogeyman.Hideout;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.boss.bogeyman.RoomLayout;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

/**
 * Mede a luta com o Bicho-Papão; não faz parte da suíte. Diamante sem encantamento, meio segundo de reação e um erro em
 * cinco. Acende abajures quando ele se esconde, tranca o armário certo metade das vezes e o atrai para a luz.
 */
public class BogeymanFightMeasure {
    private static final int FIGHTS = 10, LIMIT = 9_000, REACTION = 10;
    private static final double RUN = 0.26, SWORD_REACH = 3, HAND_REACH = 3.5;

    @GameTest(maxTicks = LIMIT + 200)
    public void luta(GameTestHelper helper) {
        List<Fighter> fighters = new ArrayList<>();
        for (int i = 0; i < FIGHTS; i++) fighters.add(new Fighter(helper, BogeymanGameTest.room(helper, 400 + i), i));
        long[] start = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now < 60) return; // a luz assenta
            if (now == 60) start[0] = System.nanoTime();
            fighters.forEach(fighter -> fighter.tick(now - 60));
            if (now < LIMIT && fighters.stream().anyMatch(fighter -> fighter.end == 0)) return;
            var times = fighters.stream().map(fighter -> fighter.end == 0 ? LIMIT : fighter.end).sorted().toList();
            System.out.println("MEDE luta: ticks " + times + ", mediana " + (times.get(4) + times.get(5)) / 2 + ", mortes " + fighters.stream().map(fighter -> fighter.deaths).toList());
            double lit = fighters.stream().mapToDouble(fighter -> fighter.inLight).sum(), all = fighters.stream().mapToDouble(fighter -> fighter.dealt).sum();
            System.out.println("MEDE dano na luz ou atordoado " + Math.round(100 * lit / all) + "%, portas trancadas " + fighters.stream().map(fighter -> fighter.shut).toList() + ", abajures acesos " + fighters.stream().map(fighter -> fighter.lamps).toList());
            Map<String, Integer> wounds = new TreeMap<>();
            fighters.forEach(fighter -> fighter.wounds.forEach((cause, n) -> wounds.merge(cause, n, Integer::sum)));
            System.out.println("MEDE dano sofrido x10 " + wounds + ", maçãs " + fighters.stream().map(fighter -> fighter.eaten).toList());
            // Os ticks correm sem espera: o tempo total é o custo. Inclui os jogadores automáticos.
            System.out.printf("MEDE custo: %.2f ms por tick e por quarto%n", (System.nanoTime() - start[0]) / 1e6 / (now - 60) / FIGHTS);
            Map<Attack, Integer> attacks = new TreeMap<>();
            fighters.forEach(fighter -> fighter.attacks.forEach((kind, n) -> attacks.merge(kind, n, Integer::sum)));
            int count = attacks.values().stream().mapToInt(Integer::intValue).sum();
            System.out.println("MEDE ataques " + attacks + ", o mais comum " + Math.round(100.0 * attacks.values().stream().mapToInt(Integer::intValue).max().orElse(0) / count) + "%, Coragem em " + Math.round(100.0 * fighters.stream().mapToInt(fighter -> fighter.brave).sum() / times.stream().mapToInt(Integer::intValue).sum()) + "% do tempo");
            fighters.forEach(Fighter::close);
            helper.succeed();
        });
    }

    private static final class Fighter {
        private final NightmareArena arena;
        private final ServerPlayer player;
        private final RandomSource random;
        private final Map<String, Integer> wounds = new TreeMap<>();
        private final Map<Attack, Integer> attacks = new TreeMap<>();
        private int brave, end, deaths, eaten, apples = 8, swing, busy, seen, held, peeked, shut, lamps;
        private boolean careless, willHold;
        private float health = 20;
        private double dealt, inLight, side = 1;
        private Attack before;
        private Vec3 spot;

        Fighter(GameTestHelper helper, NightmareArena arena, int seed) {
            this.arena = arena;
            random = RandomSource.create(seed);
            player = arena.player(helper, 0, 5);
            spot = player.position();
            if (System.getenv("COM_URSINHO") != null) {
                var bear = arena.spawn(dev.somnium.registry.SomniumEntities.PATCHED_BEAR, 2, 1, 5);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(dev.somnium.registry.SomniumBlocks.DREAM_WOOL));
                bear.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        }

        void tick(int now) {
            if (end > 0) return;
            if (now == 0) BogeymanGameTest.wind(arena, player);
            Bogeyman boss = BogeymanGameTest.box(arena).boss();
            if (boss == null || !boss.isAlive()) {
                end = Math.max(now, 1);
                return;
            }
            player.getFoodData().setFoodLevel(20);
            player.doTick();
            float total = player.getHealth() + player.getAbsorptionAmount();
            if (total < health) wounds.merge(boss.attack() == null ? "outro" : boss.attack().name(), Math.round((health - total) * 10), Integer::sum);
            health = total;
            if (player.isDeadOrDying()) revive();
            swing--;
            busy--;
            if (boss.attack() != before) { // um aviso novo
                seen = 0;
                careless = random.nextInt(5) == 0;
                side = random.nextBoolean() ? 1 : -1;
                before = boss.attack();
                if (before != null) attacks.merge(before, 1, Integer::sum);
            }
            seen++;
            if (player.hasEffect(SomniumEffects.COURAGE)) brave++;
            var arm = arena.level().getEntitiesOfClass(GrabbingArm.class, player.getBoundingBox().inflate(1.5)).stream().filter(GrabbingArm::isHolding).findFirst().orElse(null);
            if (arm != null) { // arrastado: anda com o braço, e bate nele se não errou desta vez
                spot = spot.add(player.getDeltaMovement().multiply(1, 0, 1));
                if (held++ > REACTION && !careless) arm.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
            } else {
                held = 0;
                if (busy <= 0) act(boss);
            }
            player.setPos(spot);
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

        private void act(Bogeyman boss) {
            if (player.getHealth() < 9 && apples > 0 && !player.hasEffect(MobEffects.REGENERATION)) {
                apples--;
                eaten++;
                busy = 32;
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0));
                return;
            }
            Attack attack = boss.attack();
            boolean aware = !careless && seen > REACTION && attack != null && boss.attackTick() <= BogeymanRules.warning(attack) + 8;
            Hideout from = boss.inside();
            Vec3 threat = from == null ? boss.position() : from.mouth();
            if (from != null && from.isPeeking() && attack == null) {
                if (peeked++ == 0) willHold = random.nextBoolean();
            } else if (from != null && from.isPeeking() && attack == Attack.SEEK) { // achar o verdadeiro entre cinco leva mais
                if (peeked++ == 0) willHold = random.nextBoolean();
            } else peeked = 0;
            if (from != null && willHold && peeked > REACTION && !from.isShut()) {
                if (WeaverGameTest.flat(spot, threat) > 1.5) go(threat);
                else if (seen % 4 == 0) {
                    from.hold(player);
                    if (from.isShut()) shut++;
                }
                return;
            }
            int late = boss.attackTick() - (attack == null ? 0 : BogeymanRules.warning(attack));
            // Os que caem do alto: sai da sombra depois que ela para.
            if (!careless && (attack == Attack.JACK && late > -6 + REACTION / 2 && late < 16 || attack == Attack.CEILING && late > 48 && late < 72)) {
                Vec3 away = attack == Attack.CEILING ? spot.subtract(boss.position()).multiply(1, 0, 1) : spot.subtract(arena.at(0, 1, 0)).multiply(-1, 0, -1);
                go(spot.add((away.length() < 0.1 ? new Vec3(1, 0, 0) : away.normalize()).scale(5)));
                return;
            }
            if (!careless && attack == Attack.HANGERS && late > -8 && late < 30 || attack == Attack.SEEK && !careless && late > 15) {
                Vec3 line = spot.subtract(threat).multiply(1, 0, 1).normalize();
                go(spot.add(-line.z * side * 3, 0, line.x * side * 3));
                return;
            }
            if (aware && attack == Attack.LUNGE) {
                Vec3 line = spot.subtract(threat).multiply(1, 0, 1).normalize();
                go(spot.add(-line.z * side * 3, 0, line.x * side * 3));
                return;
            }
            if (aware && attack == Attack.SWEEP) {
                go(spot.add(spot.subtract(threat).multiply(1, 0, 1).normalize().scale(4)));
                return;
            }
            boolean lit = arena.level().getBrightness(LightLayer.BLOCK, boss.blockPosition()) >= BogeymanRules.LIT || boss.isStunned();
            if (from == null && player.getBoundingBox().inflate(SWORD_REACH).intersects(boss.getBoundingBox())) strike(boss, lit);
            BlockPos dark = lamp(false), bright = lamp(true);
            if (from == null && lit) {
                if (WeaverGameTest.flat(spot, threat) > 2.5) go(threat);
            } else if (dark != null && (from != null || bright == null)) {
                Vec3 at = Vec3.atBottomCenterOf(dark);
                if (WeaverGameTest.flat(spot, at) > HAND_REACH - 1) go(at);
                else {
                    GiantLampBlock.set(arena.level(), dark, true);
                    lamps++;
                    busy = 5;
                }
            } else if (from == null && bright != null) { // fica junto da luz, para ele vir
                if (WeaverGameTest.flat(spot, Vec3.atBottomCenterOf(bright)) > 2.5) go(Vec3.atBottomCenterOf(bright));
            }
        }

        private BlockPos lamp(boolean lit) {
            var box = BogeymanGameTest.box(arena);
            return RoomLayout.LAMPS.stream().map(box::at).filter(pos -> arena.level().getBlockState(pos).getValue(GiantLampBlock.LIT) == lit).min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(spot))).orElse(null);
        }

        /** Anda contornando a cama. */
        private void go(Vec3 goal) {
            Vec3 step = goal.subtract(spot).multiply(1, 0, 1);
            Vec3 next = spot.add(step.length() > RUN ? step.normalize().scale(RUN) : step), middle = arena.at(0, 1, 0);
            double x = Math.clamp(next.x - middle.x, -12, 12), z = Math.clamp(next.z - middle.z, -12, 12);
            if (Math.abs(x) < 4 && z < -2.5) {
                x = Math.abs(spot.x - middle.x) >= 4 ? Math.copySign(4, x) : x;
                z = Math.abs(spot.x - middle.x) >= 4 ? Math.min(-2.5, spot.z - middle.z + RUN) : -2.5;
                if (z == -2.5 && goal.z < middle.z) x = spot.x - middle.x + Math.copySign(RUN, goal.x - middle.x);
            }
            spot = new Vec3(middle.x + x, middle.y, middle.z + z);
        }

        private void strike(Bogeyman boss, boolean lit) {
            if (swing > 0) return;
            swing = 13;
            float before = boss.getHealth();
            boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
            dealt += before - boss.getHealth();
            if (lit) inLight += before - boss.getHealth();
        }

        void close() {
            BogeymanGameTest.close(arena, player);
        }
    }
}
