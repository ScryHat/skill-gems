package com.scryhat.skillgems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.scryhat.skillgems.GemCasting;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.spell_engine.api.spell.Spell;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.spell_engine.internals.delivery.ProjectileLauncher", remap = false)
abstract class FireballSpawnMixin {
    @WrapOperation(method = "shootProjectile(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/spell_engine/internals/SpellExecution$ImpactContext;I)V",
            at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean sg$spawn(Level level, Entity projectile, Operation<Boolean> original,
                                    @Local(argsOnly = true) Holder<Spell> spell, @Local(argsOnly = true) LivingEntity caster,
                                    @Local(argsOnly = true) int sequence) {
        return GemCasting.spawn(spell, caster, projectile, sequence, () -> original.call(level, projectile));
    }
}
