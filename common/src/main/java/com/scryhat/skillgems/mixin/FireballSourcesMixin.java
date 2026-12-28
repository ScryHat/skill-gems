package com.scryhat.skillgems.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.scryhat.skillgems.GemCasting;
import com.scryhat.skillgems.SkillGems;
import net.spell_engine.api.spell.container.SpellContainer;
import net.spell_engine.api.spell.container.SpellContainers;
import net.minecraft.world.entity.player.Player;
import net.spell_engine.internals.container.SpellContainerSource.SourcedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;

@Pseudo
@Mixin(targets = "net.spell_engine.internals.container.SpellContainerSource", remap = false)
abstract class FireballSourcesMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private static void sg$invalidate(Player player, CallbackInfo ci) {
        GemCasting.invalidateChangedHand(player);
    }

    @Inject(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private static void sg$filter(Player player, CallbackInfo ci, @Local(ordinal = 0) ArrayList<SourcedContainer> sources) {
        GemCasting.filter(player, sources);
    }

    // A plain weapon need not have an Engine assignment. Do not turn it into a general spell book.
    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/spell_engine/api/spell/container/SpellContainerHelper;containerFromItemStack(Lnet/minecraft/world/item/ItemStack;)Lnet/spell_engine/api/spell/container/SpellContainer;"))
    private static SpellContainer sg$weapon(SpellContainer original, Player player) {
        if (original == null || !original.isResolver()) {
            var id = GemCasting.selected(player);
            if (SkillGems.playable(id))
                return SpellContainers.forWeapon(SpellContainer.ContentType.CONTAINED, java.util.List.of(id));
        }
        return original;
    }
}
