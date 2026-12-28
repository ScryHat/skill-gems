package com.scryhat.skillgems;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CancelPowerShot() implements CustomPacketPayload {
    public static final Type<CancelPowerShot> TYPE = new Type<>(Identifier.parse("skill_gems:cancel_power_shot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CancelPowerShot> CODEC = StreamCodec.unit(new CancelPowerShot());
    @Override public Type<CancelPowerShot> type() { return TYPE; }
}
