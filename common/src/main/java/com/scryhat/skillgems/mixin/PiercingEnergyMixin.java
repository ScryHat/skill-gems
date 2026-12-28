package com.scryhat.skillgems.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.scryhat.skillgems.Energy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.PiercingWeapon;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PiercingWeapon.class)
abstract class PiercingEnergyMixin {
    @WrapMethod(method = "attack")
    private void sg$pierce(LivingEntity attacker, EquipmentSlot hand, Operation<Void> call) {
        if (attacker instanceof ServerPlayer player) {
            Energy.of(player).duringAttack(new Object(), () -> call.call(attacker, hand));
        } else call.call(attacker, hand);
    }
}
