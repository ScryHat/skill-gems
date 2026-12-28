package com.scryhat.skillgems;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.Optional;

record SkillDefinition(boolean enabled, int baseEnergy, String handler, Optional<Identifier> weapons,
                       Optional<Identifier> attribute, double amount, AttributeModifier.Operation operation) {
    static final Codec<SkillDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(SkillDefinition::enabled),
            Codec.intRange(0, 1000000).optionalFieldOf("base_energy", 0).forGetter(SkillDefinition::baseEnergy),
            Codec.STRING.fieldOf("handler").forGetter(SkillDefinition::handler),
            Identifier.CODEC.optionalFieldOf("weapons").forGetter(SkillDefinition::weapons),
            Identifier.CODEC.optionalFieldOf("attribute").forGetter(SkillDefinition::attribute),
            Codec.doubleRange(-1000000, 1000000).optionalFieldOf("amount", 0.0).forGetter(SkillDefinition::amount),
            AttributeModifier.Operation.CODEC.optionalFieldOf("operation", AttributeModifier.Operation.ADD_VALUE)
                    .forGetter(SkillDefinition::operation)
    ).apply(i, SkillDefinition::new));

    boolean valid(Identifier id) {
        if (SkillGems.playable(id)) {
            return handler.equals(id.getPath()) && weapons.isPresent() && attribute.isEmpty() && baseEnergy > 0;
        }
        return handler.equals("passive") && weapons.isEmpty() && attribute.isPresent()
                && Double.isFinite(amount) && amount != 0 && baseEnergy == 0;
    }
}
