package dev.somnium.entity;

/** O jogador, para quem quer saber se há uma Coruja nos ombros dele. O jogo só conta isso ao cliente quando é um papagaio. */
public interface OwlPerch {
    int LEFT = 1, RIGHT = 2;

    int somnium$owls();

    void somnium$perch(int side, boolean owl);

    /** Desce do ombro e fica onde pousar. Só no servidor. */
    default void somnium$release() {}
}
