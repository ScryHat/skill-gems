package com.scryhat.skillgems;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record CleaveSwing(int entity, ItemStack weapon, float yaw, float reach) implements CustomPacketPayload {
    public static final int ARC = 160;
    public static final int IMPACT_TICK = 5;
    public static final int DURATION = 15;
    public static final Type<CleaveSwing> TYPE = new Type<>(Identifier.parse("skill_gems:cleave_swing"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CleaveSwing> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CleaveSwing::entity, ItemStack.STREAM_CODEC, CleaveSwing::weapon,
            ByteBufCodecs.FLOAT, CleaveSwing::yaw, ByteBufCodecs.FLOAT, CleaveSwing::reach, CleaveSwing::new);
    @Override public Type<CleaveSwing> type() { return TYPE; }
}
