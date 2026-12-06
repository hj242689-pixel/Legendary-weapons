package com.mythicarms.client;

import com.mythicarms.power.Anim;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/** Which power animation each player is currently playing. */
public final class ClientAnims {
    public record Playing(Anim anim, long start, int duration) {
        public float age(float partialTick) {
            return ticks - start + partialTick;
        }
    }

    private static final Map<Integer, Playing> PLAYING = new HashMap<>();
    private static long ticks;

    public static void start(int entityId, Anim anim, int duration) {
        if (anim == Anim.NONE) PLAYING.remove(entityId);
        else PLAYING.put(entityId, new Playing(anim, ticks, duration));
    }

    static void tick() {
        ticks++;
        PLAYING.values().removeIf(p -> ticks - p.start() > p.duration());
        if (Minecraft.getInstance().level == null) PLAYING.clear();
    }

    public static Playing get(Entity entity) {
        return PLAYING.get(entity.getId());
    }
}
