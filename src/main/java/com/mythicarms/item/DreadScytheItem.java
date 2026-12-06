package com.mythicarms.item;

import com.mythicarms.client.WeaponClientExtensions;
import com.mythicarms.power.Powers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** Scythe: 12 attack damage (6 hearts), lifesteal, blindness, charged execution slash. */
public class DreadScytheItem extends SwordItem {
    public static final int CHARGE_TICKS = 20;

    public DreadScytheItem(Properties properties) {
        // 1 (player) + 4 (netherite) + 7 = 12
        super(Tiers.NETHERITE, 7, -2.8F, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        attacker.heal(4.0F); // 2 hearts
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0), attacker);
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (getUseDuration(stack) - timeLeft < CHARGE_TICKS) return;
        if (entity instanceof ServerPlayer player) {
            Powers.reaperSlash(player);
            player.getCooldowns().addCooldown(this, 200);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("Hits heal you and blind the target").withStyle(ChatFormatting.DARK_GREEN));
        tips.add(Component.literal("Hold RIGHT CLICK 1s, release: Reaper Slash").withStyle(ChatFormatting.DARK_GREEN));
        tips.add(Component.literal("Press X: Fang Circle").withStyle(ChatFormatting.DARK_GREEN));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new WeaponClientExtensions());
    }
}
