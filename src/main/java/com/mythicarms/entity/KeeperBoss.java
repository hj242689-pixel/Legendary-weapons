package com.mythicarms.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Graveyard boss: withering strikes and a soul burst that blinds. */
public class KeeperBoss extends AbstractMythicBoss {
    public KeeperBoss(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder attributes() {
        return baseAttributes(120.0, 16.0, 0.28);
    }

    @Override
    public int duration(int action) {
        return switch (action) {
            case AWAKEN -> 40;
            case ATTACK_SPECIAL -> 50;
            default -> 30;
        };
    }

    @Override
    protected void meleeHit(LivingEntity target) {
        hit(target, 16.0F, 1.0, 0.2);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1), this);
    }

    @Override
    protected void specialAttack() {
        ServerLevel level = (ServerLevel) level();
        playBossSound(SoundEvents.WITHER_SHOOT, 0.6F);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1, getZ(), 160, 3.5, 0.8, 3.5, 0.08);
        for (LivingEntity e : victims(8)) {
            hit(e, 18.0F, 0.8, 0.4);
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80), this);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), this);
        }
    }

    @Override
    protected SoundEvent attackSound() {
        return SoundEvents.WITHER_SKELETON_HURT;
    }
}
