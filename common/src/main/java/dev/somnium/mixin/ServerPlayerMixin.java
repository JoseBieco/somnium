package dev.somnium.mixin;

import java.util.OptionalInt;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.MenuProvider;
import net.minecraft.stats.Stat;
import dev.somnium.journal.JournalWatch;
import dev.somnium.journal.Journal;
import org.spongepowered.asm.mixin.Shadow;
import net.minecraft.world.entity.EntityType;
import net.minecraft.nbt.CompoundTag;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.entity.OwlWatch;
import dev.somnium.entity.OwlPerch;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.GameProfile;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.datafixers.util.Either;

import dev.somnium.Somnium;
import dev.somnium.block.InsomniaStillness;
import dev.somnium.item.CloudMantle;
import dev.somnium.item.EchoWatch;
import dev.somnium.item.OreGear;
import dev.somnium.item.TwilightWings;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.travel.Clearing;
import dev.somnium.travel.DreamTransitions;
import dev.somnium.travel.InsomniaHint;
import dev.somnium.travel.Rewind;
import dev.somnium.travel.RitualRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin extends Player implements OwlPerch {
    private ServerPlayerMixin(Level level, GameProfile profile) { super(level, profile); }

    @Shadow
    private long timeEntitySatOnShoulder;

    @Shadow
    public abstract CompoundTag getShoulderEntityLeft();

    @Shadow
    public abstract CompoundTag getShoulderEntityRight();

    @Shadow
    protected abstract void setShoulderEntityLeft(CompoundTag tag);

    @Shadow
    protected abstract void setShoulderEntityRight(CompoundTag tag);

    @Shadow
    private void respawnEntityOnShoulder(CompoundTag tag) { throw new AssertionError(); }

    @Unique
    private static final TagKey<Item> SOMNIUM$RITUAL_FOCUS = TagKey.create(Registries.ITEM, Somnium.id("ritual_focus"));

    @Unique
    private int somnium$glided;

    @Unique
    private int somnium$beatAge = -TwilightWings.BEAT_TICKS;

    @Unique
    private boolean somnium$recalled;

    @WrapMethod(method = "startSleepInBed")
    private Either<Player.BedSleepingProblem, Unit> somnium$beginRitual(AbstractBedBlock bed, BlockState state, BedRule rule, BlockPos pos,
            Operation<Either<Player.BedSleepingProblem, Unit>> original) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        // Lido antes: deitar zera esta estatística.
        int ticksSinceRest = self.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        var result = original.call(bed, state, rule, pos);
        boolean holdingFocus = self.getMainHandItem().is(SOMNIUM$RITUAL_FOCUS) || self.getOffhandItem().is(SOMNIUM$RITUAL_FOCUS);
        if (result.right().isPresent() && RitualRules.canBegin(self.level().dimension() == Level.OVERWORLD, ticksSinceRest, holdingFocus)) {
            DreamTransitions.beginRitual(self, pos);
        }
        return result;
    }

    /** Só roda quando o servidor vê o jogador sair do chão. */
    @Inject(method = "jumpFromGround", at = @At("HEAD"))
    private void somnium$launch(CallbackInfo ci) { TwilightWings.onJump((ServerPlayer) (Object) this); }

    /** Folga de poucos ticks: os pacotes não chegam no mesmo compasso em que saíram. */
    @Inject(method = "setLastClientInput", at = @At("HEAD"))
    private void somnium$beatWings(Input input, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (input.jump() && !self.getLastClientInput().jump()) OwlWatch.onJump(self, input.shift());
        if (!input.jump() || self.getLastClientInput().jump() || self.tickCount - somnium$beatAge < TwilightWings.BEAT_TICKS - 5 || !TwilightWings.canBeat(self, 2)) return;
        somnium$beatAge = self.tickCount;
        TwilightWings.onBeat(self);
    }

    @Inject(method = "disconnect()V", at = @At("HEAD"))
    private void somnium$leave(CallbackInfo ci) {
        DreamTransitions.onDisconnect((ServerPlayer) (Object) this);
        Journal.quit((ServerPlayer) (Object) this);
        EchoWatch.forget((ServerPlayer) (Object) this);
    }

    // Em doTick, e não em tick: o contador de sono sobe aqui, e o mundo checa se a noite passa antes do tick seguinte.
    @Inject(method = "doTick", at = @At("TAIL"))
    private void somnium$tickTransitions(CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        WakefulnessItems.tick(self);
        OreGear.tick(self);
        Rewind.tick(self);
        EchoWatch.tick(self);
        somnium$glided = CloudMantle.tick(self, somnium$glided);
        InsomniaStillness.tick(self);
        DreamTransitions.tick(self);
        InsomniaHint.tick(self);
        OwlWatch.tick(self);
        JournalWatch.tick(self);
        Clearing.tickStatues(self);
        Journal.tick(self);
        if (somnium$recalled) return;
        somnium$recalled = true;
        Journal.recall(self);
    }

    @Inject(method = "awardStat", at = @At("TAIL"))
    private void somnium$journalKill(Stat<?> stat, int amount, CallbackInfo ci) { Journal.onStat((ServerPlayer) (Object) this, stat); }

    @Inject(method = "openMenu", at = @At("HEAD"))
    private void somnium$journalPlace(MenuProvider menu, CallbackInfoReturnable<OptionalInt> cir) { JournalWatch.onOpen((ServerPlayer) (Object) this, menu); }

    @Unique
    private static boolean somnium$isOwl(CompoundTag tag) { return tag.read("id", EntityType.CODEC).orElse(null) == SomniumEntities.PILLOW_OWL; }

    @Inject(method = "setShoulderEntityLeft", at = @At("TAIL"))
    private void somnium$owlLeft(CompoundTag tag, CallbackInfo ci) { somnium$perch(LEFT, somnium$isOwl(tag)); }

    @Inject(method = "setShoulderEntityRight", at = @At("TAIL"))
    private void somnium$owlRight(CompoundTag tag, CallbackInfo ci) { somnium$perch(RIGHT, somnium$isOwl(tag)); }

    /** O papagaio larga o ombro a cada queda. Entre ilhas, a Coruja não vigiaria nunca: ela só sai na água e ao dormir. */
    @WrapOperation(method = "handleShoulderEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;removeEntitiesOnShoulder()V"))
    private void somnium$owlHoldsOn(ServerPlayer self, Operation<Void> original) {
        if (somnium$owls() == 0 || isInWater() || isSleeping()) {
            original.call(self);
            return;
        }
        // Um papagaio no outro ombro desce como sempre.
        if (timeEntitySatOnShoulder + 20 >= level().getGameTime()) return;
        if (!somnium$isOwl(getShoulderEntityLeft()) && !getShoulderEntityLeft().isEmpty()) {
            respawnEntityOnShoulder(getShoulderEntityLeft());
            setShoulderEntityLeft(new CompoundTag());
        }
        if (!somnium$isOwl(getShoulderEntityRight()) && !getShoulderEntityRight().isEmpty()) {
            respawnEntityOnShoulder(getShoulderEntityRight());
            setShoulderEntityRight(new CompoundTag());
        }
    }

    @Override
    public void somnium$release() {
        for (CompoundTag tag : new CompoundTag[] {getShoulderEntityLeft(), getShoulderEntityRight()}) if (somnium$isOwl(tag)) tag.putBoolean("Sitting", true);
        timeEntitySatOnShoulder = 0;
        removeEntitiesOnShoulder();
    }
}
