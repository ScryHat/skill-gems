package com.scryhat.skillgems;

import dev.scryhat.skillgems.api.GemApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import static com.scryhat.skillgems.GemAttribute.*;

public final class Energy {
    private final Budget budget = new Budget();
    private Object attack, credited;

    void copyFrom(Energy old) {
        budget.balance = old.budget.balance;
        budget.slowTicks = old.budget.slowTicks;
    }

    public static Energy of(ServerPlayer player) { return Loadout.of(player).energy; }
    public static boolean unlocked(ServerPlayer player) { return GemApi.unlocked(GemApi.mask(player), 0); }

    private static boolean available(ServerPlayer player) {
        return player.level().getServer().isSameThread() && player.isAlive() && !player.isSpectator() && unlocked(player);
    }

    public double current(ServerPlayer player) {
        budget.resize(MAX.value(player));
        return budget.balance;
    }

    private static double cost(ServerPlayer player, double base) {
        return base * (100 - REDUCTION.value(player)) / 100;
    }

    boolean canSpend(ServerPlayer player, double base) {
        return base >= 0 && current(player) >= cost(player, base);
    }

    public static boolean trySpend(ServerPlayer player, double base) {
        if (!available(player)) return false;
        var energy = of(player);
        energy.budget.resize(MAX.value(player));
        return energy.budget.spend(cost(player, base));
    }

    public static double drain(ServerPlayer player, double amount) {
        if (!available(player)) return 0;
        var energy = of(player);
        energy.budget.resize(MAX.value(player));
        return energy.budget.drain(amount);
    }

    public void duringAttack(Object token, Runnable action) {
        Object previous = attack;
        attack = token;
        try { action.run(); } finally { attack = previous; }
    }

    public void basicHit(ServerPlayer player) {
        if (attack != null && attack == credited) return;
        credited = attack;
        gain(player, HIT);
    }

    public void gain(ServerPlayer player, GemAttribute attribute) {
        budget.balance = Math.min(MAX.value(player), budget.balance + attribute.value(player));
    }

    int tick(ServerPlayer player) {
        double max = MAX.value(player);
        budget.tick(max, REGEN.value(player));
        return (int) (40 * budget.balance / max);
    }

    void load(ValueInput tag) {
        budget.balance = Math.clamp(tag.getLongOr("balance", 80000L) / 800.0, 0, 1000000);
        budget.slowTicks = Math.clamp(tag.getIntOr("slow_ticks", 0), 0, 40);
    }

    void save(ValueOutput tag) {
        tag.putLong("balance", Math.round(budget.balance * 800));
        tag.putInt("slow_ticks", budget.slowTicks);
    }
}
