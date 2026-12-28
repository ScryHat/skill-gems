package com.scryhat.skillgems.mixin;

import com.scryhat.skillgems.PowerShotArrow;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
abstract class PowerShotTrailMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void sg$trail(CallbackInfo ci) {
        var arrow = (AbstractArrow) (Object) this;
        if (!arrow.level().isClientSide() || ((PowerShotArrow) arrow).sg$charge() != 1
                || arrow.getDeltaMovement().lengthSqr() < 0.01 || arrow.isRemoved()) return;
        for (int i = 0; i < 8; i++) {
            var point = arrow.position().subtract(arrow.getDeltaMovement().scale(i / 8.0));
            var particle = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.END_ROD,
                    point.x, point.y, point.z, 0, 0, 0);
            if (particle != null) particle.scale(1.4f).setLifetime(3);
        }
    }
}
