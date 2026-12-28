package com.scryhat.skillgems.mixin;

import com.scryhat.skillgems.Energy;
import dev.scryhat.skillgems.api.GemApi;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class BasicAttackMixin {
    @Unique private int sg$lastCharge = Integer.MIN_VALUE;

    // Called once for the primary attack, not for each sweep victim or arbitrary damage event.
    @Inject(method = "itemAttackInteraction", at = @At("HEAD"))
    private void sg$hit(Entity victim, ItemStack weapon, DamageSource source, boolean hurt, CallbackInfo ci) {
        if (hurt && victim instanceof LivingEntity target && (Object) this instanceof ServerPlayer player
                && !GemApi.allied(player, target) && Energy.unlocked(player)) {
            // A held kinetic spear may contact multiple enemies on different ticks of one use.
            if (weapon.has(DataComponents.KINETIC_WEAPON) && player.getUseItem() == weapon) {
                int start = player.tickCount - player.getTicksUsingItem();
                if (start == sg$lastCharge) return;
                sg$lastCharge = start;
            }
            Energy.of(player).basicHit(player);
        }
    }
}
