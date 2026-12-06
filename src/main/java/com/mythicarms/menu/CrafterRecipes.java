package com.mythicarms.menu;

import com.mythicarms.ModContent;
import com.mythicarms.MythicArms;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Shaped 5x5 recipes of the Mythic Weapon Crafter. */
public final class CrafterRecipes {
    public static final int SIZE = 5;

    private record Recipe(String[] pattern, Map<Character, Supplier<Item>> key, Supplier<Item> result) {
        boolean matches(Container grid) {
            int width = pattern[0].length();
            // The shape may be placed anywhere in the grid.
            for (int ox = 0; ox <= SIZE - width; ox++) {
                for (int oy = 0; oy <= SIZE - pattern.length; oy++) {
                    if (matchesAt(grid, ox, oy)) return true;
                }
            }
            return false;
        }

        private boolean matchesAt(Container grid, int ox, int oy) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int px = x - ox;
                    int py = y - oy;
                    char c = py >= 0 && py < pattern.length && px >= 0 && px < pattern[py].length()
                            ? pattern[py].charAt(px) : ' ';
                    ItemStack stack = grid.getItem(y * SIZE + x);
                    if (c == ' ' ? !stack.isEmpty() : !stack.is(key.get(c).get())) return false;
                }
            }
            return true;
        }
    }

    private static final List<Recipe> RECIPES = List.of(
            // Surtr's Forge (hammer)
            new Recipe(new String[]{"CNKNC", "  R  ", "  R  "},
                    Map.of('C', ModContent.CRISMINIUM, 'N', () -> Items.NETHERITE_SCRAP,
                            'K', () -> Items.WITHER_SKELETON_SKULL, 'R', ModContent.METALLINIUM_ROD),
                    MythicArms.SURTR_FORGE),
            // Dread Knight's Scythe
            new Recipe(new String[]{"SSKSS", "  W  ", "  T  "},
                    Map.of('S', ModContent.STEEL_INGOT, 'K', () -> Items.WITHER_SKELETON_SKULL,
                            'W', ModContent.NIGHT_WATCHER_ROD, 'T', () -> Items.STICK),
                    MythicArms.DREAD_SCYTHE),
            // Dark Queen's Staff
            new Recipe(new String[]{"MDM", " U ", " U "},
                    Map.of('M', ModContent.METALLINIUM, 'D', () -> Items.DIAMOND, 'U', () -> Items.SCULK),
                    MythicArms.QUEEN_STAFF));

    public static ItemStack find(Container grid) {
        for (Recipe recipe : RECIPES) {
            if (recipe.matches(grid)) return new ItemStack(recipe.result().get());
        }
        return ItemStack.EMPTY;
    }
}
