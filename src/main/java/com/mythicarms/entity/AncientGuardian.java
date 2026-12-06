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

/** Deep Dark boss: heavy arm swipe and a sculk ground slam. */
public class AncientGuardian extends AbstractMythicBoss {
    public AncientGuardian(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.BLUE);
    }

    public static AttributeSupplier.Builder attributes() {
        return baseAttributes(150.0, 20.0, 0.25);
    }

    @Override
    public int duration(int action) {
        return switch (action) {
            case AWAKEN -> 80;
            case ATTACK_SPECIAL -> 44;
            default -> 30;
        };
    }

    @Override
    protected void meleeHit(LivingEntity target) {
        hit(target, 20.0F, 1.5, 0.3);
    }

    @Override
    protected void specialAttack() {
        ServerLevel level = (ServerLevel) level();
        playBossSound(SoundEvents.WARDEN_SONIC_BOOM, 0.7F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 0.3, getZ(), 120, 3.5, 0.2, 3.5, 0.05);
        shockwave(6);
        for (LivingEntity e : victims(7)) {
            hit(e, 24.0F, 1.0, 0.7);
            e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100), this);
        }
    }

    @Override
    protected SoundEvent attackSound() {
        return SoundEvents.WARDEN_ATTACK_IMPACT;
    }
}
