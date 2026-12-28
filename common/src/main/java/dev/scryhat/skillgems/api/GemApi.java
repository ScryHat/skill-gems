package dev.scryhat.skillgems.api;

import com.scryhat.skillgems.Loadout;
import com.scryhat.skillgems.Rules;
import com.scryhat.skillgems.SkillGems;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiPredicate;
import java.util.function.Function;

public final class GemApi {
    private GemApi() {}

    public static void registerLegacy(String gemsSaveKey, String energySaveKey, Function<ItemStack, Identifier> adapter) {
        Loadout.registerLegacy(gemsSaveKey, energySaveKey, adapter);
    }

    private static BiPredicate<ServerPlayer, LivingEntity> ally = (player, target) -> false;

    public static void registerAlly(BiPredicate<ServerPlayer, LivingEntity> check) {
        ally = ally.or(check);
    }

    public static boolean allied(ServerPlayer player, LivingEntity target) {
        return player.isAlliedTo(target) || ally.test(player, target);
    }

    public static SimpleContainer of(ServerPlayer player) { return Loadout.of(player); }
    public static SimpleContainer clientContainer() { return new Loadout(); }
    public static int mask(ServerPlayer player) { return Rules.of(player).mask(player); }

    public static boolean unlocked(int mask, int index) {
        if (index < 0 || index >= 20) return false;
        if (index >= 4 && index < 8) return true;
        int bit = index < 4 ? index : 4 + (index - 8) / 4;
        return (mask & (1 << bit)) != 0;
    }

    public static Identifier skill(ItemStack stack) {
        if (stack.getCount() != 1) return null;
        if (stack.getItem() instanceof SkillGems.Gem) return stack.get(SkillGems.component.get());
        return Loadout.legacySkill(stack);
    }

    public static boolean isGem(ItemStack stack) { return skill(stack) != null; }

    public static boolean canPlace(int index, ItemStack stack) {
        var id = skill(stack);
        if (id == null || index < 0 || index >= 20) return false;
        if (index >= 4) return true;
        if (SkillGems.playable(id) || id.equals(SkillGems.id("inert_active"))) return true;
        return index == 3 && !id.equals(SkillGems.id("unknown"));
    }
}
