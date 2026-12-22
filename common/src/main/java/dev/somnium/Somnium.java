package dev.somnium;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.somnium.platform.Registrar;
import net.minecraft.resources.Identifier;

public final class Somnium {
    public static final String MOD_ID = "somnium";
    public static final Logger LOG = LoggerFactory.getLogger("Somnium");

    private Somnium() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init(Registrar registrar) {
    }
}
