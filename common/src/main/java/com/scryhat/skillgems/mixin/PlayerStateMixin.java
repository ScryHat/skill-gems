package com.scryhat.skillgems.mixin;

import com.scryhat.skillgems.Energy;
import com.scryhat.skillgems.GemAttribute;
import com.scryhat.skillgems.Loadout;
import dev.scryhat.skillgems.api.GemApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class PlayerStateMixin implements Loadout.Holder {
    @Unique private final Loadout sg$state = new Loadout();
    @Override public Loadout sg$loadout() { return sg$state; }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void sg$read(ValueInput in, CallbackInfo ci) { sg$state.read(in); }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void sg$save(ValueOutput out, CallbackInfo ci) { sg$state.save(out); }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void sg$restore(ServerPlayer old, boolean all, CallbackInfo ci) { sg$state.restore(Loadout.of(old)); }

    @Inject(method = "tick", at = @At("TAIL"))
    private void sg$tick(CallbackInfo ci) {
        var player = (ServerPlayer)(Object)this;
        if (player.connection != null && player.isAlive()) sg$state.tick(player);
    }

    @Inject(method = "awardKillScore", at = @At("TAIL"))
    private void sg$kill(Entity victim, DamageSource source, CallbackInfo ci) {
        var player = (ServerPlayer)(Object)this;
        if (victim instanceof Enemy && victim instanceof LivingEntity mob
                && !GemApi.allied(player, mob) && Energy.unlocked(player))
            sg$state.energy.gain(player, GemAttribute.KILL);
    }
}
