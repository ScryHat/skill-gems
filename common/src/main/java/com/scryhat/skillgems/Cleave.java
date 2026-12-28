package com.scryhat.skillgems;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import dev.scryhat.skillgems.api.GemApi;
import com.scryhat.skillgems.mixin.AppliedEquipment;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.internals.casting.SpellCaster;
import net.spell_engine.internals.target.EntityRelations;
import net.spell_engine.internals.target.SpellTarget;
import net.spell_engine.utils.WorldScheduler;

import static com.scryhat.skillgems.SkillGems.CLEAVE;
import static net.minecraft.world.entity.EquipmentSlot.MAINHAND;

record Cleave(ServerLevel level, ServerPlayer player, ItemStack weapon, float yaw, double reach, float damage) {
    private static final double EDGE = Math.cos(Math.toRadians(CleaveSwing.ARC / 2.0));

    static boolean commit(ServerPlayer player, Holder<Spell> spell) {
        var skill = SkillGems.equipped(player, CLEAVE);
        if (skill == null || !CLEAVE.equals(GemCasting.selected(player)) || player.isUsingItem()
                || ((SpellCaster.Player) player).getCooldownManager().isCoolingDown(spell)) return false;
        var held = player.getMainHandItem();
        var strike = snapshot(player, held);
        if (strike.reach <= 0 || strike.damage <= 0) return false;
        BooleanSupplier commit = () -> {
            if (held != player.getMainHandItem() || !Energy.trySpend(player, skill.baseEnergy())) return false;
            held.hurtAndBreak(1, player, MAINHAND);
            var swing = new CleaveSwing(player.getId(), strike.weapon, strike.yaw, (float) strike.reach);
            strike.level.getChunkSource().sendToTrackingPlayersAndSelf(player, new ClientboundCustomPayloadPacket(swing));
            return true;
        };
        // Never fall back after dispatch: the provider may already have consumed the commit.
        if (Platform.loaded.test("scryhat_entity_skills")) return strike.sharedSweep(commit);
        if (!commit.getAsBoolean()) return false;
        ((WorldScheduler) strike.level).schedule(CleaveSwing.IMPACT_TICK, strike::impact);
        return true;
    }

    private boolean sharedSweep(BooleanSupplier commit) {
        try {
            var method = Class.forName("com.scryhat.entityskills.EntitySkills").getMethod("sweep",
                    LivingEntity.class, net.minecraft.resources.Identifier.class, double.class,
                    BooleanSupplier.class, Predicate.class);
            return (boolean) method.invoke(null, player, CLEAVE, reach, commit, (Predicate<LivingEntity>) this::allowed);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Incompatible Entity Skills sweep API", error);
        }
    }

    private boolean allowed(LivingEntity target) {
        return !GemApi.allied(player, target) && (!Platform.loaded.test("bettercombat") || !Combat.friendly(player, target));
    }

    static Cleave snapshot(ServerPlayer player, ItemStack held) {
        var range = held.get(DataComponents.ATTACK_RANGE);
        double reach = range == null ? value(player, held, Attributes.ENTITY_INTERACTION_RANGE) : range.effectiveMaxRange(player);
        if (range == null && Platform.loaded.test("bettercombat")) reach = Combat.range(held, reach);
        return new Cleave(player.level(), player, held.copy(), player.getYRot(), reach,
                (float) value(player, held, Attributes.ATTACK_DAMAGE));
    }

    // Equipment attributes may still reflect the last tick when a scroll and cast arrive together.
    private static double value(ServerPlayer player, ItemStack held, Holder<Attribute> attribute) {
        var instance = new AttributeInstance(attribute, ignored -> {});
        instance.replaceFrom(player.getAttribute(attribute));
        var previous = ((AppliedEquipment) player).sg$appliedEquipment().get(MAINHAND);
        previous.forEachModifier(MAINHAND, (key, modifier) -> {
            if (key.equals(attribute)) instance.removeModifier(modifier.id());
        });
        held.forEachModifier(MAINHAND, (key, modifier) -> {
            if (key.equals(attribute)) instance.addOrUpdateTransientModifier(modifier);
        });
        return instance.getValue();
    }

    private static final class Combat {
        static double range(ItemStack weapon, double base) {
            if (net.bettercombat.logic.EntityAttributeHelper.itemHasRangeAttribute(weapon)) return base;
            return net.bettercombat.logic.PlayerAttackHelper.combineAttackRange(
                    net.bettercombat.logic.WeaponRegistry.getAttributes(weapon), base);
        }

        static boolean friendly(ServerPlayer player, LivingEntity target) {
            return net.bettercombat.logic.TargetHelper.getRelation(player, target)
                    == net.bettercombat.logic.TargetHelper.Relation.FRIENDLY;
        }
    }

    void impact() {
        if (!player.isAlive() || player.isRemoved() || player.isSpectator() || player.level() != level) return;
        var forward = Vec3.directionFromRotation(0, yaw);
        var origin = new Vec3(player.getX(), player.getY(0.6), player.getZ());
        var source = new DamageSource(weapon.getDamageSource(player).typeHolder(), player) {
            @Override public ItemStack getWeaponItem() { return weapon; }
        };
        for (var target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach, 0.25, reach))) {
            if (!eligible(target, origin, forward)) continue;
            float amount = EnchantmentHelper.modifyDamage(level, weapon, target, source, damage)
                    + weapon.getItem().getAttackDamageBonus(target, damage, source);
            target.hurtServer(level, source, amount * 1.3f);
        }
    }

    private boolean eligible(LivingEntity target, Vec3 origin, Vec3 forward) {
        if (target == player || !target.isAttackable() || !player.canAttack(target) || !allowed(target)) return false;
        if (target instanceof Player other && !player.canHarmPlayer(other)) return false;
        var bounds = target.getBoundingBox();
        if (bounds.distanceToSqr(origin) > reach * reach) return false;
        var delta = target.position().subtract(origin);
        if (delta.horizontalDistanceSqr() < 1e-8 || forward.dot(delta) < EDGE * delta.horizontalDistance()) return false;
        if (!EntityRelations.actionAllowed(SpellTarget.FocusMode.AREA, SpellTarget.Intent.HARMFUL, player, target)) return false;
        var end = new Vec3(target.getX(), Math.clamp(origin.y, bounds.minY, bounds.maxY), target.getZ());
        return player.hasLineOfSight(target) && level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }
}
