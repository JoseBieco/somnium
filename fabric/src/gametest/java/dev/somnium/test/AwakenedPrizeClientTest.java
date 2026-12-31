package dev.somnium.test;

import java.util.Set;

import com.geckolib.cache.GeckoLibResources;
import dev.somnium.Somnium;
import dev.somnium.block.WeaverHeadBlock;
import dev.somnium.journal.Journal;
import dev.somnium.journal.client.JournalScreen;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import dev.somnium.travel.Clearing;
import dev.somnium.travel.SomniumSavedData;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.level.GameType;

/** Os prêmios do Desperto na tela: as estátuas da Clareira, a cabeça, o enfeite na armadura, e a página do Diário. */
public class AwakenedPrizeClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext client) {
        for (String pose : new String[] {"bogeyman", "waker", "sandman", "watchmaker", "double"})
            client.runOnClient(mc -> check(GeckoLibResources.getBakedAnimations().getAnimation(Somnium.id("entity/sleeping_statue"), new net.minecraft.resources.Identifier[0], pose) != null, "sem pose " + pose));
        client.runOnClient(mc -> {
            mc.getLanguageManager().setSelected("pt_br");
            mc.options.languageCode = "pt_br";
        });
        var loaded = client.computeOnClient(mc -> mc.reloadResourcePacks());
        client.waitFor(mc -> loaded.isDone() && mc.gui.overlay() == null, 2400);
        try (var world = client.worldBuilder().create()) {
            for (String command : new String[] {"gamerule send_command_feedback false", "gamerule spawn_mobs false"}) world.getServer().runCommand(command);
            world.getServer().runOnServer(server -> {
                var plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                var player = server.getPlayerList().getPlayers().getFirst();
                player.setGameMode(GameType.CREATIVE);
                Clearing.ensurePlaced(plane);
                SomniumSavedData.get(server).markAwakenedVictory(player.getUUID());
                player.teleportTo(plane, 0.5, 101, -1.5, Set.of(), 180, 8, true);
            });
            client.waitTicks(120);
            client.takeScreenshot("premio_estatuas");
            for (var who : dev.somnium.entity.SleepingStatue.Who.values()) {
                BlockPos spot = Clearing.statue(who);
                double far = 1 - 2.6 / Math.hypot(spot.getX(), spot.getZ());
                look(world, (spot.getX() + 0.5) * far, 101, (spot.getZ() + 0.5) * far, (float) Math.toDegrees(Math.atan2(-spot.getX(), spot.getZ())), 24);
                client.waitTicks(15);
                client.takeScreenshot("premio_estatua_" + who.name().toLowerCase(java.util.Locale.ROOT));
            }

            world.getServer().runOnServer(server -> {
                var plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                plane.setBlockAndUpdate(new BlockPos(-2, 102, 14), SomniumBlocks.AWAKENED_WEAVER_HEAD.defaultBlockState().setValue(WeaverHeadBlock.FACING, Direction.NORTH));
                plane.setBlockAndUpdate(new BlockPos(-2, 101, 14), SomniumBlocks.DREAM_STONE.defaultBlockState());
                var trim = new ArmorTrim(server.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.GOLD), server.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(ResourceKey.create(Registries.TRIM_PATTERN, Somnium.id("hour_thread"))));
                Item[][] sets = {{Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS}, {SomniumBlocks.AWAKENED_WEAVER_HEAD.asItem(), Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS}};
                EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < 2; i++) {
                    var stand = new ArmorStand(EntityTypes.ARMOR_STAND, plane);
                    stand.snapTo(0.5 + i * 1.6, 101, 14.5, 180, 0);
                    for (int k = 0; k < 4; k++) {
                        var piece = new ItemStack(sets[i][k]);
                        if (i == 0 || k > 0) piece.set(DataComponents.TRIM, trim);
                        stand.setItemSlot(slots[k], piece);
                    }
                    plane.addFreshEntity(stand);
                }
                var player = server.getPlayerList().getPlayers().getFirst();
                for (Item item : new Item[] {SomniumItems.HOUR_THREAD_TEMPLATE, SomniumBlocks.AWAKENED_WEAVER_HEAD.asItem(), SomniumItems.MUSIC_DISC_VIGIL, SomniumItems.MUSIC_DISC_INSOMNIA}) player.getInventory().add(new ItemStack(item));
            });
            look(world, 0, 101, 11.6, 0, 14);
            client.waitTicks(30);
            client.takeScreenshot("premio_itens");

            // A página: a do João Pestana e a dele, vistas; depois da vitória, a vida, a regra, a dica e a carta.
            check(page(client, world, "sandman", false).contains("João Pestana"), "João Pestana");
            String said = page(client, world, Journal.AWAKENED, true);
            check(said.contains("Desperto") && said.contains("430") && said.contains("Eram os nossos") && said.contains("as horas"), said);
        }
    }

    private static String page(ClientGameTestContext client, net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext world, String name, boolean won) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.DREAM_JOURNAL));
            if (won) Journal.fight(player, Journal.page(name));
            if (won) Journal.study(player, Journal.page(name));
            else Journal.saw(player, Journal.page(name));
        });
        client.waitTicks(10);
        client.getInput().pressKey(options -> options.keyUse);
        client.waitFor(mc -> mc.gui.screen() instanceof JournalScreen);
        client.waitTicks(12);
        if (won) for (int i = 0; i < 3; i++) { // o livro abre onde parou, no João Pestana
            client.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT);
            client.waitTicks(10);
        }
        client.waitTicks(40);
        client.takeScreenshot("premio_diario_" + name);
        String said = client.computeOnClient(mc -> mc.gui.screen().getNarrationMessage().getString());
        client.setScreen(() -> null);
        client.waitTicks(5);
        return said;
    }

    private static void look(net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext world, double x, double y, double z, float yaw, float pitch) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.teleportTo(player.level(), x, y, z, Set.of(), yaw, pitch, true);
        });
    }

    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
