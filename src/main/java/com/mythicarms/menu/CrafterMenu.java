package com.mythicarms.menu;

import com.mythicarms.ModContent;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class CrafterMenu extends AbstractContainerMenu {
    private static final int GRID = CrafterRecipes.SIZE * CrafterRecipes.SIZE;
    private static final int RESULT = GRID;
    private static final int INV_START = GRID + 1;
    private static final int INV_END = INV_START + 36;

    private final SimpleContainer grid = new SimpleContainer(GRID);
    private final ResultContainer result = new ResultContainer();
    private final ContainerLevelAccess access;

    public CrafterMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public CrafterMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModContent.CRAFTER_MENU.get(), id);
        this.access = access;
        grid.addListener(this::slotsChanged);

        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 5; x++) {
                addSlot(new Slot(grid, y * 5 + x, 16 + x * 18, 19 + y * 18));
            }
        }
        addSlot(new Slot(result, 0, 140, 55) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                for (int i = 0; i < GRID; i++) grid.removeItem(i, 1);
                super.onTake(player, stack);
            }
        });
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                addSlot(new Slot(inventory, 9 + y * 9 + x, 8 + x * 18, 128 + y * 18));
            }
        }
        for (int x = 0; x < 9; x++) {
            addSlot(new Slot(inventory, x, 8 + x * 18, 186));
        }
    }

    @Override
    public void slotsChanged(Container container) {
        if (container == grid) result.setItem(0, CrafterRecipes.find(grid));
        super.slotsChanged(container);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == RESULT) {
            if (!moveItemStackTo(stack, INV_START, INV_END, true)) return ItemStack.EMPTY;
        } else if (index < GRID) {
            if (!moveItemStackTo(stack, INV_START, INV_END, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, GRID, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, grid));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModContent.MYTHIC_CRAFTER.get());
    }
}
