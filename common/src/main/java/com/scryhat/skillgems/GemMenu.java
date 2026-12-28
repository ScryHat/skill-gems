package com.scryhat.skillgems;

import com.mojang.brigadier.CommandDispatcher;
import dev.scryhat.skillgems.api.GemApi;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class GemMenu extends AbstractContainerMenu {
    private final Player owner;
    private final DataSlot mask = addDataSlot(DataSlot.standalone());

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("skillgems").executes(context -> {
            var player = context.getSource().getPlayerOrException();
            if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu
                    || !player.containerMenu.getCarried().isEmpty()) return 0;
            player.inventoryMenu.removed(player);
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> new GemMenu(id, inv),
                    Component.translatable("menu.skill_gems.gems")));
            return 1;
        }));
    }

    public GemMenu(int id, Inventory inventory) {
        super(SkillGems.menu.get(), id);
        owner = inventory.player;
        var gems = owner instanceof ServerPlayer p ? GemApi.of(p) : GemApi.clientContainer();
        for (int index = 0; index < 20; index++) {
            int socket = index;
            int x = index < 3 ? 14 + 28 * index : index == 3 ? 42 : 98 + index % 4 * 18;
            int y = index < 3 ? 20 : index == 3 ? 54 : 8 + (index - 4) / 4 * 18;
            addSlot(new Slot(gems, index, x, y) {
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) {
                    return unlocked(socket) && gems.canPlaceItem(socket, stack);
                }
            });
        }
        addStandardInventorySlots(inventory, 8, 84);
        refresh();
    }

    private void refresh() {
        if (owner instanceof ServerPlayer player) mask.set(GemApi.mask(player));
    }

    public boolean unlocked(int slot) {
        refresh();
        return GemApi.unlocked(mask.get(), slot);
    }

    @Override public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    @Override public boolean stillValid(Player player) {
        return player == owner && player.isAlive() && !player.isSpectator();
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var before = stack.copy();
        boolean moved = index < 20 ? moveItemStackTo(stack, 20, slots.size(), false)
                : GemApi.isGem(stack) && moveItemStackTo(stack, 4, 20, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return before;
    }
}
