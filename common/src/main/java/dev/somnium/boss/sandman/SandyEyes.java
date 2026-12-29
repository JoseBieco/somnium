package dev.somnium.boss.sandman;

/** Os olhos de uma pessoa durante a luta: quantos grãos há neles, se ela cochila e se acabou de lavá-los. */
public final class SandyEyes {
    private static final int JUMP_SAVES = 5;

    private int grains, nap, clear, helmet;
    private float budget;
    private boolean jumped;

    public int grains() { return grains; }

    public boolean isNapping() { return nap > 0; }

    public int nap() { return nap; }

    public boolean isClear() { return clear > 0; }

    /** @return se com este grão a pessoa cochilou */
    public boolean add() {
        if (isNapping() || ++grains < SandmanRules.NAP_GRAINS) return false;
        grains = helmet = 0;
        nap = SandmanRules.NAP_TICKS;
        budget = SandmanRules.NAP_DAMAGE;
        return true;
    }

    /** @return quantos grãos saíram */
    public int wash() {
        int washed = grains;
        grains = helmet = 0;
        if (washed >= SandmanRules.CLEAR_GRAINS) clear = SandmanRules.CLEAR_TICKS;
        return washed;
    }

    public void wake() { nap = 0; }

    /** Quanto deste golpe chega a quem talvez esteja cochilando. @param scale por quanto a dificuldade ainda vai multiplicá-lo */
    public float limit(float damage, float scale) {
        if (!isNapping()) return damage;
        float dealt = Math.min(damage * scale, budget);
        budget -= dealt;
        return dealt / scale;
    }

    /** @param jump se a tecla de pulo está apertada; só cada novo aperto encurta o cochilo */
    public void tick(boolean jump, boolean vigil) {
        if (isNapping()) nap = Math.max(0, nap - 1 - (jump && !jumped ? JUMP_SAVES : 0));
        jumped = jump;
        if (clear > 0) clear--;
        helmet = vigil && grains > 0 ? helmet + 1 : 0;
        if (helmet < SandmanRules.HELMET_TICKS) return;
        helmet = 0;
        grains--;
    }
}
