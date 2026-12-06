package com.mythicarms.power;

import com.mythicarms.MythicArms;
import com.mythicarms.net.Network;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per player power state: X key charging, whirlwind, earth slam and X cooldowns. */
public class PowerEvents {
    private static final int HAMMER_CHARGE = 60;   // 3 seconds
    private static final int SPIN_TICKS = 100;     // 5 seconds

    private static final class State {
        boolean xHeld;
        int charge;
        int spin;
        boolean slamming;
        int slamAge;
        int airTicks;
        boolean wasShift;
        long spinReady;
        long slamReady;
        long fangsReady;
        long wardenReady;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    private static boolean holds(ServerPlayer player, Item item) {
        return player.getMainHandItem().is(item);
    }

    private static boolean ready(ServerPlayer player, long readyAt) {
        long left = readyAt - player.serverLevel().getServer().getTickCount();
        if (left <= 0) return true;
        player.displayClientMessage(Component.literal("Cooldown: " + (left / 20 + 1) + "s"), true);
        return false;
    }

    private static long after(ServerPlayer player, int ticks) {
        return player.serverLevel().getServer().getTickCount() + ticks;
    }

    /** X key pressed or released (sent by the client). */
    public static void onKey(ServerPlayer player, boolean down) {
        if (!player.isAlive() || player.isSpectator()) return;
        State s = state(player);
        if (!down) {
            s.xHeld = false;
            if (s.charge > 0) {
                s.charge = 0;
                Network.animate(player, Anim.NONE, 0);
            }
            return;
        }
        if (holds(player, MythicArms.SURTR_FORGE.get())) {
            if (s.spin == 0 && !s.slamming && ready(player, s.spinReady)) {
                s.xHeld = true;
                s.charge = 0;
                Network.animate(player, Anim.CHARGE, HAMMER_CHARGE + 5);
            }
        } else if (holds(player, MythicArms.DREAD_SCYTHE.get())) {
            if (ready(player, s.fangsReady)) {
                s.fangsReady = after(player, 160);
                Powers.fangCircle(player);
            }
        } else if (holds(player, MythicArms.QUEEN_STAFF.get())) {
            if (ready(player, s.wardenReady) && Powers.summonWarden(player)) {
                s.wardenReady = after(player, 2400); // 2 minutes
            }
        }
    }

    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        State s = state(player);
        boolean hammer = holds(player, MythicArms.SURTR_FORGE.get());
        boolean shift = player.isShiftKeyDown();
        s.airTicks = player.onGround() ? 0 : s.airTicks + 1;

        // Hold X to charge the whirlwind
        if (s.xHeld) {
            if (!hammer) {
                s.xHeld = false;
                s.charge = 0;
                Network.animate(player, Anim.NONE, 0);
            } else {
                s.charge++;
                if (s.charge % 10 == 0) {
                    int bars = s.charge * 10 / HAMMER_CHARGE;
                    player.displayClientMessage(Component.literal("Charging [" + "|".repeat(bars) + ".".repeat(10 - bars) + "]"), true);
                    player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1.0F, 0.5F + s.charge / 60.0F);
                }
                if (s.charge >= HAMMER_CHARGE) {
                    s.xHeld = false;
                    s.charge = 0;
                    s.spin = 1;
                    s.spinReady = after(player, SPIN_TICKS + 200);
                    Network.animate(player, Anim.SPIN, SPIN_TICKS);
                }
            }
        }

        // Whirlwind
        if (s.spin > 0) {
            if (!hammer || s.spin > SPIN_TICKS) {
                s.spin = 0;
                Network.animate(player, Anim.NONE, 0);
            } else {
                Powers.whirlwindTick(player, s.spin++);
            }
        }

        // Earth slam: jump, then press shift in the air
        if (!s.slamming && hammer && shift && !s.wasShift && s.spin == 0 && s.airTicks >= 3
                && !player.getAbilities().flying && !player.isFallFlying() && !player.isInWater()
                && !player.onClimbable() && !player.isPassenger()
                && player.serverLevel().getServer().getTickCount() >= s.slamReady) {
            s.slamming = true;
            s.slamAge = 0;
            s.xHeld = false;
            s.charge = 0;
            player.setDeltaMovement(player.getDeltaMovement().x * 0.3, -1.8, player.getDeltaMovement().z * 0.3);
            player.hurtMarked = true;
            Network.animate(player, Anim.SLAM, 100);
        } else if (s.slamming) {
            s.slamAge++;
            player.fallDistance = 0;
            if (player.onGround()) {
                s.slamming = false;
                s.slamReady = after(player, 80);
                Powers.earthSlam(player);
            } else if (s.slamAge > 100 || player.isInWater() || player.getAbilities().flying) {
                s.slamming = false;
                Network.animate(player, Anim.NONE, 0);
            }
        }
        s.wasShift = shift;
    }

    @SubscribeEvent
    public void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            State s = STATES.get(player.getUUID());
            if (s != null && (s.slamming || s.spin > 0)) event.setCanceled(true);
        }
    }

    private static void reset(UUID id) {
        State s = STATES.get(id);
        if (s != null) {
            s.xHeld = false;
            s.charge = 0;
            s.spin = 0;
            s.slamming = false;
        }
    }

    @SubscribeEvent
    public void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            reset(player.getUUID());
            Network.animate(player, Anim.NONE, 0);
        }
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        reset(event.getEntity().getUUID()); // cooldowns stay, so relogging does not skip them
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) Scheduler.tick();
    }

    @SubscribeEvent
    public void serverStopped(ServerStoppedEvent event) {
        STATES.clear();
        Scheduler.clear();
    }
}
