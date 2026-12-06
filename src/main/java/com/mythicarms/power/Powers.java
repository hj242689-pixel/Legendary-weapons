package com.mythicarms.power;

import com.mythicarms.MythicArms;
import com.mythicarms.entity.AbstractMythicBoss;
import com.mythicarms.entity.RisingBlockEntity;
import com.mythicarms.entity.ShadowWarden;
import com.mythicarms.net.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Server side effects of every weapon power. */
public final class Powers {

    /** True if the summoner / weapon holder with this id is allowed to harm the entity automatically. */
    public static boolean isEnemyOf(@Nullable UUID ownerId, LivingEntity e) {
        if (!e.isAlive() || e instanceof ArmorStand || e.getUUID().equals(ownerId)) return false;
        if (e instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        if (e instanceof OwnableEntity pet && ownerId != null && ownerId.equals(pet.getOwnerUUID())) return false;
        if (e instanceof ShadowWarden warden && ownerId != null && ownerId.equals(warden.getOwnerId())) return false;
        return true;
    }

    private static boolean canHit(ServerPlayer player, LivingEntity e) {
        if (e == player || !isEnemyOf(player.getUUID(), e)) return false;
        return !(e instanceof Player other) || player.canHarmPlayer(other);
    }

    private static List<LivingEntity> targets(ServerPlayer player, AABB box) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, box, e -> canHit(player, e));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundSource.PLAYERS, volume, pitch);
    }

    // ---------------- Hammer ----------------

    public static void earthSlam(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        Set<UUID> alreadyHit = new HashSet<>();

        Network.animate(player, Anim.SMASH, 12);
        sound(player, SoundEvents.GENERIC_EXPLODE, 1.0F, 0.7F);
        sound(player, SoundEvents.ANVIL_LAND, 0.8F, 0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.2, player.getZ(), 4, 1, 0.1, 1, 0);

        for (int ring = 1; ring <= 7; ring++) {
            final int r = ring;
            Scheduler.later(r * 2 - 1, () -> {
                if (!player.isAlive() || player.serverLevel() != level) return;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if ((int) Math.round(Math.sqrt(dx * dx + dz * dz)) == r) {
                            raiseBlock(level, center.offset(dx, 0, dz));
                        }
                    }
                }
                AABB box = new AABB(center).inflate(r + 0.5, 2.5, r + 0.5);
                for (LivingEntity e : targets(player, box)) {
                    double dx = e.getX() - (center.getX() + 0.5);
                    double dz = e.getZ() - (center.getZ() + 0.5);
                    if (dx * dx + dz * dz > (r + 0.5) * (r + 0.5) || !alreadyHit.add(e.getUUID())) continue;
                    if (e.hurt(player.damageSources().playerAttack(player), 14.0F)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 0.8, 0));
                        e.hurtMarked = true;
                    }
                }
            });
        }
    }

    public static void raiseBlock(ServerLevel level, BlockPos column) {
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos pos = column.above(dy);
            BlockState state = level.getBlockState(pos);
            if (state.getRenderShape() != RenderShape.MODEL || state.getCollisionShape(level, pos).isEmpty()) continue;
            if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) continue;
            RisingBlockEntity block = MythicArms.RISING_BLOCK.get().create(level);
            if (block == null) return;
            block.setBlockState(state);
            block.moveTo(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5, 0, 0);
            level.addFreshEntity(block);
            return;
        }
    }

    /** Called every tick while the whirlwind is active. */
    static void whirlwindTick(ServerPlayer player, int age) {
        ServerLevel level = player.serverLevel();
        player.fallDistance = 0;

        if (age % 2 == 0) breakAround(player);

        if (age % 5 == 0) {
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.7F);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 1, player.getZ(), 6, 1.5, 0.2, 1.5, 0);
            level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.8, player.getZ(), 25, 1.2, 0.5, 1.2, 0.05);
        }

        if (age % 10 == 0) {
            for (LivingEntity e : targets(player, player.getBoundingBox().inflate(2.5, 0.5, 2.5))) {
                if (e.hurt(player.damageSources().playerAttack(player), 18.0F)) {
                    e.setSecondsOnFire(3);
                    e.knockback(1.0, player.getX() - e.getX(), player.getZ() - e.getZ());
                    e.hurtMarked = true;
                }
            }
        }
    }

    private static void breakAround(ServerPlayer player) {
        if (!player.mayBuild()) return;
        ServerLevel level = player.serverLevel();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        // Feet level and above only, so the player does not dig down.
        for (BlockPos mutable : BlockPos.betweenClosed(feet.offset(-2, 0, -2), feet.offset(2, 2, 2))) {
            BlockPos pos = mutable.immutable();
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            // Skips air, bedrock, obsidian and anything that stores items (chests, furnaces...).
            if (state.isAir() || hardness < 0 || hardness >= 50 || state.hasBlockEntity()) continue;
            if (!level.mayInteract(player, pos)) continue;
            if (MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player))) continue;
            level.destroyBlock(pos, true, player);
        }
    }

    // ---------------- Scythe ----------------

    public static void reaperSlash(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Network.animate(player, Anim.SLASH, 14);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.5F);
        sound(player, SoundEvents.EVOKER_PREPARE_ATTACK, 1.0F, 1.0F);

        Scheduler.later(5, () -> {
            if (!player.isAlive()) return;
            Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
            boolean hitSomething = false;
            for (LivingEntity e : targets(player, player.getBoundingBox().inflate(6, 3, 6))) {
                Vec3 to = e.position().subtract(player.position()).multiply(1, 0, 1);
                if (to.length() > 6 || (to.length() > 1.5 && to.normalize().dot(look) < 0.5)) continue;
                if (!player.hasLineOfSight(e)) continue;
                // One shot for normal mobs, heavy (but not absolute) damage for players.
                // Bosses are too strong to be one shot.
                float damage = e instanceof AbstractMythicBoss ? 40.0F : e instanceof Player ? 24.0F : 100000.0F;
                if (e.hurt(player.damageSources().playerAttack(player), damage)) {
                    hitSomething = true;
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0), player);
                    level.sendParticles(ParticleTypes.SOUL, e.getX(), e.getY() + 1, e.getZ(), 20, 0.3, 0.5, 0.3, 0.05);
                }
            }
            if (hitSomething) player.heal(8.0F);
            for (int i = 1; i <= 3; i++) {
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + look.x * i * 1.5,
                        player.getY() + 1, player.getZ() + look.z * i * 1.5, 2, 0.5, 0.4, 0.5, 0);
            }
            float angle = (float) Math.atan2(look.z, look.x);
            for (int i = 0; i < 12; i++) {
                double d = 1.5 + i * 1.1;
                fang(player, player.getX() + look.x * d, player.getZ() + look.z * d, angle, i);
            }
        });
    }

    public static void fangCircle(ServerPlayer player) {
        Network.animate(player, Anim.FANGS, 20);
        sound(player, SoundEvents.EVOKER_PREPARE_ATTACK, 1.2F, 0.8F);
        for (int ring = 0; ring < 3; ring++) {
            double radius = 1.8 + ring * 1.6;
            int count = 7 + ring * 5;
            for (int i = 0; i < count; i++) {
                float angle = (float) (i * Math.PI * 2 / count);
                fang(player, player.getX() + Math.cos(angle) * radius, player.getZ() + Math.sin(angle) * radius,
                        angle, 6 + ring * 4);
            }
        }
    }

    private static void fang(ServerPlayer player, double x, double z, float angle, int warmup) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = BlockPos.containing(x, player.getY() + 1, z);
        for (int i = 0; i < 5; i++, pos = pos.below()) {
            BlockPos below = pos.below();
            if (level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)
                    && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                level.addFreshEntity(new EvokerFangs(level, x, pos.getY(), z, angle, warmup, player));
                return;
            }
        }
    }

    // ---------------- Staff ----------------

    public static void sonicBeam(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Network.animate(player, Anim.BEAM, 20);
        sound(player, SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 1.5F);

        Scheduler.later(10, () -> {
            if (!player.isAlive() || player.serverLevel() != level) return;
            Vec3 start = player.getEyePosition().subtract(0, 0.2, 0);
            Vec3 look = player.getLookAngle();
            sound(player, SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 1.0F);
            Set<UUID> hit = new HashSet<>();
            for (int i = 1; i <= 24; i++) {
                Vec3 p = start.add(look.scale(i));
                level.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                for (LivingEntity e : targets(player, new AABB(p, p).inflate(1.0))) {
                    if (!hit.add(e.getUUID())) continue;
                    if (e.hurt(level.damageSources().sonicBoom(player), 20.0F)) {
                        e.push(look.x * 1.5, 0.4, look.z * 1.5);
                        e.hurtMarked = true;
                    }
                }
            }
        });
    }

    /** Returns false if the warden could not be summoned. */
    static boolean summonWarden(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof ShadowWarden w && w.isAlive() && player.getUUID().equals(w.getOwnerId())) {
                player.displayClientMessage(Component.literal("Your Warden is already here"), true);
                return false;
            }
        }
        ShadowWarden warden = MythicArms.SHADOW_WARDEN.get().create(level);
        if (warden == null) return false;
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        warden.moveTo(player.getX() + look.x * 4, player.getY(), player.getZ() + look.z * 4, player.getYRot(), 0);
        if (!level.noCollision(warden)) {
            warden.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
            if (!level.noCollision(warden)) {
                player.displayClientMessage(Component.literal("Not enough space for the Warden"), true);
                return false;
            }
        }
        warden.finalizeSpawn(level, level.getCurrentDifficultyAt(warden.blockPosition()),
                MobSpawnType.TRIGGERED, null, null);
        warden.setOwner(player);
        level.addFreshEntity(warden);
        Network.animate(player, Anim.SUMMON, 40);
        sound(player, SoundEvents.WARDEN_EMERGE, 2.0F, 1.0F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, warden.getX(), warden.getY() + 0.5, warden.getZ(), 40, 0.8, 0.5, 0.8, 0.05);
        return true;
    }
}
