package dev.somnium.test;

import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.block.DoublePlushBlockEntity;
import dev.somnium.block.PlushBlock;
import dev.somnium.block.StandingMirrorBlock;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Fotos dos prêmios do Duplo em uso. Fora da suíte. */
public class MirrorPrizeClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        BlockPos floor = new BlockPos(0, 220, 900);
        try (var world = context.worldBuilder().create()) {
            for (String rule : new String[] {"spawn_mobs false", "send_command_feedback false"}) world.getServer().runCommand("gamerule " + rule);
            world.getServer().runOnServer(server -> {
                var plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-8, 0, -8), floor.offset(8, 0, 8))) plane.setBlockAndUpdate(pos, SomniumBlocks.PALE_PANEL.defaultBlockState());
                var mirror = SomniumBlocks.STANDING_MIRROR.defaultBlockState().setValue(StandingMirrorBlock.FACING, Direction.NORTH);
                plane.setBlockAndUpdate(floor.offset(0, 1, 3), mirror);
                plane.setBlockAndUpdate(floor.offset(0, 2, 3), mirror.setValue(StandingMirrorBlock.HALF, DoubleBlockHalf.UPPER));
                var player = server.getPlayerList().getPlayers().getFirst();
                var face = ResolvableProfile.createResolved(player.getGameProfile());
                plane.setBlockAndUpdate(floor.offset(2, 1, 3), SomniumBlocks.DOUBLE_PLUSH.defaultBlockState().setValue(PlushBlock.FACING, Direction.NORTH));
                var stack = new ItemStack(SomniumBlocks.DOUBLE_PLUSH);
                stack.set(DataComponents.PROFILE, face);
                ((DoublePlushBlockEntity) plane.getBlockEntity(floor.offset(2, 1, 3))).applyComponentsFromItemStack(stack);
                for (int i = -3; i < 0; i++) plane.setBlockAndUpdate(floor.offset(i, 2, 5), SomniumBlocks.SILVER_FRAME.defaultBlockState());
                player.teleportTo(plane, 0.5, 221, 901.3, Set.of(), 0, 8, true);
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
                player.setItemInHand(InteractionHand.OFF_HAND, stack);
                player.getInventory().add(new ItemStack(SomniumBlocks.STANDING_MIRROR));
                player.getInventory().add(new ItemStack(SomniumItems.POCKET_MIRROR));
                player.getInventory().add(new ItemStack(SomniumBlocks.SILVER_FRAME));
                player.getInventory().add(new ItemStack(SomniumBlocks.DUSK_PANEL));
            });
            context.waitTicks(70);
            context.takeScreenshot("premio_espelho_perto");
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().teleportTo(server.getLevel(Somnium.INSOMNIA_PLANE), -1.2, 221, 899, Set.of(), -22, 6, true));
            context.waitTicks(25);
            context.takeScreenshot("premio_espelho_longe");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(10);
            context.takeScreenshot("premio_pelucia");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitTicks(10);
            context.takeScreenshot("premio_mochila");
            context.getInput().pressKey(options -> options.keyInventory);
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var plane = player.level();
                player.teleportTo(plane, 0.5, 221, 897.5, Set.of(), 0, 0, true);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.POCKET_MIRROR));
                var husk = EntityTypes.HUSK.create(plane, EntitySpawnReason.COMMAND);
                husk.setPos(4.5, 221, 898.5);
                plane.addFreshEntity(husk);
                husk.setTarget(player);
                player.getMainHandItem().use(plane, player, InteractionHand.MAIN_HAND);
                player.teleportTo(plane, -4.5, 221, 893.5, Set.of(), -40, 5, true);
            });
            context.waitTicks(60);
            context.takeScreenshot("premio_reflexo");
        }
    }
}
