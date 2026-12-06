package com.mythicarms.entity;

import com.mythicarms.power.Powers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.AngerLevel;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.UUID;

/** A warden that never targets its summoner and vanishes when its time is up. */
public class ShadowWarden extends Warden {
    private UUID ownerId;
    private int lifeTicks = 1340; // about 7 seconds of emerging + 60 seconds

    public ShadowWarden(EntityType<? extends Warden> type, Level level) {
        super(type, level);
    }

    public void setOwner(Player owner) {
        this.ownerId = owner.getUUID();
        setPersistenceRequired();
        getBrain().setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, 2000L);
    }

    @Nullable
    public UUID getOwnerId() {
        return ownerId;
    }

    @Override
    public boolean canTargetEntity(@Nullable Entity entity) {
        if (entity != null && entity.getUUID().equals(ownerId)) return false;
        return super.canTargetEntity(entity);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker != null && attacker.getUUID().equals(ownerId)) return false;
        return super.hurt(source, amount);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();

        if (--lifeTicks <= 0) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 1.5, getZ(), 40, 0.5, 1.0, 0.5, 0.05);
            discard();
            return;
        }

        Player owner = ownerId == null ? null : level.getPlayerByUUID(ownerId);
        // Wardens spread darkness around them; keep the summoner clear of it.
        if (owner != null && distanceToSqr(owner) < 32 * 32) owner.removeEffect(MobEffects.DARKNESS);

        // Actively hunt everything else instead of waiting for vibrations.
        if (tickCount > 140 && tickCount % 20 == 0 && getTarget() == null) {
            level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(20),
                            e -> e != this && canTargetEntity(e) && Powers.isEnemyOf(ownerId, e))
                    .stream()
                    .min(Comparator.comparingDouble(this::distanceToSqr))
                    .ifPresent(target -> {
                        increaseAngerAt(target, AngerLevel.ANGRY.getMinimumAnger() + 20, false);
                        setAttackTarget(target);
                    });
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("SummonOwner", ownerId);
        tag.putInt("SummonLife", lifeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("SummonOwner")) ownerId = tag.getUUID("SummonOwner");
        if (tag.contains("SummonLife")) lifeTicks = tag.getInt("SummonLife");
    }
}
