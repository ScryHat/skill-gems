package com.scryhat.skillgems;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.EntityHitResult;

public interface PowerShotArrow {
    TagKey<EntityType<?>> HEADS = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("skill_gems:power_shot_heads"));

    void sg$charge(float value);
    float sg$charge();

    static float speed(boolean crossbow, float charge) {
        return (crossbow ? 3.15f : 3f) * (1 + 0.5f * charge);
    }

    static boolean headshot(EntityHitResult hit) {
        if (!(hit.getEntity() instanceof LivingEntity target) || !target.is(HEADS)
                || !(target.hasPose(Pose.STANDING) || target.hasPose(Pose.CROUCHING))) return false;
        var bounds = target.getBoundingBox();
        var point = hit.getLocation();
        // For upright humanoids, approximate the head by mirroring the crown about the eyes.
        double depth = Math.min(bounds.getYsize() * 0.3, (bounds.maxY - target.getEyeY()) * 2);
        return depth > 0 && point.y >= bounds.maxY - depth && point.y <= bounds.maxY + 1e-6
                && bounds.inflate(1e-6).contains(point);
    }
}
