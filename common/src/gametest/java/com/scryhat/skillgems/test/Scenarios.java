package com.scryhat.skillgems.test;

import com.scryhat.skillgems.GemCasting;
import com.scryhat.skillgems.GemMenu;
import com.scryhat.skillgems.Loadout;
import com.scryhat.skillgems.SkillGems;
import dev.scryhat.skillgems.api.EnergyApi;
import dev.scryhat.skillgems.api.GemApi;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.spell_engine.api.spell.registry.SpellRegistry;
import net.spell_engine.entity.SpellProjectile;
import net.spell_engine.internals.SpellExecution;
import net.spell_engine.internals.casting.SpellCast;
import net.spell_engine.internals.casting.SpellCaster;
import net.spell_engine.internals.container.SpellContainerSource;
import net.spell_engine.internals.impact.SpellImpacts;
import net.spell_engine.internals.target.SpellTarget;
import net.spell_power.api.SpellPower;
import net.spell_power.api.SpellSchools;

import static com.scryhat.skillgems.SkillGems.*;

final class Scenarios {
    private static ItemStack gem(Identifier skill) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.getOptional(SkillGems.id("skill_gem")).orElseThrow());
        stack.set(SkillGems.component.get(), skill);
        return stack;
    }

    @SuppressWarnings("removal")
    static void loadout(GameTestHelper test) {
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        try {
            player.connection = new ServerGamePacketListenerImpl(player.level().getServer(), connection, player,
                    CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
                @Override public void send(Packet<?> packet) {}
            };
            player.setPos(test.absoluteVec(new Vec3(1.5, 2, 1.5)));
            verify(test, player);
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    private static void verify(GameTestHelper t, ServerPlayer p) {
        var slots = Loadout.of(p);
        var menu = new GemMenu(1, p.getInventory());
        t.assertTrue(GemApi.unlocked(0, 4) && !GemApi.unlocked(0, 8)
                && GemApi.unlocked(16, 11) && !GemApi.unlocked(16, 12), "Independent storage gates");
        var passive = gem(id("reservoir"));
        t.assertTrue(!menu.getSlot(0).mayPlace(passive) && menu.getSlot(3).mayPlace(passive)
                && !menu.getSlot(4).mayPlace(new ItemStack(Items.APPLE)), "Socket policy");
        slots.setItem(3, passive);
        slots.tick(p);
        slots.tick(p);
        t.assertTrue(EnergyApi.maximum(p) == 120 && EnergyApi.current(p) == 100.5, "Capacity granted a refill or stacked");
        slots.setItem(3, ItemStack.EMPTY);
        slots.tick(p);
        t.assertTrue(EnergyApi.maximum(p) == 100 && EnergyApi.current(p) == 100, "Passive not removed");
        t.assertTrue(EnergyApi.drain(p, 3) == 3 && !EnergyApi.trySpend(p, 98), "Drain/spend bounds");
        slots.tick(p);
        t.assertTrue(EnergyApi.current(p) == 97.25, "Drain or rejected spend slowed regeneration");
        for (int i = 0; i < 11; i++) slots.tick(p);
        slots.setItem(0, gem(FIREBALL));
        slots.setItem(1, gem(CLEAVE));
        slots.setItem(3, gem(POWER_SHOT));
        var level = p.level();
        var spells = SpellRegistry.from(level);
        var caster = (SpellCaster.Player) p;
        var fire = spells.get(FIREBALL).orElseThrow();
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BLAZE_ROD));
        SpellContainerSource.update(p);
        t.assertTrue(SpellContainerSource.activeSpellsOf(p).contains(fire), "Missing native fireball");
        for (int i = 0; i < 2; i++) SpellExecution.performSpell(level, p, fire, SpellTarget.SearchResult.empty(),
                SpellCast.Action.RELEASE, 1);
        t.assertTrue(EnergyApi.current(p) == 85 && caster.getCooldownManager().isCoolingDown(fire)
                && level.getEntitiesOfClass(SpellProjectile.class, p.getBoundingBox().inflate(5)).size() == 1,
                "Fireball must commit exactly once");
        var projectile = level.getEntitiesOfClass(SpellProjectile.class, p.getBoundingBox().inflate(5)).getFirst();
        var target = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
        var nearby = EntityTypes.CREEPER.create(level, EntitySpawnReason.COMMAND);
        target.setPos(p.position().add(0, 1, 3));
        nearby.setPos(target.position().add(1, 0, 0));
        for (var mob : java.util.List.of(target, nearby)) {
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            mob.setHealth(100);
            mob.setNoAi(true);
            level.addFreshEntity(mob);
        }
        var impact = projectile.getImpactContext().power(new SpellPower.Result(SpellSchools.FIRE, 10, 0, 1));
        SpellImpacts.projectileImpact(p, projectile, target, fire, impact);
        t.assertTrue(target.getHealth() == 92 && target.getRemainingFireTicks() == 60 && nearby.getHealth() == 96,
                "Direct, burn and splash: " + target.getHealth() + "/" + target.getRemainingFireTicks() + "/" + nearby.getHealth());
        target.discard();
        nearby.discard();
        projectile.discard();
        var sword = new ItemStack(Items.IRON_SWORD);
        p.setItemSlot(EquipmentSlot.MAINHAND, sword);
        p.setYRot(0);
        var swept = EntityTypes.CREEPER.create(level, EntitySpawnReason.COMMAND);
        swept.setNoAi(true);
        swept.setNoGravity(true);
        swept.setPos(p.position().add(0, 0, 1.5));
        level.addFreshEntity(swept);
        t.assertTrue(CLEAVE.equals(GemCasting.selected(p)), "Immediate hand change");
        SpellContainerSource.update(p);
        SpellExecution.performSpell(level, p, spells.get(CLEAVE).orElseThrow(), SpellTarget.SearchResult.empty(),
                SpellCast.Action.RELEASE, 1);
        t.assertTrue(EnergyApi.current(p) == 70 && sword.getDamageValue() == 1,
                "Cleave cost and wear: " + EnergyApi.current(p) + " / " + sword.getDamageValue());
        var bow = new ItemStack(Items.BOW);
        p.setItemSlot(EquipmentSlot.MAINHAND, bow);
        p.setYRot(180);
        p.getInventory().setItem(8, new ItemStack(Items.ARROW, 2));
        SpellContainerSource.update(p);
        var draw = caster.getInteractor();
        draw.requestCast(POWER_SHOT, SpellCast.TargetSnapshot.EMPTY);
        t.assertTrue(draw.process() != null, "Missing Flex Power Shot");
        p.getInventory().setSelectedSlot(1);
        p.getInventory().setSelectedSlot(0);
        draw.requestEnd(POWER_SHOT, SpellCast.TargetSnapshot.EMPTY);
        t.assertTrue(EnergyApi.current(p) == 70 && !bow.isDamaged(), "Cancelled draw consumed resources");
        draw.requestCast(POWER_SHOT, SpellCast.TargetSnapshot.EMPTY);
        var process = draw.process();
        draw.setProcess(new SpellCast.Process(p, spells.get(POWER_SHOT).orElseThrow(), process.item(), process.speed(),
                process.length(), level.getGameTime() - 30));
        draw.requestEnd(POWER_SHOT, SpellCast.TargetSnapshot.EMPTY);
        t.assertTrue(EnergyApi.current(p) == 50 && bow.getDamageValue() == 1 && p.getInventory().getItem(8).getCount() == 1
                && level.getEntitiesOfClass(AbstractArrow.class, p.getBoundingBox().inflate(5)).size() == 1,
                "Power Shot must fire and pay exactly once");
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        slots.save(saved);
        slots.clearContent();
        EnergyApi.drain(p, 50);
        slots.read(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        t.assertTrue(POWER_SHOT.equals(GemApi.skill(slots.getItem(3))) && EnergyApi.current(p) == 50, "Reload lost state");
        slots.tick(p);
        t.assertTrue(EnergyApi.current(p) == 50.0625, "Reload lost the recovery penalty");
        t.runAfterDelay(7, () -> {
            t.assertTrue(Math.abs(swept.getHealth() - 12.2f) < .001f,
                    "Expected one committed 130% sword sweep after swapping, health: " + swept.getHealth());
            swept.discard();
            t.succeed();
        });
    }
}
