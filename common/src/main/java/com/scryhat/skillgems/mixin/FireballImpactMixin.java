package com.scryhat.skillgems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.scryhat.skillgems.SkillGems;
import dev.scryhat.skillgems.api.GemApi;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.internals.SpellExecution;
import net.spell_engine.internals.target.EntityRelations;
import net.spell_engine.internals.target.SpellTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.spell_engine.internals.impact.SpellImpacts", remap = false)
abstract class FireballImpactMixin {
    @WrapOperation(method = "performImpact", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private static boolean sg$impact(Entity victim, ServerLevel level, DamageSource damage, float amount,
                                     Operation<Boolean> hurt, @Local(argsOnly = true) Holder<Spell> spell,
                                     @Local(argsOnly = true) SpellExecution.ImpactContext context) {
        if (!(victim instanceof LivingEntity target) || !(damage.getEntity() instanceof ServerPlayer caster)
                || context.focusMode() != SpellTarget.FocusMode.DIRECT
                || !spell.unwrapKey().map(k -> k.identifier().equals(SkillGems.FIREBALL)).orElse(false))
            return hurt.call(victim, level, damage, amount);

        // Use the provider's attack type when present, not a second damage pass.
        var fire = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                .get(Identifier.parse("damagetypes:fire_attack"));
        var source = fire.isPresent() ? new DamageSource(fire.get(), damage.getDirectEntity(), caster) : damage;
        if (GemApi.allied(caster, target)) return false;
        boolean hit = hurt.call(target, level, source, amount);
        if (hit && amount > 0 && !target.fireImmune()) target.igniteForSeconds(3);
        if (amount > 0) {
            for (var other : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2))) {
                if (other == target || other == caster || !other.isAlive() || !other.isAttackable()
                        || other.distanceToSqr(target) > 4 || GemApi.allied(caster, other)
                        || !target.hasLineOfSight(other) || !caster.canAttack(other)
                        || !EntityRelations.actionAllowed(SpellTarget.FocusMode.AREA, SpellTarget.Intent.HARMFUL, caster, other))
                    continue;
                other.hurtServer(level, source, amount * .5f);
            }
        }
        return hit;
    }
}
