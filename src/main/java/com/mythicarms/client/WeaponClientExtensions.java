package com.mythicarms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mythicarms.power.Anim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;

/** First person and third person weapon animations. */
public class WeaponClientExtensions implements IClientItemExtensions {

    private static final HumanoidModel.ArmPose POSE = HumanoidModel.ArmPose.create("MYTHICARMS_POWER", false,
            (model, entity, arm) -> pose(model, entity, arm));

    /** True while the scythe is held back with right click. */
    private static boolean isCharging(LivingEntity entity, ItemStack stack) {
        return entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.MAIN_HAND
                && entity.getUseItem().getItem() == stack.getItem();
    }

    @Nullable
    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (hand != InteractionHand.MAIN_HAND) return null;
        return isCharging(entity, stack) || ClientAnims.get(entity) != null ? POSE : null;
    }

    private static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        float partial = Minecraft.getInstance().getFrameTime();
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        var main = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        var off = arm == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;

        ClientAnims.Playing playing = ClientAnims.get(entity);
        if (playing == null) { // scythe raised high with both hands
            float t = Mth.clamp((entity.getTicksUsingItem() + partial) / 20.0F, 0, 1);
            both(main, off, -2.9F * t, side * 0.3F * t);
            return;
        }
        float age = playing.age(partial);
        float t = Mth.clamp(age / playing.duration(), 0, 1);
        switch (playing.anim()) {
            case CHARGE -> {
                float shake = Mth.sin(age * 2.5F) * 0.06F * Mth.clamp(age / 60.0F, 0, 1);
                both(main, off, -0.9F + shake, side * 0.5F);
            }
            case SPIN -> {
                main.xRot = -1.55F;
                main.yRot = side * 0.1F;
                off.xRot = -1.55F;
                off.yRot = side * 1.2F;
            }
            case SLAM -> both(main, off, -3.0F, side * 0.35F);
            case SMASH -> both(main, off, -0.5F, side * 0.35F);
            case SLASH -> both(main, off, Mth.lerp(Mth.clamp(age / 5.0F, 0, 1), -3.0F, -0.3F), side * 0.3F);
            case FANGS -> {
                main.xRot = -2.8F + Mth.sin(age * 0.8F) * 0.2F;
                main.zRot = side * 0.2F;
                off.xRot = -2.2F;
                off.zRot = -side * 0.6F;
            }
            case BEAM -> {
                main.xRot = -1.57F + model.head.xRot;
                main.yRot = model.head.yRot;
                off.xRot = -1.4F + model.head.xRot;
                off.yRot = model.head.yRot + side * 0.5F;
            }
            case SUMMON -> {
                float raise = Mth.clamp(t * 3, 0, 1);
                main.xRot = -3.0F * raise;
                off.xRot = -3.0F * raise;
                main.zRot = side * 0.4F;
                off.zRot = -side * 0.4F;
            }
            default -> {
            }
        }
    }

    private static void both(net.minecraft.client.model.geom.ModelPart main,
                             net.minecraft.client.model.geom.ModelPart off, float xRot, float inward) {
        main.xRot = xRot;
        off.xRot = xRot;
        main.yRot = -inward;
        off.yRot = inward;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equipProcess, float swingProcess) {
        if (arm != player.getMainArm()) return false;
        ClientAnims.Playing playing = ClientAnims.get((Player) player);
        boolean charging = isCharging(player, stack);
        if (playing == null && !charging) return false;

        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.translate(side * 0.56F, -0.52F + equipProcess * -0.6F, -0.72F);

        if (playing == null) {
            float t = Mth.clamp((player.getTicksUsingItem() + partialTick) / 20.0F, 0, 1);
            float shake = t >= 1 ? Mth.sin((player.tickCount + partialTick) * 2.5F) * 0.01F : 0;
            poseStack.translate(side * -0.2F * t + shake, 0.35F * t, 0.1F * t);
            poseStack.mulPose(Axis.XP.rotationDegrees(45 * t));
            poseStack.mulPose(Axis.ZP.rotationDegrees(side * -15 * t));
            return true;
        }

        float age = playing.age(partialTick);
        float t = Mth.clamp(age / playing.duration(), 0, 1);
        switch (playing.anim()) {
            case CHARGE -> {
                float power = Mth.clamp(age / 60.0F, 0, 1);
                float shake = Mth.sin(age * 2.5F) * 0.02F * power;
                poseStack.translate(side * 0.1F * power + shake, 0.1F * power, 0);
                poseStack.mulPose(Axis.ZP.rotationDegrees(side * -50 * power));
            }
            case SPIN -> {
                float angle = age * 40.0F;
                poseStack.translate(side * -0.56F + Mth.sin(angle * Mth.DEG_TO_RAD) * 0.7F, 0.1F,
                        Mth.cos(angle * Mth.DEG_TO_RAD) * 0.25F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(-90 * Mth.sin(angle * Mth.DEG_TO_RAD)));
                poseStack.mulPose(Axis.XP.rotationDegrees(-60));
            }
            case SLAM -> {
                float up = Mth.clamp(age / 4.0F, 0, 1);
                poseStack.translate(side * -0.35F * up, 0.35F * up, 0);
                poseStack.mulPose(Axis.XP.rotationDegrees(50 * up));
            }
            case SMASH -> {
                float back = 1 - t * t;
                poseStack.translate(side * -0.35F * back, -0.2F * back, -0.2F * back);
                poseStack.mulPose(Axis.XP.rotationDegrees(-95 * back));
            }
            case SLASH -> {
                float down = Mth.clamp(age / 5.0F, 0, 1);
                float back = 1 - Mth.clamp((age - 8) / 6.0F, 0, 1);
                poseStack.translate(side * -0.5F * back, Mth.lerp(down, 0.35F, -0.3F) * back, -0.2F * down * back);
                poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(down, 45, -100) * back));
            }
            case FANGS, SUMMON -> {
                float raise = Mth.sin(t * Mth.PI);
                poseStack.translate(side * -0.3F * raise, 0.4F * raise, 0);
                poseStack.mulPose(Axis.ZP.rotationDegrees(side * 20 * raise));
                poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(age * 0.6F) * 15 * raise));
            }
            case BEAM -> {
                float aim = Mth.clamp(age / 8.0F, 0, 1) * (1 - Mth.clamp((age - 15) / 5.0F, 0, 1));
                float kick = age > 10 && age < 14 ? 0.15F : 0;
                poseStack.translate(side * -0.25F * aim, 0.1F * aim, -0.15F * aim + kick);
                poseStack.mulPose(Axis.XP.rotationDegrees(-70 * aim));
            }
            default -> {
            }
        }
        return true;
    }
}
