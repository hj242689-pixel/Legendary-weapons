package com.mythicarms.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Copper boss: launching punch and a burning ground pound. */
public class PrototypeDefender extends AbstractMythicBoss {
    public PrototypeDefender(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW);
    }

    public static AttributeSupplier.Builder attributes() {
        return baseAttributes(140.0, 18.0, 0.24);
    }

    @Override
    public int duration(int action) {
        return switch (action) {
            case AWAKEN -> 100;
            case ATTACK_SPECIAL -> 40;
            default -> 26;
        };
    }

    @Override
    protected void meleeHit(LivingEntity target) {
        hit(target, 18.0F, 1.2, 0.8);
    }

    @Override
    protected void specialAttack() {
        ServerLevel level = (ServerLevel) level();
        playBossSound(SoundEvents.GENERIC_EXPLODE, 0.8F);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 150, 3.0, 0.2, 3.0, 0.1);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 8, 2.5, 0.3, 2.5, 0);
        shockwave(6);
        for (LivingEntity e : victims(7)) {
            hit(e, 20.0F, 1.5, 0.8);
            e.setSecondsOnFire(5);
        }
    }

    @Override
    protected SoundEvent attackSound() {
        return SoundEvents.IRON_GOLEM_ATTACK;
    }
}
