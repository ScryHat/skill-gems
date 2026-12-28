package com.scryhat.skillgems.mixin;

import com.scryhat.skillgems.SkillGems;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.spell_engine.api.spell.Spell;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.spell_engine.internals.SpellParameters", remap = false)
abstract class FireballCooldownMixin {
    // haste_affected=false alone does not exclude Spell Engine's flat cooldown deductions.
    @Inject(method = "getCooldownDuration(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ItemStack;)F",
            at = @At("HEAD"), cancellable = true)
    private static void sg$fixedCooldown(LivingEntity caster, Holder<Spell> spell, ItemStack stack,
                                         CallbackInfoReturnable<Float> ci) {
        if (spell.unwrapKey().filter(key -> SkillGems.playable(key.identifier())).isPresent()) {
            ci.setReturnValue(spell.value().cost.cooldown.duration);
        }
    }
}
