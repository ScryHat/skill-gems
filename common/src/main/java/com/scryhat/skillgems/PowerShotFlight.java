package com.scryhat.skillgems;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public record PowerShotFlight(int entity, float charge) implements CustomPacketPayload {
    public static final Type<PowerShotFlight> TYPE = new Type<>(Identifier.parse("skill_gems:power_shot_flight"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PowerShotFlight> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PowerShotFlight::entity, ByteBufCodecs.FLOAT, PowerShotFlight::charge, PowerShotFlight::new);
    @Override public Type<PowerShotFlight> type() { return TYPE; }

    public static PowerShotFlight tracking(Entity entity) {
        return entity instanceof PowerShotArrow arrow && arrow.sg$charge() >= 0
                ? new PowerShotFlight(entity.getId(), arrow.sg$charge()) : null;
    }

    public void receive(Level level) {
        if (level != null && level.getEntity(entity) instanceof PowerShotArrow arrow) arrow.sg$charge(charge);
    }
}
