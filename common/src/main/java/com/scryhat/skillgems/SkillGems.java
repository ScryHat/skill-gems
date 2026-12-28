package com.scryhat.skillgems;

import dev.scryhat.skillgems.api.GemApi;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

public final class SkillGems {
    public static final String MOD_ID = "scryhat_skill_gems";
    public static final Identifier FIREBALL = id("fireball");
    public static final Identifier CLEAVE = id("cleave");
    public static final Identifier POWER_SHOT = id("power_shot");
    static final List<Identifier> ACTIVE = List.of(FIREBALL, CLEAVE, POWER_SHOT);
    public static Supplier<DataComponentType<Identifier>> component;
    public static Supplier<MenuType<GemMenu>> menu;

    private SkillGems() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("skill_gems", path);
    }

    public static boolean playable(Identifier id) {
        return id != null && ACTIVE.contains(id);
    }

    static SkillDefinition equipped(ServerPlayer player, Identifier id) {
        if (!player.isAlive() || player.isSpectator() || !Energy.unlocked(player)) return null;
        var loadout = GemApi.of(player);
        int mask = GemApi.mask(player);
        for (int slot = 0; slot < 4; slot++) {
            if (GemApi.unlocked(mask, slot) && id.equals(GemApi.skill(loadout.getItem(slot)))) {
                return Rules.of(player).active(id);
            }
        }
        return null;
    }

    public static final class Gem extends Item {
        public Gem(Properties properties) { super(properties.stacksTo(1)); }

        @Override public Component getName(ItemStack stack) {
            var key = stack.get(component.get());
            return key == null ? super.getName(stack)
                    : Component.translatableWithFallback(key.toLanguageKey("skill"), key.toString());
        }
    }
}
