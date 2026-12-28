package net.fabricmc.fabric.api.gametest.v1;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Só para o NeoForge rodar os testes escritos para o Fabric: mesmo nome, membros que usamos e padrões iguais. Nunca entra no jar. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GameTest {
    String dimension() default "minecraft:overworld";

    int maxTicks() default 20;

    boolean skyAccess() default false;
}
