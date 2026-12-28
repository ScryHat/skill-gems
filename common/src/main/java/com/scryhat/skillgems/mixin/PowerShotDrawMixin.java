package com.scryhat.skillgems.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.scryhat.skillgems.PowerShot;
import com.scryhat.skillgems.SkillGems;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.spell_engine.internals.casting.SpellCast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.spell_engine.internals.casting.SpellCastInteractor", remap = false)
abstract class PowerShotDrawMixin {
    @Shadow @Final private Player player;
    @Shadow public abstract void requestClear();
    @Unique private PowerShot sg$draw;

    @Inject(method = "setProcess", at = @At("TAIL"))
    private void sg$begin(SpellCast.Process process, CallbackInfo ci) {
        sg$draw = process != null && SkillGems.POWER_SHOT.equals(process.id()) && player instanceof ServerPlayer server
                ? PowerShot.begin(server) : null;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void sg$validate(CallbackInfo ci) {
        if (sg$draw != null && !sg$draw.valid()) requestClear();
    }

    @WrapMethod(method = "requestEnd")
    private void sg$release(Identifier id, SpellCast.TargetSnapshot targets, Operation<Void> original) {
        if (!SkillGems.POWER_SHOT.equals(id) || sg$draw == null) {
            original.call(id, targets);
        } else if (!sg$draw.valid()) {
            requestClear();
        } else {
            // Engine clears the process before custom delivery, so keep the original draw for this call only.
            sg$draw.release(() -> original.call(id, targets));
        }
    }
}
