package dev.somnium.test;

import java.util.List;

import dev.somnium.block.DoublePlushBlockEntity;
import dev.somnium.block.StandingMirrorBlock;
import dev.somnium.entity.Reflection;
import dev.somnium.item.OreGear;
import dev.somnium.item.PocketMirror;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import dev.somnium.travel.SomniumSavedData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Os blocos da Casa do Lago e o que O Duplo deixa. */
public class MirrorPrizeGameTest {
    @GameTest
    public void blocosDaCasa(GameTestHelper helper) {
        ItemStack pale = new ItemStack(SomniumBlocks.DREAM_PLANKS), dark = new ItemStack(SomniumBlocks.PARALYSIS_PLANKS), ingot = new ItemStack(OreGear.LUNARITE.ingot), glass = new ItemStack(Items.GLASS);
        WoodGameTest.craft(helper, 3, 3, List.of(pale, ingot, pale, pale, glass, pale, pale, pale, pale), SomniumBlocks.SILVER_FRAME, 8);
        WoodGameTest.craft(helper, 3, 3, List.of(pale, pale, pale, pale, ingot, pale, pale, pale, pale), SomniumBlocks.PALE_PANEL, 8);
        WoodGameTest.craft(helper, 3, 3, List.of(dark, dark, dark, dark, ingot, dark, dark, dark, dark), SomniumBlocks.DUSK_PANEL, 8);
        helper.succeed();
    }

    /** O Espelho de Pé cai inteiro e solta um só, quebrado por qualquer metade. */
    @GameTest
    public void espelhoDePe(GameTestHelper helper) {
        for (int i = 0; i < 2; i++) {
            BlockPos foot = new BlockPos(1 + i * 4, 2, 2);
            var lower = SomniumBlocks.STANDING_MIRROR.defaultBlockState();
            helper.setBlock(foot, lower);
            helper.setBlock(foot.above(), lower.setValue(StandingMirrorBlock.HALF, DoubleBlockHalf.UPPER));
            helper.getLevel().destroyBlock(helper.absolutePos(i == 0 ? foot : foot.above()), true);
        }
        helper.runAfterDelay(5, () -> {
            for (int i = 0; i < 2; i++) {
                BlockPos foot = new BlockPos(1 + i * 4, 2, 2);
                helper.assertBlockNotPresent(SomniumBlocks.STANDING_MIRROR, foot);
                helper.assertBlockNotPresent(SomniumBlocks.STANDING_MIRROR, foot.above());
                helper.assertItemEntityCountIs(SomniumBlocks.STANDING_MIRROR.asItem(), foot, 2, 1);
            }
            helper.succeed();
        });
    }

    private static String share(ServerPlayer player) {
        var bag = player.getInventory();
        int moon = bag.countItem(OreGear.LUNARITE.ingot), dusk = bag.countItem(OreGear.UMBRITE.ingot);
        return "" + bag.countItem(SomniumItems.POCKET_MIRROR) + bag.countItem(SomniumBlocks.STANDING_MIRROR.asItem()) + bag.countItem(SomniumBlocks.DOUBLE_PLUSH.asItem()) + (moon >= 2 && moon <= 4 && dusk >= 2 && dusk <= 4) + " ";
    }

    /** Cada um tira do fecho a sua parte, uma vez só. Tocar para receber não recomeça a luta. */
    @GameTest(maxTicks = 100)
    public void premioDeCadaUm(GameTestHelper helper) {
        var arena = DoubleGameTest.room(helper, 886);
        var first = arena.player(helper, 0, 6);
        var second = arena.player(helper, 4, 6);
        BlockPos clasp = arena.floor().above();
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now > 40) return;
            first.setHealth(20);
            second.setHealth(20);
            DoubleGameTest.wake(arena, first, now);
            if (now == 26) {
                DoubleGameTest.boss(arena).setHealth(1);
                DoubleGameTest.hit(arena, first, 200);
            }
            if (now == 30) {
                SandmanGameTest.use(arena, first, clasp);
                SandmanGameTest.use(arena, first, clasp);
                log.append(share(first)).append(share(second));
                SandmanGameTest.use(arena, second, clasp);
                log.append(share(second)).append(DoubleGameTest.hub(arena).state()).append(' ');
            }
            if (now != 40) return;
            var plush = first.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(SomniumBlocks.DOUBLE_PLUSH.asItem())).findFirst().orElse(ItemStack.EMPTY);
            var face = plush.get(DataComponents.PROFILE);
            log.append(face != null && face.partialProfile().id().equals(first.getUUID())).append(AdvancementGameTest.has(first, "self_control")).append(AdvancementGameTest.has(second, "self_control"))
                .append(SomniumSavedData.get(arena.level().getServer()).hasBeatenDouble(first.getUUID())).append(' ').append(JournalGameTest.boss(first, "the_double"));
            DoubleGameTest.close(arena, first, second);
            helper.assertTrue(log.toString().equals("111true 000false 111true RESTING truetruetruetrue lutou, STUDIED"), log.toString());
            helper.succeed();
        });
    }

    /** Posta e quebrada, a pelúcia continua com a cara de quem a ganhou. */
    @GameTest
    public void pelucaGuardaACara(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new net.minecraft.world.phys.Vec3(1.5, 2, 1.5));
        BlockPos pos = new BlockPos(4, 2, 4);
        var stack = new ItemStack(SomniumBlocks.DOUBLE_PLUSH);
        stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        helper.setBlock(pos, SomniumBlocks.DOUBLE_PLUSH);
        var plush = (DoublePlushBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        plush.applyComponentsFromItemStack(stack);
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        helper.runAfterDelay(3, () -> {
            var found = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(pos)).inflate(2));
            boolean kept = found.size() == 1 && found.getFirst().getItem().get(DataComponents.PROFILE) instanceof ResolvableProfile face && face.partialProfile().id().equals(player.getUUID());
            TestPlayers.leave(player);
            helper.assertTrue(kept, "caiu " + found);
            helper.succeed();
        });
    }

    private static Mob mob(NightmareArena arena, net.minecraft.world.entity.EntityType<? extends Mob> type, double x, double z) {
        Mob mob = type.create(arena.level(), EntitySpawnReason.COMMAND);
        mob.setPos(arena.at(x, 1, z));
        mob.setPersistenceRequired();
        arena.level().addFreshEntity(mob);
        return mob;
    }

    private static List<Reflection> left(NightmareArena arena) { return DoubleGameTest.all(arena, Reflection.class); }

    /** Quem perseguia o dono ataca o reflexo, que não sente nem larga o que veste; no fim volta ao dono. Quem não o perseguia fica como está. */
    @GameTest(maxTicks = 300)
    public void espelhoDeBolso(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 887);
        var player = arena.player(helper, 0, 0);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.POCKET_MIRROR));
        var hunter = mob(arena, EntityTypes.HUSK, 0, 5);
        var idle = mob(arena, EntityTypes.HUSK, 8, 8);
        idle.setNoAi(true);
        hunter.setTarget(player);
        var log = new StringBuilder();
        float[] least = {20};
        WeaverGameTest.ticks(helper, now -> {
            if (now > 200) return;
            if (now == 5) {
                var mirror = player.getMainHandItem();
                mirror.use(arena.level(), player, InteractionHand.MAIN_HAND);
                log.append(mirror.getDamageValue()).append(player.getCooldowns().isOnCooldown(mirror)).append(left(arena).size()).append(' ');
                player.setPos(arena.at(-4, 1, -10));
                player.setHealth(20);
            }
            if (now == 100) {
                var image = left(arena).getFirst();
                log.append(hunter.getTarget() == image).append(idle.getTarget() == null).append(hunter.distanceTo(image) < 2.5).append(image.getHealth() == image.getMaxHealth()).append(image.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE)).append(' ');
            }
            if (now > 5 && now < 5 + PocketMirror.LAST_TICKS) least[0] = Math.min(least[0], player.getHealth());
            if (now != 200) return;
            int armor = DoubleGameTest.all(arena, ItemEntity.class).size();
            log.append(left(arena).size()).append(armor).append(hunter.getTarget() == player);
            hunter.discard();
            idle.discard();
            TestPlayers.leave(player);
            helper.assertTrue(log.toString().equals("1true1 truetruetruetruetrue 00true") && least[0] == 20, log + ", vida " + least[0]);
            helper.succeed();
        });
    }

    /** Chefe não se engana, e quem sai do Plano leva o reflexo. */
    @GameTest(maxTicks = 100)
    public void espelhoNaoEnganaChefe(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 888);
        var player = arena.player(helper, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.POCKET_MIRROR));
        var boss = mob(arena, dev.somnium.registry.SomniumEntities.BOGEYMAN, 0, 8);
        boss.setNoAi(true);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now > 40) return;
            if (now == 5) {
                boss.setTarget(player);
                player.getMainHandItem().use(arena.level(), player, InteractionHand.MAIN_HAND);
            }
            if (now == 25) {
                log.append(left(arena).size()).append(boss.getTarget() == player);
                player.setHealth(0);
            }
            if (now != 40) return;
            log.append(left(arena).size());
            boss.discard();
            TestPlayers.leave(player);
            helper.assertTrue(log.toString().equals("1true0"), log.toString());
            helper.succeed();
        });
    }

    /** O reflexo nasce em cima do dono: a mira passa por ele, no servidor e no cliente, que só o conhece como Manequim. Dispensador não o veste. */
    @GameTest
    public void reflexoNaoTapaAMira(GameTestHelper helper) {
        var player = TestPlayers.join(helper, helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        var image = new Reflection(player);
        var seen = EntityTypes.MANNEQUIN.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        boolean plain = seen.isPickable();
        seen.getEntityData().assignValues(image.getEntityData().getNonDefaultValues());
        String log = plain + " " + image.isPickable() + seen.isPickable() + image.canEquipWithDispenser(new ItemStack(Items.IRON_HELMET));
        TestPlayers.leave(player);
        helper.assertTrue(log.equals("true falsefalsefalse"), log);
        helper.succeed();
    }
}
