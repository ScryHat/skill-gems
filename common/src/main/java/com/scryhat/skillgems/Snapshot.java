package com.scryhat.skillgems;

import dev.scryhat.skillgems.api.GemApi;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

public record Snapshot(int quarters, List<Entry> skills) implements CustomPacketPayload {
    public record Entry(Identifier id, Identifier weapons, boolean affordable) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
                Identifier.STREAM_CODEC, Entry::id, Identifier.STREAM_CODEC, Entry::weapons,
                ByteBufCodecs.BOOL, Entry::affordable, Entry::new);

        boolean accepts(ItemStack stack) {
            return stack.is(TagKey.create(Registries.ITEM, weapons));
        }
    }

    public static final Type<Snapshot> TYPE = new Type<>(SkillGems.id("loadout"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Snapshot> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Snapshot::quarters,
            Entry.CODEC.apply(ByteBufCodecs.list(4)), Snapshot::skills, Snapshot::new);
    private static final Snapshot EMPTY = new Snapshot(-1, List.of());
    private static WeakReference<Player> recipient = new WeakReference<>(null);
    private static Snapshot client = EMPTY;

    @Override public Type<Snapshot> type() { return TYPE; }

    public void receive(Player player) {
        recipient = new WeakReference<>(player);
        client = this;
    }

    public static Snapshot of(Player player) {
        if (player instanceof ServerPlayer server) return create(server, GemApi.mask(server), 0);
        return recipient.get() == player ? client : EMPTY;
    }

    static Snapshot create(ServerPlayer player, int mask, int quarters) {
        if (!GemApi.unlocked(mask, 0) || player.isSpectator() || !player.isAlive()) return EMPTY;
        var entries = new ArrayList<Entry>(4);
        for (int i = 0; i < 4; i++) {
            if (!GemApi.unlocked(mask, i)) continue;
            var id = GemApi.skill(GemApi.of(player).getItem(i));
            if (!SkillGems.playable(id)) continue;
            var def = Rules.of(player).active(id);
            if (def != null) entries.add(new Entry(id, def.weapons().orElseThrow(),
                    Energy.of(player).canSpend(player, def.baseEnergy())));
        }
        return new Snapshot(quarters, List.copyOf(entries));
    }

    Entry selected(ItemStack stack) {
        if (stack.isEmpty() || stack.isBroken()) return null;
        for (var entry : skills) if (entry.accepts(stack)) return entry;
        return null;
    }
}
