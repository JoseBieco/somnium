package dev.somnium.neoforge.test;

import java.io.InputStreamReader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import com.google.gson.JsonParser;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registra no NeoForge os mesmos GameTests do Fabric, pela mesma lista de classes. */
@Mod(NeoGameTests.ID)
public final class NeoGameTests {
    static final String ID = "somnium_test";

    private record Case(GameTest info, Consumer<GameTestHelper> body) {}

    private final Map<Identifier, Case> cases = new LinkedHashMap<>();

    public NeoGameTests(IEventBus bus) {
        find();
        bus.addListener(RegisterEvent.class, event -> cases.forEach((id, test) -> event.register(Registries.TEST_FUNCTION, id, test::body)));
        bus.addListener(RegisterGameTestsEvent.class, event -> {
            var environment = event.registerEnvironment(Identifier.fromNamespaceAndPath(ID, "default"), new TestEnvironmentDefinition.AllOf(List.of()));
            cases.forEach((id, test) -> event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                new TestData<>(environment, ResourceKey.create(Registries.DIMENSION, Identifier.parse(test.info().dimension())),
                    Identifier.fromNamespaceAndPath(ID, "empty"), test.info().maxTicks(), 0, true, Rotation.NONE, false, 1, 1, test.info().skyAccess(), 1))));
        });
    }

    private void find() {
        try (var list = new InputStreamReader(NeoGameTests.class.getResourceAsStream("/somnium_test_list.json"), StandardCharsets.UTF_8)) {
            var names = JsonParser.parseReader(list).getAsJsonObject().getAsJsonObject("entrypoints").getAsJsonArray("fabric-gametest");
            for (var name : names) {
                if (name.getAsString().endsWith(".BootGameTest")) continue; // usa o FabricLoader
                Class<?> type = Class.forName(name.getAsString());
                Object instance = type.getConstructor().newInstance();
                var methods = new ArrayList<Method>();
                for (Class<?> at = type; at != null; at = at.getSuperclass()) methods.addAll(List.of(at.getDeclaredMethods()));
                for (var method : methods) {
                    var info = method.getAnnotation(GameTest.class);
                    if (info == null) continue;
                    var id = (type.getSimpleName() + "_" + method.getName()).replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
                    cases.put(Identifier.fromNamespaceAndPath(ID, id), new Case(info, helper -> invoke(method, instance, helper)));
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Lista de testes ilegível", e);
        }
        if (cases.isEmpty()) throw new IllegalStateException("Nenhum GameTest encontrado");
    }

    private static void invoke(Method method, Object instance, GameTestHelper helper) {
        try {
            method.invoke(instance, helper);
        } catch (InvocationTargetException e) {
            if (e.getTargetException() instanceof RuntimeException failure) throw failure;
            if (e.getTargetException() instanceof Error error) throw error;
            throw new IllegalStateException(e.getTargetException());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
