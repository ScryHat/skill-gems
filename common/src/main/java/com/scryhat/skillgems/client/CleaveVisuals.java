package com.scryhat.skillgems.client;

import com.scryhat.skillgems.Platform;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.scryhat.skillgems.CleaveSwing;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.spell_engine.client.animation.AnimatablePlayer;
import net.spell_engine.internals.casting.SpellCast;

import java.util.Map;
import java.util.WeakHashMap;

public final class CleaveVisuals {
    private record Swing(CleaveSwing data, int start) {}
    private static final Map<LivingEntity, Swing> SWINGS = new WeakHashMap<>();
    private static final DustParticleOptions EDGE = new DustParticleOptions(0xffedcf, 0.85f);
    private static final DustParticleOptions WAKE = new DustParticleOptions(0xaad9f7, 0.65f);

    private CleaveVisuals() {}

    public static void receive(CleaveSwing swing) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(swing.entity()) instanceof Player player)) return;
        SWINGS.put(player, new Swing(swing, player.tickCount));
        // The full-body release hides vanilla hands and sweeps outside the first-person camera.
        var client = Minecraft.getInstance();
        if (Platform.loaded.test("spell_engine")
                && (player != client.player || !client.options.getCameraType().isFirstPerson())) Animation.play(player);
    }

    private static final class Animation {
        static void play(Player player) {
            boolean combat = Platform.loaded.test("bettercombat");
            ((AnimatablePlayer) player).playSpellAnimation(SpellCast.Animation.RELEASE,
                    combat ? "bettercombat:one_handed_slash_horizontal_right" : "spell_engine:weapon_twinstrike_slash_1",
                    combat ? 2f : 1f);
        }
    }

    // Only renderers consult this snapshot. Inventory, controls and subsequent casts see the live hand.
    public static ItemStack weapon(LivingEntity actor, ItemStack current) {
        var swing = SWINGS.get(actor);
        return swing == null || actor.tickCount - swing.start >= CleaveSwing.DURATION ? current : swing.data.weapon();
    }

    public static void pose(Player player, PoseStack pose, float partial) {
        var swing = SWINGS.get(player);
        float age = player.tickCount - swing.start + partial;
        double across = Math.clamp((age - 2) / 5, 0f, 1f);
        double recover = Math.clamp((age - 8) / (CleaveSwing.DURATION - 8), 0f, 1f);
        double progress = (Math.cos(recover * Math.PI) - Math.cos(across * Math.PI)) * 0.5;
        double lift = Math.sin(Math.PI * Math.clamp(age / CleaveSwing.DURATION, 0f, 1f));
        int sign = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        pose.translate(sign * (0.56 - 0.83 * progress), -0.52 + 0.32 * lift, -0.72 - 0.13 * lift);
        pose.mulPose(Axis.ZP.rotationDegrees(sign * (float) (74 * progress - 19 * lift)));
    }

    public static void tick() {
        var client = Minecraft.getInstance();
        if (client.isPaused()) return;
        SWINGS.entrySet().removeIf(entry -> {
            var actor = entry.getKey();
            var swing = entry.getValue();
            int age = actor.tickCount - swing.start;
            if (actor.level() != client.level || !actor.isAlive() || age >= CleaveSwing.DURATION) return true;
            int phase = age - CleaveSwing.IMPACT_TICK + 1;
            if (phase >= 0 && phase < 3) trail(actor, swing.data, phase);
            return false;
        });
    }

    private static void trail(LivingEntity actor, CleaveSwing swing, int phase) {
        int mirror = actor.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        for (int i = 0; i < 20; i++) {
            double fraction = (phase * 20 + i) / 59.0;
            float angle = swing.yaw() + (float) ((0.5 - fraction) * CleaveSwing.ARC * mirror);
            var ray = Vec3.directionFromRotation(0, angle).scale(swing.reach() * 0.83);
            actor.level().addParticle(EDGE, actor.getX() + ray.x, actor.getY(0.6), actor.getZ() + ray.z, 0, 0, 0);
            actor.level().addParticle(WAKE, actor.getX() + ray.x * 0.94, actor.getY(0.58),
                    actor.getZ() + ray.z * 0.94, 0, 0, 0);
        }
    }
}
