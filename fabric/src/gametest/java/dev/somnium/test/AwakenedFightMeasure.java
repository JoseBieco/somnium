package dev.somnium.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.awake.BorrowedPiece;
import dev.somnium.boss.awake.DarkDial;
import dev.somnium.boss.awake.SandTide;
import dev.somnium.boss.TemporalWeb;
import dev.somnium.boss.WeaverArena;
import dev.somnium.entity.DistortedVex;
import dev.somnium.item.WakefulnessItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

/**
 * Mede a luta com o Desperto, com o jogador de {@link WeaverFightMeasure}, que aqui também responde aos pesadelos emprestados; não faz parte da suíte. Um jogador automático desvia com reação
 * humana, erra um desvio em cinco, acerta metade das flechas e, morto, volta logo à luta. Um grupo usa Diamante com
 * Proteção IV; o outro, Vigília completa sem encantamento. O golpe da espada é o mesmo: a diferença é o bônus do chefe.
 */
public class AwakenedFightMeasure {
    private static final int FIGHTS = 10, LIMIT = 18_000;
    private static final double RUN = 0.26, SWORD_REACH = 3;

    @GameTest(maxTicks = LIMIT + 200)
    public void luta(GameTestHelper helper) {
        List<Fighter> fighters = new ArrayList<>();
        for (int i = 0; i < FIGHTS; i++) fighters.add(new Fighter(helper, NightmareArena.open(helper, 960 + i), i >= FIGHTS / 2, i));
        WeaverGameTest.ticks(helper, now -> {
            fighters.forEach(fighter -> fighter.tick(now));
            if (now < LIMIT && fighters.stream().anyMatch(fighter -> fighter.end == 0)) return;
            Map<String, Integer> deaths = new TreeMap<>();
            for (boolean wakefulness : new boolean[] {false, true}) {
                var group = fighters.stream().filter(fighter -> fighter.wakefulness == wakefulness).toList();
                List<Integer> times = new ArrayList<>(group.stream().map(fighter -> fighter.end == 0 ? LIMIT : fighter.end).toList());
                Collections.sort(times);
                System.out.println("MEDE luta " + (wakefulness ? "vigília" : "diamante") + ": minutos " + times.stream().map(t -> Math.round(t / 120.0) / 10.0).toList() + ", mortes " + group.stream().map(fighter -> fighter.deaths).toList()
                    + ", dano por espada " + Math.round(group.stream().mapToDouble(fighter -> fighter.bySword).sum() / group.size()) + " e arco " + Math.round(group.stream().mapToDouble(fighter -> fighter.byBow).sum() / group.size()));
                group.forEach(fighter -> fighter.causes.forEach((cause, n) -> deaths.merge(cause, n, Integer::sum)));
            }
            System.out.println("MEDE mortes por " + deaths);
            fighters.forEach(fighter -> System.out.println("MEDE dano sofrido x10 " + fighter.wounds + ", maçãs " + (8 - fighter.apples)));
            fighters.forEach(Fighter::close);
            helper.succeed();
        });
    }

    /** O tempo de um tick do servidor com cinco jogadores na arena, em cada pesadelo. */
    @GameTest(maxTicks = 1600)
    public void peso(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 975);
        List<ServerPlayer> players = new ArrayList<>();
        for (int i = 0; i < 5; i++) players.add(arena.player(helper, 12 * Math.cos(i * 1.25), 12 * Math.sin(i * 1.25)));
        var boss = NightmareWeaver.wake(arena.level(), arena.floor(), 1024, 1024, true);
        List<String> seen = new ArrayList<>();
        WeaverGameTest.ticks(helper, now -> {
            players.forEach(player -> player.setHealth(20));
            int step = now / 260;
            if (now % 260 == 5 && step < 5) boss.setHealth(dev.somnium.boss.AwakenedRules.floorOf(step, 1024));
            if (now % 260 == 200) seen.add((boss.borrowed() == null ? "nenhum" : boss.borrowed().getClass().getSimpleName()) + " " + Math.round(arena.level().getServer().getAverageTickTimeNanos() / 1e5) / 10.0 + " ms");
            if (now < 1300) return;
            System.out.println("MEDE peso com cinco: " + seen);
            players.forEach(TestPlayers::leave);
            arena.close();
            helper.succeed();
        });
    }

    private static final class Fighter {
        private final NightmareArena arena;
        private final ServerPlayer player;
        private final NightmareWeaver boss;
        private final RandomSource random;
        private final boolean wakefulness;
        private final Map<String, Integer> causes = new TreeMap<>(), wounds = new TreeMap<>();
        private float health = 20;
        private int end, deaths, airborne = -1, seen, swing, shot, busy, apples = 8;
        private boolean careless;
        private double bySword, byBow, side = 1;
        private NightmareWeaver.Act before = NightmareWeaver.Act.FLY;
        private Vec3 spot, threat;

        Fighter(GameTestHelper helper, NightmareArena arena, boolean wakefulness, int seed) {
            this.arena = arena;
            this.wakefulness = wakefulness;
            random = RandomSource.create(seed);
            player = arena.player(helper, 6, 0);
            boss = NightmareWeaver.wake(arena.level(), arena.floor(), 430, 430, true);
            spot = player.position();
            dress();
        }

        private void dress() {
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            if (wakefulness) {
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(WakefulnessItems.HELMET));
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(WakefulnessItems.CHESTPLATE));
                player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(WakefulnessItems.LEGGINGS));
                player.setItemSlot(EquipmentSlot.FEET, new ItemStack(WakefulnessItems.BOOTS));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WakefulnessItems.SWORD));
                return;
            }
            var protection = arena.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION);
            Map<EquipmentSlot, Item> armor = Map.of(EquipmentSlot.HEAD, Items.DIAMOND_HELMET, EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE, EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS, EquipmentSlot.FEET, Items.DIAMOND_BOOTS);
            armor.forEach((slot, item) -> {
                var stack = new ItemStack(item);
                stack.enchant(protection, 4);
                player.setItemSlot(slot, stack);
            });
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        }

        void tick(int now) {
            if (end > 0) return;
            if (!boss.isAlive()) { end = Math.max(now, 1); return; }
            player.getFoodData().setFoodLevel(20);
            player.doTick();
            float total = player.getHealth() + player.getAbsorptionAmount();
            if (total < health) {
                var last = player.getLastDamageSource();
                wounds.merge(cause(last), Math.round((health - total) * 10), Integer::sum);
            }
            health = total;
            if (player.isDeadOrDying() || player.getHealth() <= 0) die();
            if (WeaverGameTest.flat(player.position(), spot) > 2 && airborne < 0) spot = player.position(); // a Volta o levou
            move();
            fight();
        }

        private static String cause(net.minecraft.world.damagesource.DamageSource last) { return last == null ? "?" : last.is(DamageTypes.FALL) ? "queda" : last.getDirectEntity() == null ? last.getMsgId() : last.getDirectEntity().getType().toShortString(); }

        private void die() {
            deaths++;
            var last = player.getLastDamageSource();
            causes.merge(cause(last), 1, Integer::sum);
            player.deathTime = 0;
            player.setPose(net.minecraft.world.entity.Pose.STANDING);
            player.setHealth(player.getMaxHealth());
            health = 20;
            player.removeAllEffects();
            apples = 8;
            airborne = -1;
            busy = 100; // renascer e voltar
            spot = arena.at(12, 1, 0);
        }

        private void move() {
            var act = boss.act();
            if (act != before) { // um aviso novo: leva meio segundo para reagir, e às vezes nem vê
                seen = 0;
                careless = random.nextInt(5) == 0;
                side = random.nextBoolean() ? 1 : -1;
                threat = boss.position();
            }
            before = act;
            seen++;
            if (player.hasEffect(MobEffects.LEVITATION) && airborne < 0) airborne = 0;
            if (airborne >= 0) {
                airborne++;
                double height = airborne <= 40 ? airborne * 0.26 : Math.max(0, 10.4 - 0.04 * (airborne - 40) * (airborne - 40));
                player.setPos(spot.x, arena.at(0, 1, 0).y + height, spot.z);
                if (height > 0) return;
                airborne = -1;
                player.hurtServer(arena.level(), player.damageSources().fall(), 7 * (float) player.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER));
                return;
            }
            Vec3 middle = arena.at(0, 1, 0), goal = null;
            var webs = arena.level().getEntitiesOfClass(TemporalWeb.class, player.getBoundingBox().inflate(4));
            if (!careless && seen > 10 && (act == NightmareWeaver.Act.SCREAM || act == NightmareWeaver.Act.DIVE)) {
                Vec3 line = spot.subtract(threat).multiply(1, 0, 1).normalize();
                goal = spot.add(-line.z * side, 0, line.x * side);
            } else if (!careless && !webs.isEmpty() && webs.getFirst().tickCount > 10) {
                var web = webs.getFirst();
                double turn = web.isDiagonal() ? 0 : Math.PI / 4; // foge pelo vão entre os fios
                goal = web.position().add(Math.cos(turn) * 6, 0, Math.sin(turn) * 6);
            } else if (answer() != null) goal = answer();
            else if (boss.isOpen()) goal = WeaverGameTest.flat(boss.position(), spot) > 2 ? boss.position() : null;
            else if (WeaverGameTest.flat(spot, middle) < 5) goal = spot.add(spot.subtract(middle)).add(0.1, 0, 0);
            if (goal != null && busy <= 0) {
                Vec3 step = goal.subtract(spot).multiply(1, 0, 1);
                double speed = player.hasEffect(MobEffects.SLOWNESS) ? RUN * 0.7 : RUN;
                spot = spot.add(step.length() > speed ? step.normalize().scale(speed) : step);
                Vec3 out = spot.subtract(middle).multiply(1, 0, 1);
                if (out.length() > 18) spot = middle.add(out.normalize().scale(18));
            }
            boolean up = boss.borrowed() instanceof SandTide && WeaverGameTest.flat(spot, middle) < 0.6;
            if (up && !careless) SandTide.wash(arena.level(), player);
            player.setPos(spot.x, middle.y + (up ? 0.94 : 0), spot.z);
        }

        /** Para onde o pesadelo emprestado o manda. */
        private Vec3 answer() {
            if (boss.borrowed() instanceof SandTide) return arena.at(0, 1, 0).add(0.1, 0, 0);
            if (boss.borrowed() instanceof DarkDial dark) {
                Vec3 best = null;
                for (int hour = 0; hour < DarkDial.HOURS; hour++) if ((dark.mask() >> hour & 1) == 1 && (best == null || WeaverGameTest.flat(DarkDial.spot(boss, hour), spot) < WeaverGameTest.flat(best, spot))) best = DarkDial.spot(boss, hour);
                return boss.isOpen() ? boss.position() : WeaverGameTest.flat(best, spot) > 1.5 ? best : null;
            }
            if (boss.isOpen()) return null;
            return pieces().map(net.minecraft.world.entity.Entity::position).min(java.util.Comparator.comparingDouble(at -> WeaverGameTest.flat(at, spot))).filter(at -> WeaverGameTest.flat(at, spot) > 2).orElse(null);
        }

        private java.util.stream.Stream<BorrowedPiece> pieces() { return arena.level().getEntitiesOfClass(BorrowedPiece.class, new net.minecraft.world.phys.AABB(arena.floor()).inflate(30), BorrowedPiece::isPickable).stream(); }

        private void fight() {
            swing--;
            busy--;
            Vec3 look = boss.position().subtract(player.position());
            player.setYRot((float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90);
            player.setXRot(0);
            boolean needles = boss.act() == NightmareWeaver.Act.SPREAD && !careless && seen > 6 && busy <= 0;
            if (needles && !player.isUsingItem()) player.startUsingItem(InteractionHand.OFF_HAND);
            else if (!needles && player.isUsingItem() && seen > 20) player.stopUsingItem();
            if (busy > 0 || player.isUsingItem()) return;
            if (player.getHealth() < 9 && apples > 0 && !player.hasEffect(MobEffects.REGENERATION)) {
                apples--;
                busy = 32;
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0));
                return;
            }
            for (DistortedVex vex : arena.level().getEntitiesOfClass(DistortedVex.class, player.getBoundingBox().inflate(SWORD_REACH))) if (swing <= 0) { strike(vex); return; }
            for (BorrowedPiece piece : pieces().filter(piece -> player.getBoundingBox().inflate(SWORD_REACH).intersects(piece.getBoundingBox())).toList()) if (swing <= 0) {
                swing = 13;
                piece.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
                return;
            }
            if (player.getBoundingBox().inflate(SWORD_REACH).intersects(boss.getBoundingBox())) {
                shot = 0;
                if (swing <= 0) bySword += strike(boss);
                return;
            }
            if (boss.isOpen() || ++shot < 25) return; // correndo até ele, ou armando o arco
            shot = 0;
            if (random.nextBoolean()) return;
            var all = boss.all();
            var target = all.get(random.nextInt(all.size()));
            if (WeaverArena.distance(boss.center(), target.position()) > WeaverArena.REACH) return;
            var arrow = new Arrow(arena.level(), player, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
            float health = target.getHealth();
            target.hurtServer(arena.level(), arena.level().damageSources().arrow(arrow, player), (6 + random.nextInt(5)));
            if (target == boss) byBow += health - target.getHealth();
        }

        private float strike(LivingEntity victim) {
            swing = 13;
            float health = victim.getHealth();
            victim.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
            return health - victim.getHealth();
        }

        void close() {
            TestPlayers.leave(player);
            boss.discard();
            arena.close();
        }
    }
}
