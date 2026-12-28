package com.scryhat.skillgems.mixin;

import com.scryhat.skillgems.CancelPowerShot;
import com.scryhat.skillgems.SkillGems;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.spell_engine.network.Packets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "net.spell_engine.client.casting.ClientCastController", remap = false)
abstract class PowerShotCancelMixin {
    // Engine 1.10.9 normally uses CastInput for both cancellation and intentional charge release.
    @ModifyArg(method = "cancelSpellCast", at = @At(value = "INVOKE",
            target = "Lnet/spell_engine/Platform$Util;networkC2S_Send(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V"))
    private CustomPacketPayload sg$cancel(CustomPacketPayload packet) {
        return packet instanceof Packets.CastInput input && SkillGems.POWER_SHOT.equals(input.spellId())
                ? new CancelPowerShot() : packet;
    }
}
