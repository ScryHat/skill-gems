package com.scryhat.skillgems.mixin;

import com.scryhat.skillgems.PowerShot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Inventory.class)
abstract class PowerShotSelectionMixin {
    @Inject(method = "setSelectedSlot", at = @At("HEAD"))
    private void sg$changed(int next, CallbackInfo ci) {
        var inventory = (Inventory) (Object) this;
        if (next == inventory.getSelectedSlot() || !(inventory.player instanceof ServerPlayer player)) return;
        var current = inventory.getSelectedItem();
        if (current.is(Items.BOW) || current.is(Items.CROSSBOW)) {
            PowerShot.cancel(player);
        }
    }
}
