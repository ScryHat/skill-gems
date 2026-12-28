package com.scryhat.skillgems;

import dev.scryhat.skillgems.api.GemApi;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Function;

public final class Loadout extends SimpleContainer {
    public interface Holder { Loadout sg$loadout(); }
    private static final Identifier PASSIVE = SkillGems.id("flex");
    private static String oldGems, oldEnergy;
    private static Function<ItemStack, Identifier> legacy = stack -> null;
    public final Energy energy = new Energy();
    private Snapshot sent;
    private AttributeInstance applied;

    public Loadout() { super(20); }
    public static Loadout of(ServerPlayer player) { return ((Holder) player).sg$loadout(); }

    public static void registerLegacy(String gems, String energy, Function<ItemStack, Identifier> adapter) {
        if (oldGems != null) throw new IllegalStateException("Legacy provider already registered");
        oldGems = gems;
        oldEnergy = energy;
        legacy = adapter;
    }

    public static Identifier legacySkill(ItemStack stack) { return legacy.apply(stack); }

    @Override public boolean canPlaceItem(int index, ItemStack stack) { return GemApi.canPlace(index, stack); }

    public void read(ValueInput input) {
        var slots = input.child("skill_gems:loadout");
        if (slots.isEmpty() && oldGems != null) slots = input.child(oldGems);
        slots.ifPresent(tag -> ContainerHelper.loadAllItems(tag, getItems()));
        var saved = input.child("skill_gems:energy");
        if (saved.isEmpty() && oldEnergy != null) saved = input.child(oldEnergy);
        saved.ifPresent(energy::load);
    }

    public void save(ValueOutput output) {
        ContainerHelper.saveAllItems(output.child("skill_gems:loadout"), getItems());
        energy.save(output.child("skill_gems:energy"));
    }

    private void passive(ServerPlayer player, int mask) {
        var id = GemApi.skill(getItem(3));
        var def = id != null && GemApi.unlocked(mask, 3) && !player.isSpectator()
                ? Rules.of(player).skills().get(id) : null;
        var target = def == null || !def.enabled() ? null : def.attribute()
                .flatMap(BuiltInRegistries.ATTRIBUTE::get).map(player::getAttribute).orElse(null);
        if (applied != null && applied != target) applied.removeModifier(PASSIVE);
        applied = target;
        if (target != null) {
            var modifier = new AttributeModifier(PASSIVE, def.amount(), def.operation());
            if (!modifier.equals(target.getModifier(PASSIVE))) target.addOrUpdateTransientModifier(modifier);
        }
    }

    public void tick(ServerPlayer player) {
        int mask = GemApi.mask(player);
        passive(player, mask);
        int quarters = energy.tick(player);
        var snapshot = Snapshot.create(player, mask, quarters);
        if (!snapshot.equals(sent)) {
            player.connection.send(new ClientboundCustomPayloadPacket(snapshot));
            sent = snapshot;
        }
    }

    public void restore(Loadout old) {
        for (int i = 0; i < 20; i++) setItem(i, old.getItem(i).copy());
        energy.copyFrom(old.energy);
    }
}
