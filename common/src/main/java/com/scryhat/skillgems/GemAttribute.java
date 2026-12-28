package com.scryhat.skillgems;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

public enum GemAttribute {
    MAX("max_energy", 100, 1, 1000000),
    REGEN("energy_regen", 5, 0, 1000000),
    REDUCTION("energy_cost_reduction", 0, 0, 50),
    HIT("energy_on_hit", 0, 0, 8),
    KILL("energy_on_kill", 0, 0, 1000000);

    public final Identifier id;
    public Holder<Attribute> holder;
    private final double base, min, max;

    GemAttribute(String path, double base, double min, double max) {
        this.id = SkillGems.id(path);
        this.base = base;
        this.min = min;
        this.max = max;
    }

    public Attribute create() {
        return new RangedAttribute(id.toLanguageKey("attribute"), base, min, max).setSyncable(true);
    }

    public double value(LivingEntity entity) { return entity.getAttributeValue(holder); }
}
