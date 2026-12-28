package com.scryhat.skillgems.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.scryhat.skillgems.PowerShotArrow;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
abstract class PowerShotArrowMixin implements PowerShotArrow {
    @Unique private float sg$powerShot = -1;
    @Unique private static final String GEM_KEY = "skill_gems:power_shot";

    @Override public void sg$charge(float value) { sg$powerShot = value; }
    @Override public float sg$charge() { return sg$powerShot; }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void sg$save(ValueOutput out, CallbackInfo ci) {
        if (sg$charge() >= 0) out.putFloat(GEM_KEY, sg$charge());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void sg$load(ValueInput in, CallbackInfo ci) {
        float charge = in.getFloatOr(GEM_KEY, -1f);
        sg$charge(charge >= 0 && charge <= 1 ? charge : -1f);
    }

    @ModifyReturnValue(method = "getDefaultGravity", at = @At("RETURN"))
    private double sg$drop(double gravity) {
        return sg$charge() < 0 ? gravity : gravity * (1 - 0.5 * sg$charge());
    }

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean sg$impact(Entity target, DamageSource source, float vanilla, Operation<Boolean> hurt,
                              @Local(argsOnly = true) EntityHitResult hit, @Local double arrowDamage) {
        float charge = sg$charge();
        if (charge < 0) return hurt.call(target, source, vanilla);
        var weapon = ((AbstractArrow) (Object) this).getWeaponItem();
        // Vanilla multiplies by current speed then rounds up. Use the original weapon speed so
        // faster flight doesn't also increase damage, and retain fractional charge and enchantments.
        float amount = (float) arrowDamage * PowerShotArrow.speed(weapon != null && weapon.is(Items.CROSSBOW), 0)
                * (1.25f + charge);
        if (PowerShotArrow.headshot(hit)) amount *= 1.25f;
        return hurt.call(target, source, amount);
    }
}
