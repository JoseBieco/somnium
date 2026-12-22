package dev.somnium.entity;

/** O Vex perde por um tempo a capacidade de atravessar blocos. Todo {@code Vex} implementa, pelo mixin. */
public interface Solidify {
    /** Se está dentro de um bloco, vai antes para o espaço livre mais próximo. Sem espaço por perto, não muda nada. */
    void somnium$solidify(int ticks);

    boolean somnium$isSolid();
}
