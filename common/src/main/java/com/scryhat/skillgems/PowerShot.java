package com.scryhat.skillgems;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.internals.casting.SpellCaster;

import static com.scryhat.skillgems.SkillGems.POWER_SHOT;

/** A draw belongs to the original stack, not just to its item type. */
public record PowerShot(ServerPlayer player, int slot, ItemStack weapon, ItemStack original) {
    private static final ScopedValue<PowerShot> RELEASING = ScopedValue.newInstance();

    public static PowerShot begin(ServerPlayer player) {
        var weapon = player.getMainHandItem();
        return new PowerShot(player, player.getInventory().getSelectedSlot(), weapon, weapon.copy());
    }

    public boolean valid() {
        return player.getInventory().getSelectedSlot() == slot && player.getMainHandItem() == weapon
                && ItemStack.matches(weapon, original) && !player.isUsingItem()
                && POWER_SHOT.equals(GemCasting.selected(player));
    }

    public void release(Runnable end) {
        ScopedValue.where(RELEASING, this).run(end);
    }

    public static void cancel(ServerPlayer player) {
        var interactor = ((SpellCaster.Player) player).getInteractor();
        if (interactor.process() != null && POWER_SHOT.equals(interactor.process().id())) interactor.requestClear();
    }

    private static ItemStack ammunition(Player player) {
        var weapon = player.getMainHandItem();
        if (weapon.is(Items.CROSSBOW)) {
            var loaded = weapon.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
            if (loaded.isEmpty() || loaded.items().stream().anyMatch(item ->
                    item.count() != 1 || !(item.item().value() instanceof ArrowItem))) return ItemStack.EMPTY;
            // Multishot's side arrows are copies of a single loaded round.
            return loaded.items().getFirst().create();
        }
        if (!weapon.is(Items.BOW)) return ItemStack.EMPTY;
        // Only debit a real, mutable inventory stack, never a detached quiver preview.
        if (player.getOffhandItem().getItem() instanceof ArrowItem) return player.getOffhandItem();
        var inventory = player.getInventory();
        for (int i = 0; i < 36; i++) {
            var stack = inventory.getItem(i);
            if (stack.getItem() instanceof ArrowItem) return stack;
        }
        return ItemStack.EMPTY;
    }

    static boolean hasAmmo(Player player) { return !ammunition(player).isEmpty(); }

    static boolean commit(ServerPlayer player, Holder<Spell> spell, float charge) {
        if (!RELEASING.isBound() || !Float.isFinite(charge) || charge < 0 || charge > 1) return false;
        var draw = RELEASING.get();
        var skill = SkillGems.equipped(player, POWER_SHOT);
        if (draw.player != player || !draw.valid() || skill == null
                || ((SpellCaster.Player) player).getCooldownManager().isCoolingDown(spell)
                || !Energy.of(player).canSpend(player, skill.baseEnergy())) return false;

        var ammo = ammunition(player);
        if (!(ammo.getItem() instanceof ArrowItem type)) return false;
        var level = player.level();
        var weapon = draw.weapon;
        boolean crossbow = weapon.is(Items.CROSSBOW);
        boolean free = !crossbow && (player.hasInfiniteMaterials() || ammo.is(Items.ARROW)
                && EnchantmentHelper.processAmmoUse(level, weapon, ammo, 1) == 0);
        var round = ammo.copyWithCount(1);
        if (free) round.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
        var firedFrom = draw.original.copy();
        if (crossbow) firedFrom.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        var arrow = type.createArrow(level, round, player, firedFrom);
        if (crossbow) arrow.setSoundEvent(SoundEvents.CROSSBOW_HIT);
        ((PowerShotArrow) arrow).sg$charge(charge);
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0,
                PowerShotArrow.speed(crossbow, charge), 0);
        if (!level.addFreshEntity(arrow)) return false;
        if (!draw.valid() || !crossbow && (ammo.isEmpty() || ammunition(player) != ammo)
                || !Energy.trySpend(player, skill.baseEnergy())) {
            arrow.discard();
            return false;
        }
        if (crossbow) weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        else if (!free) ammo.shrink(1);
        arrow.applyOnProjectileSpawned(level, round);
        arrow.setCritArrow(false);
        player.awardStat(Stats.ITEM_USED.get(weapon.getItem()));
        weapon.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                crossbow ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1f, 1f);
        return true;
    }
}
