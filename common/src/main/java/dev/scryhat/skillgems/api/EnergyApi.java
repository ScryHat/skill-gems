package dev.scryhat.skillgems.api;

import com.scryhat.skillgems.Energy;
import com.scryhat.skillgems.GemAttribute;
import net.minecraft.server.level.ServerPlayer;

public final class EnergyApi {
    private EnergyApi() {}

    public static boolean unlocked(ServerPlayer player) { return Energy.unlocked(player); }
    public static double current(ServerPlayer player) { return Energy.of(player).current(player); }
    public static double maximum(ServerPlayer player) { return GemAttribute.MAX.value(player); }
    public static double regeneration(ServerPlayer player) { return GemAttribute.REGEN.value(player); }
    public static boolean trySpend(ServerPlayer player, double baseCost) { return Energy.trySpend(player, baseCost); }
    public static double drain(ServerPlayer player, double amount) { return Energy.drain(player, amount); }
}
