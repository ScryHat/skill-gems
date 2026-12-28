package com.scryhat.skillgems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.scryhat.skillgems.GemCasting;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.internals.SpellExecution;
import net.spell_engine.internals.casting.SpellCast;
import net.spell_engine.internals.target.SpellTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Consumer;

@Pseudo
@Mixin(targets = "net.spell_engine.internals.SpellExecution", remap = false)
abstract class FireballReleaseMixin {
    @WrapOperation(method = "performSpell", at = @At(value = "INVOKE",
            target = "Lnet/spell_engine/internals/delivery/SpellDelivery;resolveAndDeliver(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/core/Holder;Lnet/spell_engine/internals/target/SpellTarget$SearchResult;Lnet/spell_engine/internals/SpellExecution$ImpactContext;Ljava/util/function/Consumer;)Z"))
    private static boolean sg$release(Level level, LivingEntity caster, Holder<Spell> spell, SpellTarget.SearchResult targets,
                                      SpellExecution.ImpactContext context, Consumer<SpellExecution.DeliveryCompletion> completion,
                                      Operation<Boolean> original, @Local(argsOnly = true) SpellCast.Action action) {
        if (!(caster instanceof Player player)) return original.call(level, caster, spell, targets, context, completion);
        return GemCasting.release(player, spell, action, completion,
                callback -> original.call(level, caster, spell, targets, context, callback));
    }
}
