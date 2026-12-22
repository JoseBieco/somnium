package dev.somnium.platform;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** A parte da ponte que só existe no cliente. Fica separada para o servidor dedicado nunca carregar estas classes. */
public interface ClientRegistrar {
    <T extends Entity> void renderer(EntityType<? extends T> type, EntityRendererProvider<T> provider);
}
