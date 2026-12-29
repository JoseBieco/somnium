package dev.somnium.forge.test;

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
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;

/** Registra no Forge os mesmos GameTests do Fabric, pela mesma lista de classes. */
@Mod(ForgeGameTests.ID)
public final class ForgeGameTests {
    static final String ID = "somnium_test";

    private record Case(GameTest info, Consumer<GameTestHelper> body) {}

    private final Map<Identifier, Case> cases = new LinkedHashMap<>();

    private static ForgeGameTests tests;

    public ForgeGameTests(FMLJavaModLoadingContext context) {
        tests = this;
        find();
        RegisterEvent.getBus(context.getModBusGroup()).addListener(event -> cases.forEach((id, test) -> event.register(Registries.TEST_FUNCTION, id, test::body)));
    }

    /** O Forge não tem evento para as instâncias de teste; o mixin chama isto antes de o registro fechar. */
    public static void registerInstances(Registry<GameTestInstance> instances, Registry<TestEnvironmentDefinition<?>> environments) {
        Holder<TestEnvironmentDefinition<?>> environment = Registry.registerForHolder(environments, Identifier.fromNamespaceAndPath(ID, "default"),
            (TestEnvironmentDefinition<?>) new TestEnvironmentDefinition.AllOf(List.of()));
        tests.cases.forEach((id, test) -> Registry.register(instances, id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
            new TestData<>(environment, ResourceKey.create(Registries.DIMENSION, Identifier.parse(test.info().dimension())),
                Identifier.fromNamespaceAndPath(ID, "empty"), test.info().maxTicks(), 0, true, Rotation.NONE, false, 1, 1, test.info().skyAccess(), 1))));
    }

    private void find() {
        try (var list = new InputStreamReader(ForgeGameTests.class.getResourceAsStream("/somnium_test_list.json"), StandardCharsets.UTF_8)) {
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
