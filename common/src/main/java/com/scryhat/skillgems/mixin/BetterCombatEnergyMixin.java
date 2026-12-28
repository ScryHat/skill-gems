package com.scryhat.skillgems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.scryhat.skillgems.Energy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.bettercombat.network.ServerNetwork", remap = false)
abstract class BetterCombatEnergyMixin {
    // Better Combat 3.2.2 calls attack for every target inside one server request.
    @WrapOperation(method = "lambda$handleAttackRequest$2", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;attack(Lnet/minecraft/world/entity/Entity;)V"))
    private static void sg$group(ServerPlayer player, Entity target, Operation<Void> call,
                                 @Share("gemAttack") LocalRef<Object> token) {
        if (token.get() == null) token.set(new Object());
        Energy.of(player).duringAttack(token.get(), () -> call.call(player, target));
    }
}
