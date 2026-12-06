package com.mythicarms.entity;

import com.mythicarms.power.Powers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

/** Shared behaviour: boss bar, wake up, two timed attacks, arena home and death animation. */
public abstract class AbstractMythicBoss extends Monster {
    public static final int IDLE = 0;
    public static final int ATTACK_MELEE = 1;
    public static final int ATTACK_SPECIAL = 2;
    public static final int AWAKEN = 3;
    public static final int DEATH_TICKS = 60;

    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(AbstractMythicBoss.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossBar;
    private boolean awake;
    private int actionTicks;
    private int specialCooldown = 60;
    private int meleeCooldown;
    @Nullable
    private BlockPos home;
    /** Client only: tickCount at which the current action began. */
    public int actionStart;

    protected AbstractMythicBoss(EntityType<? extends Monster> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        this.bossBar = new ServerBossEvent(getDisplayName(), color, BossEvent.BossBarOverlay.PROGRESS);
        this.xpReward = 250;
        setPersistenceRequired();
    }

    protected static AttributeSupplier.Builder baseAttributes(double health, double damage, double speed) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    public abstract int duration(int action);

    /** Tick within the action at which damage is dealt. */
    protected int hitTick(int action) {
        return duration(action) / 2;
    }

    protected abstract void meleeHit(LivingEntity target);

    protected abstract void specialAttack();

    protected abstract SoundEvent attackSound();

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FightGoal());
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ACTION, IDLE);
    }

    public int getAction() {
        return this.entityData.get(ACTION);
    }

    private void setAction(int action) {
        this.entityData.set(ACTION, action);
        this.actionTicks = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) this.actionStart = this.tickCount;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home == null) home = blockPosition();
        restrictTo(home, 14);
        bossBar.setProgress(getHealth() / getMaxHealth());

        if (specialCooldown > 0) specialCooldown--;
        if (meleeCooldown > 0) meleeCooldown--;

        LivingEntity target = getTarget();
        if (!awake && target != null) {
            awake = true;
            setAction(AWAKEN);
            playBossSound(attackSound(), 0.6F);
        }

        int action = getAction();
        if (action == IDLE) return;
        actionTicks++;
        getNavigation().stop();
        if (action == ATTACK_MELEE && actionTicks == hitTick(action)) {
            if (target != null && target.isAlive() && distanceTo(target) < reach(target) + 1.0) meleeHit(target);
        } else if (action == ATTACK_SPECIAL && actionTicks == hitTick(action)) {
            specialAttack();
        }
        if (actionTicks >= duration(action)) setAction(IDLE);
    }

    private double reach(LivingEntity target) {
        return getBbWidth() / 2 + target.getBbWidth() / 2 + 2.0;
    }

    /** Everyone close enough to be caught by an area attack. */
    protected List<LivingEntity> victims(double radius) {
        AABB box = getBoundingBox().inflate(radius, 3, radius);
        return level().getEntitiesOfClass(LivingEntity.class, box, e -> e != this && e.isAlive()
                && distanceTo(e) <= radius + 1
                && !(e instanceof AbstractMythicBoss)
                && (e instanceof Player p ? !p.isCreative() && !p.isSpectator() : e == getTarget() || e instanceof ShadowWarden));
    }

    protected void hit(LivingEntity target, float damage, double knockback, double lift) {
        if (target.hurt(damageSources().mobAttack(this), damage)) {
            target.knockback(knockback, getX() - target.getX(), getZ() - target.getZ());
            target.setDeltaMovement(target.getDeltaMovement().add(0, lift, 0));
            target.hurtMarked = true;
        }
    }

    protected void shockwave(int radius) {
        ServerLevel level = (ServerLevel) level();
        BlockPos center = blockPosition();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int ring = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
                if (ring == radius || ring == radius / 2) Powers.raiseBlock(level, center.offset(dx, 0, dz));
            }
        }
    }

    protected void playBossSound(SoundEvent sound, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.HOSTILE, 2.0F, pitch);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (getAction() == AWAKEN && !source.is(DamageTypes.FELL_OUT_OF_WORLD)
                && !source.is(DamageTypes.GENERIC_KILL)) return false;
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN)) return false;
        return super.hurt(source, amount);
    }

    @Override
    protected void tickDeath() {
        ++this.deathTime;
        if (this.deathTime >= DEATH_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Awake", awake);
        if (home != null) tag.putLong("Home", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        awake = tag.getBoolean("Awake");
        if (tag.contains("Home")) home = BlockPos.of(tag.getLong("Home"));
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    private class FightGoal extends Goal {
        private int repath;

        FightGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (getAction() != IDLE) return;

            double distance = distanceTo(target);
            if (specialCooldown == 0 && distance < 9 && hasLineOfSight(target)) {
                specialCooldown = 140;
                setAction(ATTACK_SPECIAL);
                playBossSound(attackSound(), 0.8F);
            } else if (distance < reach(target)) {
                getNavigation().stop();
                if (meleeCooldown == 0) {
                    meleeCooldown = duration(ATTACK_MELEE) + 10;
                    setAction(ATTACK_MELEE);
                    playBossSound(attackSound(), 1.0F);
                }
            } else if (--repath <= 0) {
                repath = 10;
                getNavigation().moveTo(target, 1.0);
            }
        }
    }
}
