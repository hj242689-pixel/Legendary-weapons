package com.mythicarms.item;

import com.mythicarms.client.WeaponClientExtensions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** Hammer: 18 attack damage (9 hearts). Powers are handled in PowerEvents. */
public class SurtrForgeItem extends SwordItem {
    public SurtrForgeItem(Properties properties) {
        // 1 (player) + 4 (netherite) + 13 = 18
        super(Tiers.NETHERITE, 13, -3.2F, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("Jump, then press SHIFT: Earth Slam").withStyle(ChatFormatting.GOLD));
        tips.add(Component.literal("Hold X for 3 seconds: Forge Whirlwind").withStyle(ChatFormatting.GOLD));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new WeaponClientExtensions());
    }
}
