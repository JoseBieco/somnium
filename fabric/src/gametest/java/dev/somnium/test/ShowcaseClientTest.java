package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.Somnium;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Não é teste: fotografa ícones e criaturas para o README, sobre preto e sobre branco, e docs/ferramentas/vitrine.py recorta.
 * Fica fora do fabric.mod.json; para rodar, troque a lista de fabric-client-gametest por esta classe.
 */
public class ShowcaseClientTest implements FabricClientGameTest {
    private static final int COLUMNS = 16, ROWS = 9;
    private static final String[] VANILLA = {"amethyst_shard", "bell", "book", "clock", "cobweb", "diamond_boots", "diamond_chestplate", "diamond_helmet", "diamond_leggings", "diamond_pickaxe", "diamond_sword", "elytra", "glass", "gold_nugget", "iron_chain", "phantom_membrane", "string", "crafting_table", "smithing_table"};

    private record Subject(String name, Entity entity, float blocks, float turn) {}

    private ClientGameTestContext client;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        client.runOnClient(mc -> { mc.options.guiScale().set(3); mc.resizeGui(); });
        try (var world = context.worldBuilder().adjustSettings(settings -> settings.setGenerateStructures(true)).create()) {
            for (String rule : List.of("send_command_feedback false", "spawn_mobs false", "advance_time false")) world.getServer().runCommand("gamerule " + rule);
            client.waitTicks(40);
            icons();
            creatures();
            client.runOnClient(mc -> mc.gui.setScreen(null));
            client.getInput().pressKey(options -> options.keyToggleGui);
            BlockPos[] arena = {null};
            world.getServer().runOnServer(server -> {
                var plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                var player = server.getPlayerList().getPlayers().getFirst();
                BlockPos at = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(StructureSite.structure(plane, "broken_dial")), new BlockPos(0, 100, 0), 100, false).getFirst();
                plane.getChunk(at.getX() >> 4, at.getZ() >> 4);
                arena[0] = plane.getChunk(at.getX() >> 4, at.getZ() >> 4).getStartForStructure(StructureSite.structure(plane, "broken_dial").value()).getBoundingBox().getCenter().atY(100);
                player.setGameMode(GameType.SPECTATOR);
                player.teleportTo(plane, arena[0].getX() + 5, 103, arena[0].getZ() + 17.4, java.util.Set.of(), 165, -12, true);
            });
            client.waitTicks(40);
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                var boss = NightmareWeaver.wake(server.getLevel(Somnium.INSOMNIA_PLANE), arena[0], 350, 350);
                boss.setNoAi(true);
                boss.snapTo(arena[0].getX() + 2.5, 105, arena[0].getZ() + 9, 5, 0);
                boss.yBodyRot = boss.yHeadRot = 5;
                boss.show(NightmareWeaver.Act.SPREAD);
            });
            client.waitTicks(16);
            client.takeScreenshot(TestScreenshotOptions.of("vitrine_chefe").disableCounterPrefix());
        }
    }

    private void icons() {
        var stacks = new ArrayList<ItemStack>();
        for (var item : BuiltInRegistries.ITEM) if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Somnium.MOD_ID)) stacks.add(new ItemStack(item));
        for (String name : VANILLA) stacks.add(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(name))));
        for (int i = 0; i < stacks.size(); i++) System.out.println("MEDE icone " + i / (COLUMNS * ROWS) + " " + i % (COLUMNS * ROWS) + " " + BuiltInRegistries.ITEM.getKey(stacks.get(i).getItem()));
        for (int page = 0; page * COLUMNS * ROWS < stacks.size(); page++) {
            var shown = stacks.subList(page * COLUMNS * ROWS, Math.min(stacks.size(), (page + 1) * COLUMNS * ROWS));
            sheet("icones_" + page, graphics -> {
                float cell = graphics.guiWidth() / (float) COLUMNS;
                for (int i = 0; i < shown.size(); i++) {
                    graphics.pose().pushMatrix();
                    graphics.pose().translate((i % COLUMNS + 0.5F) * cell, (i / COLUMNS + 0.5F) * cell);
                    graphics.fakeItem(shown.get(i), -8, -8);
                    graphics.pose().popMatrix();
                }
            });
        }
    }

    private void creatures() {
        var subjects = new ArrayList<Subject>();
        client.runOnClient(mc -> {
            subjects.add(subject(mc, SomniumEntities.CLOUD_ALLAY, 1.5F));
            subjects.add(subject(mc, SomniumEntities.MIST_RAM, 2.2F));
            subjects.add(subject(mc, SomniumEntities.MEMORY_FIREFLY, 1.8F));
            subjects.add(subject(mc, SomniumEntities.ABYSSAL_PHANTOM, 2.8F));
            subjects.add(subject(mc, SomniumEntities.CRAWLING_PHANTOM, 2));
            subjects.add(subject(mc, SomniumEntities.DISTORTED_VEX, 1.8F));
            subjects.add(subject(mc, SomniumEntities.PARALYSIS_SENTINEL, 3.6F));
            subjects.add(subject(mc, SomniumEntities.PENDULUM_SPECTER, 3.6F));
            subjects.add(subject(mc, SomniumEntities.NIGHTMARE_WEAVER, 6.5F));
            subjects.add(subject(mc, SomniumEntities.SLEEPWALKER, 3.4F));
            subjects.add(subject(mc, SomniumEntities.SLEEPLESS_RAM, 2.2F));
            subjects.add(subject(mc, SomniumEntities.BARK_EYE, 1.8F));
            subjects.add(subject(mc, SomniumEntities.CUCKOO, 2.4F));
            subjects.add(subject(mc, SomniumEntities.PILLOW_OWL, 1.4F));
            subjects.add(subject(mc, SomniumEntities.PATCHED_BEAR, 1.6F));
            subjects.add(subject(mc, SomniumEntities.BOGEYMAN, 6));
            subjects.add(subject(mc, SomniumEntities.WAKER, 5.5F));
        });
        for (Subject subject : subjects) portrait(subject);
        dress("vigilia", 28, dev.somnium.item.WakefulnessItems.HELMET, dev.somnium.item.WakefulnessItems.CHESTPLATE, dev.somnium.item.WakefulnessItems.LEGGINGS, dev.somnium.item.WakefulnessItems.BOOTS, dev.somnium.item.WakefulnessItems.SWORD);
        for (var gear : dev.somnium.item.OreGear.ALL) dress(gear.name, 28, gear.helmet, gear.chestplate, gear.leggings, gear.boots, gear.sword);
        dress("manto", 150, null, SomniumItems.CLOUD_MANTLE, null, null, null);
        dress("asas", 150, null, SomniumItems.TWILIGHT_WINGS, null, null, null);
    }

    private void dress(String name, float turn, net.minecraft.world.item.Item... worn) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        Entity[] player = {null};
        client.runOnClient(mc -> {
            for (int i = 0; i < slots.length; i++) mc.player.setItemSlot(slots[i], worn[i] == null ? ItemStack.EMPTY : new ItemStack(worn[i]));
            player[0] = mc.player;
        });
        portrait(new Subject(name, player[0], 2.6F, turn));
    }

    private static Subject subject(Minecraft mc, EntityType<?> type, float blocks) {
        Entity entity = type.create(mc.level, EntitySpawnReason.COMMAND);
        entity.setId(-1000 - BuiltInRegistries.ENTITY_TYPE.getId(type));
        entity.setPos(mc.player.position());
        return new Subject(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(), entity, blocks, 28);
    }

    /** Fotografa um ser de três quartos; {@code blocks} é quantos blocos cabem na altura da foto. */
    private void portrait(Subject subject) {
        sheet("ser_" + subject.name, graphics -> {
            EntityRenderer<? super Entity, ?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(subject.entity);
            EntityRenderState state = renderer.createRenderState(subject.entity, 1);
            state.shadowPieces.clear();
            state.lightCoords = 15728880;
            if (state instanceof LivingEntityRenderState living) {
                living.bodyRot = 180 + subject.turn;
                living.yRot = 0;
                living.xRot = 0;
            }
            var tilt = new Quaternionf().rotateX((float) Math.toRadians(-12));
            var turn = new Quaternionf().rotateZ((float) Math.PI).mul(tilt);
            graphics.entity(state, graphics.guiHeight() / subject.blocks, new Vector3f(0, state.boundingBoxHeight / 2, 0), turn, tilt, 0, 0, graphics.guiWidth(), graphics.guiHeight());
        });
    }

    private void sheet(String name, java.util.function.Consumer<GuiGraphicsExtractor> painter) {
        for (int color : new int[] {0xFF000000, 0xFFFFFFFF}) {
            client.runOnClient(mc -> mc.gui.setScreen(new Screen(Component.empty()) {
                @Override
                public void extractBackground(GuiGraphicsExtractor graphics) { graphics.fill(0, 0, width, height, color); }

                @Override
                public void extractRenderState(GuiGraphicsExtractor graphics) {
                    graphics.fill(0, 0, width, height, color);
                    painter.accept(graphics);
                }

                @Override
                public boolean isPauseScreen() { return false; }
            }));
            client.waitTicks(2);
            client.takeScreenshot(TestScreenshotOptions.of(name + (color == 0xFF000000 ? "_preto" : "_branco")).disableCounterPrefix());
        }
    }
}
