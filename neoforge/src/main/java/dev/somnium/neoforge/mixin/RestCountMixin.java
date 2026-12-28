package dev.somnium.neoforge.mixin;

import java.util.Optional;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * O NeoForge soma 2 por tick em TIME_SINCE_REST com o relógio na velocidade normal (26.4.1.7-beta), e o ritual abriria na metade do tempo.
 * Só esse caso volta à conta do jogo base; relógio mais lento ou mais rápido continua como o NeoForge faz.
 * {@code require = 0}: se o NeoForge corrigir e reescrever esse trecho, o jogo abre mesmo assim; o teste da contagem acusa na troca de versão.
 */
@Mixin(ServerPlayer.class)
abstract class RestCountMixin {
    @WrapOperation(method = "doTick", at = @At(value = "INVOKE", target = "Ljava/util/Optional;isEmpty()Z"), require = 0)
    private boolean somnium$oneRestPerTick(Optional<Holder<WorldClock>> clock, Operation<Boolean> original) {
        return original.call(clock) || ((ServerPlayer) (Object) this).level().clockManager().getInstance(clock.get()).rate() == 1.0F;
    }
}
