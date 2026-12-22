package dev.somnium.time;

import java.util.function.Predicate;

import net.minecraft.world.entity.Entity;

/** Esfera em que o tempo corre em outra velocidade. Fator 1 é o normal, 0 é parado. */
public record TimeZone(double radius, double entityFactor, double projectileFactor, Predicate<Entity> affects) {}
