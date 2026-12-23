package dev.somnium.test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.block.InsomniaStillness;
import dev.somnium.entity.Solidify;
import dev.somnium.item.OreGear;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.Vec3;

public class WakefulnessGameTest {
    private static void dress(ServerPlayer player) {
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(WakefulnessItems.HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(WakefulnessItems.CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(WakefulnessItems.LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(WakefulnessItems.BOOTS));
    }

    static List<Item> all() {
        return List.of(WakefulnessItems.SWORD, WakefulnessItems.PICKAXE, WakefulnessItems.AXE, WakefulnessItems.SHOVEL, WakefulnessItems.HOE, WakefulnessItems.SPEAR, WakefulnessItems.HELMET, WakefulnessItems.CHESTPLATE, WakefulnessItems.LEGGINGS, WakefulnessItems.BOOTS);
    }

    /** As 20 peças que a ferraria aceita e no que cada uma vira. */
    static Map<Item, Item> bases() {
        var bases = new LinkedHashMap<Item, Item>();
        for (OreGear gear : OreGear.ALL) {
            var pieces = new ArrayList<>(gear.tools());
            pieces.addAll(gear.armor());
            for (int i = 0; i < pieces.size(); i++) bases.put(pieces.get(i), all().get(i));
        }
        return bases;
    }

    @GameTest
    public void ferraria(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var unbreaking = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING);
        bases().forEach((from, expected) -> {
            var base = new ItemStack(from);
            base.enchant(unbreaking, 3);
            base.set(DataComponents.CUSTOM_NAME, Component.literal("Velha amiga"));
            base.setDamageValue(100);
            var menu = new SmithingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), player.blockPosition()));
            menu.getSlot(0).set(new ItemStack(SomniumItems.WAKEFULNESS_ESSENCE, 2));
            menu.getSlot(1).set(base);
            menu.getSlot(2).set(new ItemStack(SomniumItems.WAKEFULNESS_CRYSTAL, 2));
            var result = menu.getSlot(3).getItem().copy();
            helper.assertTrue(result.is(expected) && result.getDamageValue() == 100 && result.getMaxDamage() == new ItemStack(expected).getMaxDamage() && result.getEnchantments().getLevel(unbreaking) == 3 && "Velha amiga".equals(result.getHoverName().getString()),
                from + " virou " + result + " com " + result.getComponentsPatch());
            menu.getSlot(3).onTake(player, menu.getSlot(3).getItem());
            helper.assertTrue(menu.getSlot(0).getItem().getCount() == 1 && menu.getSlot(1).getItem().isEmpty() && menu.getSlot(2).getItem().getCount() == 1, "gasto errado em " + from);
        });
        for (Item diamond : List.of(Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE, Items.DIAMOND_SPEAR, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS)) {
            var menu = new SmithingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), player.blockPosition()));
            menu.getSlot(0).set(new ItemStack(SomniumItems.WAKEFULNESS_ESSENCE));
            menu.getSlot(1).set(new ItemStack(diamond));
            menu.getSlot(2).set(new ItemStack(SomniumItems.WAKEFULNESS_CRYSTAL));
            helper.assertTrue(menu.getSlot(3).getItem().isEmpty(), diamond + " ainda vira " + menu.getSlot(3).getItem());
        }
        TestPlayers.leave(player);
        helper.succeed();
    }

    static float hit(ServerPlayer player, LivingEntity victim) {
        for (int i = 0; i < 25; i++) player.doTick(); // carga cheia
        victim.damageCooldownTime = 0;
        float before = victim.getHealth();
        player.attack(victim);
        return before - victim.getHealth();
    }

    @GameTest
    public void espada(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 53);
        var player = arena.player(helper, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WakefulnessItems.SWORD));
        float pig = hit(player, arena.spawn(EntityTypes.PIG, 1, 1, 0)), phantom = hit(player, arena.spawn(EntityTypes.PHANTOM, -1, 1, 0));
        double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WakefulnessItems.AXE));
        float axePig = hit(player, arena.spawn(EntityTypes.PIG, 1, 1, 0)), axePhantom = hit(player, arena.spawn(EntityTypes.PHANTOM, -1, 1, 0));
        float spearPig = OreStrengthGameTest.stab(arena, player, WakefulnessItems.SPEAR, EntityTypes.PIG), spearPhantom = OreStrengthGameTest.stab(arena, player, WakefulnessItems.SPEAR, EntityTypes.PHANTOM);
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(Math.abs(pig - 7) < 0.01 && Math.abs(phantom - 10) < 0.01, "porco " + pig + ", Phantom " + phantom);
        helper.assertTrue(Math.abs(axePig - 9) < 0.01 && Math.abs(axePhantom - 12) < 0.01 && Math.abs(spearPig - 5) < 0.01 && Math.abs(spearPhantom - 8) < 0.01, "machado " + axePig + " e " + axePhantom + ", lança " + spearPig + " e " + spearPhantom);
        helper.assertTrue(Math.abs(speed - 1.6) < 1e-3, "velocidade " + speed);
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void vexSolido(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 54);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(2, 1, -1), arena.floor().offset(4, 4, 1))) arena.level().setBlock(pos, SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 2);
        var player = arena.player(helper, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WakefulnessItems.SWORD));
        var vex = arena.spawn(EntityTypes.VEX, 3, 2, 0);
        vex.setNoAi(true);
        int[] tick = {-10};
        float[] health = {0};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            if (now == 0) {
                helper.assertFalse(arena.level().noCollision(vex), "o teste precisa começar dentro da parede");
                hit(player, vex);
                health[0] = vex.getHealth();
            }
            boolean solid = ((Solidify) vex).somnium$isSolid();
            helper.assertTrue(solid == now < 40, "no tick " + now + ": sólido " + solid);
            if (now < 40) helper.assertTrue(arena.level().noCollision(vex) && vex.getHealth() == health[0], "no tick " + now + " em " + vex.position() + ", vida " + vex.getHealth());
            if (now < 45) return;
            TestPlayers.leave(player);
            arena.close();
            helper.succeed();
        });
    }

    @GameTest
    public void elmo(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        for (var effect : List.of(MobEffects.BLINDNESS, MobEffects.DARKNESS)) helper.assertTrue(player.addEffect(new MobEffectInstance(effect, 200)), "sem elmo");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(WakefulnessItems.HELMET));
        player.doTick();
        for (var effect : List.of(MobEffects.BLINDNESS, MobEffects.DARKNESS)) helper.assertTrue(!player.hasEffect(effect) && !player.addEffect(new MobEffectInstance(effect, 200)) && !player.hasEffect(effect), "com elmo: " + effect);
        helper.assertTrue(player.addEffect(new MobEffectInstance(MobEffects.POISON, 200)), "o elmo barrou Veneno");
        TestPlayers.leave(player);
        helper.succeed();
    }

    static float loss(ServerPlayer player, DamageSource source, float damage) {
        player.setHealth(20);
        player.damageCooldownTime = 0;
        player.hurtServer(player.level(), source, damage);
        return 20 - player.getHealth();
    }

    @GameTest
    public void peitoral(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 55);
        var player = arena.player(helper, 0, 0);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(WakefulnessItems.CHESTPLATE));
        for (int i = 0; i < 3; i++) player.doTick();
        var phantom = arena.spawn(SomniumEntities.ABYSSAL_PHANTOM, 5, 5, 0);
        var husk = arena.spawn(EntityTypes.HUSK, 5, 1, 5);
        var bolt = SomniumEntities.SAND_BOLT.create(arena.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        var sources = player.damageSources();
        float oneiric = loss(player, sources.mobAttack(phantom), 10), shot = loss(player, sources.mobProjectile(bolt, phantom), 10), eight = loss(player, sources.mobAttack(husk), 8), ten = loss(player, sources.mobAttack(husk), 10);
        float magic = loss(player, sources.indirectMagic(phantom, phantom), 10);
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(Math.abs(oneiric - eight) < 0.01 && Math.abs(shot - eight) < 0.01 && ten > eight + 0.5 && Math.abs(magic - 8) < 0.01,
            "onírico " + oneiric + ", projétil " + shot + ", 8 comuns " + eight + ", 10 comuns " + ten + ", mágico " + magic);
        helper.succeed();
    }

    @GameTest
    public void calcas(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(WakefulnessItems.LEGGINGS));
        Map.of(MobEffects.SLOWNESS, 50, MobEffects.LEVITATION, 50, MobEffects.POISON, 100).forEach((effect, expected) -> {
            player.addEffect(new MobEffectInstance(effect, 100));
            helper.assertTrue(player.getEffect(effect).getDuration() == expected, effect + ": " + player.getEffect(effect));
        });
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void botas(GameTestHelper helper) {
        helper.setBlock(1, 1, 1, SomniumBlocks.INSOMNIA_STONE);
        var player = TestPlayers.join(helper, new Vec3(1.5, 2, 1.5));
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        for (boolean boots : new boolean[] {false, true}) {
            player.setItemSlot(EquipmentSlot.FEET, boots ? new ItemStack(WakefulnessItems.BOOTS) : ItemStack.EMPTY);
            for (int i = 0; i < 70; i++) player.doTick(); // também passa a invulnerabilidade de chegada
            player.removeAllEffects();
            for (int i = 0; i < 80; i++) InsomniaStillness.tick(player);
            helper.assertTrue(player.hasEffect(MobEffects.SLOWNESS) != boots, (boots ? "com" : "sem") + " botas: " + player.getActiveEffects());
            player.setHealth(20);
            player.damageCooldownTime = 0;
            player.causeFallDamage(13, 1, player.damageSources().fall());
            helper.assertTrue(player.getHealth() == (boots ? 13 : 10), (boots ? "com" : "sem") + " botas a queda deixou " + player.getHealth());
        }
        TestPlayers.leave(player);
        helper.succeed();
    }

    /** Quarto fechado com uma luz só. O jogador fica no meio. */
    private static BlockPos room(GameTestHelper helper, int light) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 5, 4)) {
            boolean wall = pos.getX() % 4 == 0 || pos.getZ() % 4 == 0 || (pos.getY() - 1) % 4 == 0;
            helper.setBlock(pos, wall ? Blocks.STONE : Blocks.AIR);
        }
        helper.setBlock(2, 3, 2, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, light));
        return helper.absolutePos(new BlockPos(2, 2, 2));
    }

    @GameTest(maxTicks = 200)
    public void picareta(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(2.5, 2, 2.5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WakefulnessItems.PICKAXE));
        BlockPos feet = room(helper, 8), target = new BlockPos(2, 2, 4);
        var level = helper.getLevel();
        for (int i = 0; i < 3; i++) player.doTick();
        player.setOnGround(true);
        for (Block block : List.of(SomniumBlocks.INSOMNIA_STONE, SomniumBlocks.TIME_SAND, SomniumBlocks.INSOMNIA_BRICKS)) {
            helper.setBlock(target, block);
            float ours = helper.getBlockState(target).getDestroyProgress(player, level, helper.absolutePos(target));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
            float diamond = helper.getBlockState(target).getDestroyProgress(player, level, helper.absolutePos(target));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WakefulnessItems.PICKAXE));
            helper.assertTrue(block == SomniumBlocks.INSOMNIA_BRICKS ? ours == diamond && ours < 1 : ours >= 1, block + ": " + ours + ", Diamante " + diamond);
        }
        // Luz 9 na lâmpada dá 8 nos pés.
        var sequence = helper.startSequence();
        for (int light : new int[] {9, 8}) sequence.thenExecute(() -> room(helper, light)).thenWaitUntil(() -> helper.assertTrue(level.getMaxLocalRawBrightness(feet) == light - 1, "luz " + level.getMaxLocalRawBrightness(feet)))
            .thenExecute(() -> {
                player.removeAllEffects();
                helper.setBlock(target, SomniumBlocks.INSOMNIA_BRICKS);
                player.gameMode.destroyBlock(helper.absolutePos(target));
                var haste = player.getEffect(MobEffects.HASTE);
                helper.assertTrue(light == 9 ? haste == null : haste != null && haste.getDuration() == 60 && haste.getAmplifier() == 0, "luz " + (light - 1) + ": " + haste);
            });
        sequence.thenExecute(() -> TestPlayers.leave(player)).thenSucceed();
    }

    @GameTest
    public void pa(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1.5, 2, 1.5));
        BlockPos target = new BlockPos(1, 2, 3);
        player.setOnGround(true);
        for (Block block : List.of(SomniumBlocks.TIME_SAND, Blocks.DIRT)) {
            helper.setBlock(target, block);
            float[] progress = new float[2];
            for (int i = 0; i < 2; i++) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(i == 0 ? WakefulnessItems.SHOVEL : Items.DIAMOND_SHOVEL));
                progress[i] = helper.getBlockState(target).getDestroyProgress(player, helper.getLevel(), helper.absolutePos(target));
            }
            helper.assertTrue(block == Blocks.DIRT ? progress[0] == progress[1] : progress[0] >= 1, block + ": " + progress[0] + ", Diamante " + progress[1]);
        }
        TestPlayers.leave(player);
        helper.succeed();
    }

    private static boolean faster(ServerPlayer player) {
        player.doTick();
        return Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - 0.11) < 1e-4;
    }

    @GameTest(maxTicks = 300)
    public void conjunto(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(2.5, 2, 2.5));
        dress(player);
        var level = helper.getLevel();
        BlockPos feet = helper.absolutePos(new BlockPos(2, 2, 2));
        var sequence = helper.startSequence();
        for (int light : new int[] {9, 8}) sequence.thenExecute(() -> room(helper, light)).thenWaitUntil(() -> helper.assertTrue(level.getMaxLocalRawBrightness(feet) == light - 1, "luz " + level.getMaxLocalRawBrightness(feet)))
            .thenExecute(() -> helper.assertTrue(faster(player) == (light == 8), "luz " + (light - 1) + ": " + player.getAttributeValue(Attributes.MOVEMENT_SPEED)));
        sequence.thenExecute(() -> {
            player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            helper.assertFalse(faster(player), "sem as botas");
            dress(player);
            var plane = level.getServer().getLevel(Somnium.INSOMNIA_PLANE);
            BlockPos nightmare = plane.findClosestBiome3d(biome -> biome.is(Somnium.NIGHTMARE), new BlockPos(3000, 250, 3000), 1600, 32, 64).getFirst();
            player.teleportTo(plane, nightmare.getX() + 0.5, nightmare.getY(), nightmare.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
            helper.assertTrue(faster(player), "Pesadelo a céu aberto");
            TestPlayers.leave(player);
        }).thenSucceed();
    }

    @GameTest(maxTicks = 80)
    public void contraSentinela(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 56);
        var player = arena.player(helper, 10, 0);
        player.setYRot(90);
        player.setYHeadRot(90);
        var sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            for (Item weapon : List.of(WakefulnessItems.SWORD, WakefulnessItems.PICKAXE, WakefulnessItems.AXE, WakefulnessItems.SPEAR, Items.NETHERITE_SWORD)) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
                sentinel.setHealth(40);
                sentinel.damageCooldownTime = 0;
                helper.assertTrue(sentinel.isFrozen(), "precisa estar congelada");
                sentinel.hurtServer(arena.level(), player.damageSources().playerAttack(player), 10);
                helper.assertTrue(sentinel.getHealth() == (weapon == Items.NETHERITE_SWORD ? 37.5F : 30), weapon + " deixou " + sentinel.getHealth());
            }
            TestPlayers.leave(player);
            arena.close();
        }).thenSucceed();
    }

    @GameTest
    public void reparo(GameTestHelper helper) {
        for (Item item : all()) {
            var stack = new ItemStack(item);
            helper.assertTrue(stack.isValidRepairItem(new ItemStack(SomniumItems.WAKEFULNESS_CRYSTAL)) && !stack.isValidRepairItem(new ItemStack(Items.DIAMOND)), item + " aceita o reparo errado");
        }
        helper.succeed();
    }
}
