package dev.somnium.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Alguém com a cara, a armadura e a arma de um jogador, que nada fere nem empurra e que não vai para o disco. Só existe no
 * servidor: para o cliente é um Manequim do jogo, que já sabe mostrar a aparência de qualquer jogador.
 */
public abstract class PlayerImage extends Mannequin {
    protected final ServerPlayer owner;

    protected PlayerImage(ServerPlayer owner) {
        super(EntityTypes.MANNEQUIN, owner.level());
        this.owner = owner;
        setSilent(true);
        entityData.set(DATA_PROFILE, ResolvableProfile.createResolved(owner.getGameProfile()));
        entityData.set(DATA_PLAYER_MODE_CUSTOMISATION, owner.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION));
        setMainArm(owner.getMainArm());
        for (EquipmentSlot slot : EquipmentSlot.values()) if (slot != EquipmentSlot.BODY && slot != EquipmentSlot.SADDLE) setItemSlot(slot, owner.getItemBySlot(slot).copy());
    }

    protected boolean isOwnerHere() { return !owner.isRemoved() && owner.isAlive() && owner.level() == level(); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) { return false; }
}
