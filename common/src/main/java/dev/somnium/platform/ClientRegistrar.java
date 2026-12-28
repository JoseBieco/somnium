package dev.somnium.platform;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** A parte da ponte que só existe no cliente. Fica separada para o servidor dedicado nunca carregar estas classes. */
public interface ClientRegistrar {
    <T extends Entity> void renderer(EntityType<? extends T> type, EntityRendererProvider<T> provider);

    <T extends BlockEntity, S extends BlockEntityRenderState> void blockRenderer(BlockEntityType<T> type, BlockEntityRendererProvider<T, S> provider);
}
