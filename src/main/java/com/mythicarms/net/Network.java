package com.mythicarms.net;

import com.mythicarms.MythicArms;
import com.mythicarms.client.ClientAnims;
import com.mythicarms.power.Anim;
import com.mythicarms.power.PowerEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class Network {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MythicArms.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record KeyMessage(boolean down) {
    }

    public record AnimMessage(int entityId, Anim anim, int duration) {
    }

    public static void register() {
        CHANNEL.registerMessage(0, KeyMessage.class,
                (msg, buf) -> buf.writeBoolean(msg.down()),
                buf -> new KeyMessage(buf.readBoolean()),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        ServerPlayer sender = ctx.get().getSender();
                        if (sender != null) PowerEvents.onKey(sender, msg.down());
                    });
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, AnimMessage.class,
                (msg, buf) -> {
                    buf.writeVarInt(msg.entityId());
                    buf.writeEnum(msg.anim());
                    buf.writeVarInt(msg.duration());
                },
                buf -> new AnimMessage(buf.readVarInt(), buf.readEnum(Anim.class), buf.readVarInt()),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientAnims.start(msg.entityId(), msg.anim(), msg.duration())));
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendKey(boolean down) {
        CHANNEL.sendToServer(new KeyMessage(down));
    }

    public static void animate(ServerPlayer player, Anim anim, int duration) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new AnimMessage(player.getId(), anim, duration));
    }
}
