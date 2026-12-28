package com.scryhat.skillgems;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public record Rules(Map<Identifier, SkillDefinition> skills, Map<String, Identifier> gates) {
    private static final Logger LOG = LogUtils.getLogger();
    private static final List<String> SLOTS = List.of("active_1", "active_2", "active_3", "flex",
            "storage_row_2", "storage_row_3", "storage_row_4");
    private static final Map<ResourceManager, Rules> CACHE = new WeakHashMap<>();
    private static final Identifier GATES = SkillGems.id("skill_gems/gates.json");

    public static Rules of(ServerPlayer player) {
        return CACHE.computeIfAbsent(player.level().getServer().getResourceManager(), Rules::read);
    }

    private static Rules read(ResourceManager manager) {
        var definitions = new HashMap<Identifier, SkillDefinition>();
        var files = FileToIdConverter.json("skill_gems/skills");
        files.listMatchingResources(manager).forEach((path, resource) -> {
            var id = files.fileToId(path);
            try (var reader = resource.openAsReader()) {
                var def = SkillDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
                if (!def.valid(id) || def.attribute().filter(a -> !BuiltInRegistries.ATTRIBUTE.containsKey(a)).isPresent())
                    throw new IllegalArgumentException("Invalid skill handler, tag or attribute");
                definitions.put(id, def);
            } catch (IOException | RuntimeException ex) {
                LOG.error("Disabled skill {}", id, ex);
            }
        });
        Map<String, Identifier> gates = Map.of();
        if (manager.getResource(GATES).isPresent()) {
            try (var reader = manager.openAsReader(GATES)) {
                gates = Codec.unboundedMap(Codec.STRING, Identifier.CODEC)
                        .parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
                if (!SLOTS.containsAll(gates.keySet())) throw new IllegalArgumentException("Unknown gate");
            } catch (IOException | RuntimeException ex) {
                LOG.error("Invalid {}: locking gated slots", GATES, ex);
                gates = null;
            }
        }
        return new Rules(Map.copyOf(definitions), gates);
    }

    public int mask(ServerPlayer player) {
        if (gates == null) return 0;
        if (gates.isEmpty()) return 127;
        int mask = 0;
        var advancements = player.level().getServer().getAdvancements();
        for (int i = 0; i < SLOTS.size(); i++) {
            var gate = gates.get(SLOTS.get(i));
            var advancement = gate == null ? null : advancements.get(gate);
            if (gate == null || advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone())
                mask |= 1 << i;
        }
        return mask;
    }

    SkillDefinition active(Identifier id) {
        var skill = skills.get(id);
        return skill != null && skill.enabled() && skill.weapons().isPresent() ? skill : null;
    }
}
