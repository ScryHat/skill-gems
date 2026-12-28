package com.scryhat.skillgems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.scryhat.skillgems.client.CleaveVisuals;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ArmedEntityRenderState.class)
abstract class CleaveModelMixin {
    @WrapOperation(method = "extractArmedEntityRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getItemHeldByArm(Lnet/minecraft/world/entity/HumanoidArm;)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack sg$cleaveWeapon(LivingEntity actor, HumanoidArm arm, Operation<ItemStack> original) {
        var held = original.call(actor, arm);
        return actor.getMainArm() == arm ? CleaveVisuals.weapon(actor, held) : held;
    }
}
