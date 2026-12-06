package com.mythicarms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mythicarms.MythicArms;
import com.mythicarms.entity.AbstractMythicBoss;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class BossRenderer<T extends AbstractMythicBoss> extends EntityRenderer<T> {
    public enum Style {
        GUARDIAN("ancient_guardian", 1.4F),
        PROTOTYPE("prototype_defender", 0.8F),
        KEEPER("keeper", 1.35F);

        final String name;
        final float scale;

        Style(String name, float scale) {
            this.name = name;
            this.scale = scale;
        }
    }

    private final Style style;
    private final ResourceLocation texture;

    public BossRenderer(EntityRendererProvider.Context context, Style style) {
        super(context);
        this.style = style;
        this.texture = new ResourceLocation(MythicArms.MODID, "textures/entity/" + style.name + ".png");
        this.shadowRadius = 1.0F;
    }

    @Override
    public void render(T boss, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        MeshModel model = MeshModel.get(style.name);
        float time = (boss.tickCount + partialTick) / 20.0F;
        int action = boss.getAction();
        boolean dying = boss.deathTime > 0;
        float progress = action == AbstractMythicBoss.IDLE ? 0
                : Mth.clamp((boss.tickCount - boss.actionStart + partialTick) / boss.duration(action), 0, 1);
        float death = dying ? Mth.clamp((boss.deathTime + partialTick) / AbstractMythicBoss.DEATH_TICKS, 0, 1) : 0;
        float walk = Mth.clamp(boss.walkAnimation.speed(partialTick) * 2.0F, 0, 1);
        float step = boss.walkAnimation.position(partialTick);

        String animation = null;
        float seconds = 0;
        MeshModel.Extra extra = null;
        boolean fallsOver = false;

        switch (style) {
            case GUARDIAN -> {
                if (dying) {
                    animation = "death";
                    seconds = death * model.length(animation);
                } else if (action == AbstractMythicBoss.AWAKEN) {
                    animation = "awaking";
                    seconds = progress * model.length(animation);
                } else if (action == AbstractMythicBoss.ATTACK_MELEE) {
                    animation = "attack_1";
                    seconds = progress * model.length(animation);
                } else if (action == AbstractMythicBoss.ATTACK_SPECIAL) {
                    animation = "attack_2";
                    seconds = progress * model.length(animation);
                } else if (walk > 0.1F) {
                    animation = "walking";
                    seconds = (time * 5.0F) % model.length(animation);
                } else {
                    animation = "stand_by";
                    seconds = time % model.length(animation);
                }
            }
            case PROTOTYPE -> {
                if (action == AbstractMythicBoss.AWAKEN && !dying) {
                    animation = "attivation";
                    seconds = progress * model.length(animation);
                } else {
                    animation = "stand_by";
                    seconds = time % model.length(animation);
                }
                // This model has no attack or walk animation, so arms and legs are moved here.
                float arms = 0;
                if (action == AbstractMythicBoss.ATTACK_MELEE) arms = swing(progress, 1.6F);
                if (action == AbstractMythicBoss.ATTACK_SPECIAL) arms = swing(progress, 2.8F);
                float armAngle = arms;
                float legAngle = Mth.sin(step * 0.6F) * 0.35F * walk;
                extra = bone -> switch (bone) {
                    case "arms" -> armAngle;
                    case "leg1" -> legAngle;
                    case "leg2" -> -legAngle;
                    default -> 0;
                };
                fallsOver = true;
            }
            case KEEPER -> {
                if (!dying && (action == AbstractMythicBoss.ATTACK_MELEE || action == AbstractMythicBoss.ATTACK_SPECIAL)) {
                    animation = "main";
                    seconds = progress * model.length(animation);
                }
                fallsOver = true;
            }
        }

        poseStack.pushPose();
        float bodyYaw = Mth.rotLerp(partialTick, boss.yBodyRotO, boss.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        if (fallsOver && dying) poseStack.mulPose(Axis.XP.rotationDegrees(90.0F * death * death));
        if (style == Style.KEEPER && !dying) {
            poseStack.translate(0, Mth.sin(time * 2.0F) * 0.08F + 0.05F, 0);
            poseStack.mulPose(Axis.XP.rotationDegrees(-8.0F * walk));
        }
        poseStack.scale(style.scale, style.scale, style.scale);
        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(boss.hurtTime > 0 || dying));
        model.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay,
                animation, seconds, extra);
        poseStack.popPose();
        super.render(boss, yaw, partialTick, poseStack, buffers, light);
    }

    /** Raise slowly, strike fast, then recover. */
    private static float swing(float progress, float height) {
        if (progress < 0.4F) return height * (progress / 0.4F);
        if (progress < 0.55F) return height - (height - 0.4F) * ((progress - 0.4F) / 0.15F);
        return 0.4F * (1 - (progress - 0.55F) / 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(T boss) {
        return texture;
    }
}
