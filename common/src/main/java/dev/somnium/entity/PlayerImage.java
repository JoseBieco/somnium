package dev.somnium.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.core.registries.Registries;
import dev.somnium.mixin.LivingEntityAccessor;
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
    /** Um número de flechas espetadas que nenhum outro ser tem: diz ao cliente que este Manequim não se toca. */
    private static final int INTANGIBLE = -1;

    protected final ServerPlayer owner;

    protected PlayerImage(ServerPlayer owner) {
        super(EntityTypes.MANNEQUIN, owner.level());
        this.owner = owner;
        setSilent(true);
        setArrowCount(INTANGIBLE);
        entityData.set(DATA_PROFILE, ResolvableProfile.createResolved(owner.getGameProfile()));
        entityData.set(DATA_PLAYER_MODE_CUSTOMISATION, owner.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION));
        setMainArm(owner.getMainArm());
        for (EquipmentSlot slot : EquipmentSlot.values()) if (slot != EquipmentSlot.BODY && slot != EquipmentSlot.SADDLE) setItemSlot(slot, owner.getItemBySlot(slot).copy());
    }

    /** Vale também no cliente, onde ele é um Manequim comum. */
    public static boolean isIntangible(Entity entity) { return entity instanceof Mannequin image && image.getArrowCount() == INTANGIBLE; }

    /** Um golpe em nome do dono, que não gasta a pausa entre os golpes dele. */
    protected void strike(ServerLevel level, LivingEntity target, float damage) {
        int rest = target.damageCooldownTime;
        float hit = ((LivingEntityAccessor) target).somnium$lastHurt();
        target.damageCooldownTime = 0;
        target.hurtServer(level, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.PLAYER_ATTACK), this, owner), damage);
        target.damageCooldownTime = rest;
        ((LivingEntityAccessor) target).somnium$setLastHurt(hit);
    }

    protected boolean isOwnerHere() { return !owner.isRemoved() && owner.isAlive() && owner.level() == level(); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    /** O que ele veste some com ele. */
    @Override
    protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) { return false; }
}
