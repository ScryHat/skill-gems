package com.scryhat.skillgems;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.api.spell.container.SpellContainers;
import net.spell_engine.api.spell.event.SpellEvents;
import net.spell_engine.api.spell.event.SpellHandlers;
import net.spell_engine.internals.SpellExecution.DeliveryCompletion;
import net.spell_engine.internals.casting.SpellCast;
import net.spell_engine.internals.casting.SpellCaster;
import net.spell_engine.internals.container.SpellContainerSource;
import net.spell_engine.internals.container.SpellContainerSource.SourcedContainer;

import java.util.List;
import java.util.Collections;
import java.util.Objects;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

import static com.scryhat.skillgems.SkillGems.*;

/** Spell Engine 1.10.9 integration. No client classes on the server. */
public final class GemCasting {
    private static final String SOURCE = "skill_gems:gems";
    private static final Map<Player, Identifier> LAST = Collections.synchronizedMap(new WeakHashMap<>());

    public static void invalidateChangedHand(Player player) {
        var id = selected(player);
        if (!Objects.equals(id, LAST.put(player, id))) {
            SpellContainerSource.setDirty(player, SOURCE);
            SpellContainerSource.setDirty(player, SpellContainerSource.MAIN_HAND);
        }
    }
    private static final Identifier NATIVE_FIREBALL = Identifier.parse("wizards:fireball");
    private static final Identifier NATIVE_CLEAVE = Identifier.parse("rpg_series:cleave");
    private static final ScopedValue<GemCasting> RELEASE = ScopedValue.newInstance();
    private final ServerPlayer owner;
    private boolean attempted;
    private boolean committed;

    private GemCasting(ServerPlayer owner) { this.owner = owner; }

    public static void register() {
        SpellContainerSource.addSource(new SpellContainerSource.Entry(SOURCE, (player, name) -> {
            var id = selected(player);
            return id == null ? List.of() : List.of(new SourcedContainer(name, null, SpellContainers.forRelic(id)));
        }, player -> {
            var id = selected(player);
            return id != null ? id : player.getMainHandItem().getItem();
        }));
        SpellHandlers.registerCustomDelivery(CLEAVE, (level, spell, caster, targets, context, location) ->
                caster instanceof ServerPlayer player && is(spell, CLEAVE) && Cleave.commit(player, spell));
        SpellHandlers.registerCustomDelivery(POWER_SHOT, (level, spell, caster, targets, context, location) ->
                caster instanceof ServerPlayer player && is(spell, POWER_SHOT) && PowerShot.commit(player, spell, context.charge()));
        SpellEvents.CASTING_ATTEMPT.PRE.register(args -> {
            Player player = args.caster();
            if (is(args.spell(), replacement(player, player.getMainHandItem()))) return SpellCast.Attempt.none();
            var id = args.spell().unwrapKey().orElseThrow().identifier();
            if (!playable(id)) return null;
            if (!id.equals(selected(player))) return SpellCast.Attempt.none();
            if (POWER_SHOT.equals(id) && !PowerShot.hasAmmo(player)) {
                player.sendOverlayMessage(Component.translatable("message.skill_gems.arrow_required"));
                return SpellCast.Attempt.none();
            }
            var entry = Snapshot.of(player).selected(player.getMainHandItem());
            if (entry == null || !entry.affordable()) {
                player.sendOverlayMessage(Component.translatable("message.skill_gems.low_energy"));
                return SpellCast.Attempt.none();
            }
            return null; // Keep the engine's cooldown check and any other listeners.
        });
    }

    private static boolean is(Holder<Spell> spell, Identifier id) {
        return spell.unwrapKey().map(key -> key.identifier().equals(id)).orElse(false);
    }

    private static Identifier replacement(Player player, ItemStack stack) {
        if (stack.isEmpty()) return null;
        // A native copy must not bypass the socket or advancement gate when the gem is absent.
        if (stack.is(TagKey.create(Registries.ITEM, id("fireball_weapons")))) return NATIVE_FIREBALL;
        if (stack.is(TagKey.create(Registries.ITEM, id("cleave_weapons")))) return NATIVE_CLEAVE;
        var selected = Snapshot.of(player).selected(stack);
        if (selected != null && FIREBALL.equals(selected.id())) return NATIVE_FIREBALL;
        if (selected != null && CLEAVE.equals(selected.id())) return NATIVE_CLEAVE;
        return null;
    }

    public static Identifier selected(Player player) {
        var entry = Snapshot.of(player).selected(player.getMainHandItem());
        return entry == null ? null : entry.id();
    }

    public static void filter(Player player, List<SourcedContainer> sources) {
        var blocked = replacement(player, player.getMainHandItem());
        // Replace only entries in the temporary merge list, never the cached item containers.
        sources.replaceAll(source -> {
            if (SOURCE.equals(source.name())) return source;
            var container = source.container();
            var own = source.itemStack() == null ? null : replacement(player, source.itemStack());
            var ids = container.spell_ids().stream().filter(value -> {
                var id = Identifier.tryParse(value);
                return id == null || !playable(id) && !id.equals(blocked) && !id.equals(own);
            }).toList();
            if (ids.size() == container.spell_ids().size()) return source;
            return new SourcedContainer(source.name(), source.itemStack(), container.copyWith(ids));
        });
    }

    public static boolean release(Player player, Holder<Spell> spell, SpellCast.Action action,
                                  Consumer<DeliveryCompletion> completion,
                                  Function<Consumer<DeliveryCompletion>, Boolean> deliver) {
        if (is(spell, replacement(player, player.getMainHandItem()))) return false;
        if (is(spell, CLEAVE) || is(spell, POWER_SHOT)) {
            return action == SpellCast.Action.RELEASE && is(spell, selected(player)) && deliver.apply(completion);
        }
        if (!is(spell, FIREBALL)) return deliver.apply(completion);
        if (!(player instanceof ServerPlayer server) || action != SpellCast.Action.RELEASE || RELEASE.isBound()
                || !FIREBALL.equals(selected(server)) || spell.value().deliver.type != Spell.Delivery.Type.PROJECTILE
                || spell.value().deliver.delay != 0) return false;
        var cast = new GemCasting(server);
        // The engine reports success even when Level.addFreshEntity returns false.
        return ScopedValue.where(RELEASE, cast).call(() -> {
            deliver.apply(result -> {
                if (cast.committed && completion != null) completion.accept(result);
            });
            return cast.committed;
        });
    }

    public static boolean spawn(Holder<Spell> spell, Entity caster, Entity projectile, int sequence, BooleanSupplier add) {
        if (!(caster instanceof ServerPlayer) || !is(spell, FIREBALL)) return add.getAsBoolean();
        if (sequence != 0 || !RELEASE.isBound()) return false;
        var cast = RELEASE.get();
        var player = cast.owner;
        if (cast.attempted || player != caster || !FIREBALL.equals(selected(player))) return false;
        cast.attempted = true;
        var skill = equipped(player, FIREBALL);
        var cooldowns = ((SpellCaster.Player) player).getCooldownManager();
        if (skill == null || cooldowns.isCoolingDown(spell) || !Energy.of(player).canSpend(player, skill.baseEnergy())
                || !add.getAsBoolean()) return false;
        if (!FIREBALL.equals(selected(player)) || !Energy.trySpend(player, skill.baseEnergy())) {
            projectile.discard();
            return false;
        }
        cast.committed = true;
        return true;
    }
}
