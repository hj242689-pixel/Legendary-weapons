package com.mythicarms.client;

import com.mojang.math.Axis;
import com.mythicarms.MythicArms;
import com.mythicarms.net.Network;
import com.mythicarms.power.Anim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MythicArms.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static boolean keyWasDown;

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isPaused()) ClientAnims.tick();

        LocalPlayer player = mc.player;
        if (player == null) {
            keyWasDown = false;
            return;
        }
        boolean down = mc.screen == null && ClientSetup.POWER_KEY.isDown();
        if (down != keyWasDown) {
            keyWasDown = down;
            Network.sendKey(down);
        }

        // Player movement is decided on the client, so the whirlwind moves the player here.
        ClientAnims.Playing playing = ClientAnims.get(player);
        if (playing != null && playing.anim() == Anim.SPIN && !mc.isPaused()) {
            Vec3 forward = Vec3.directionFromRotation(0, player.getYRot()).scale(0.4);
            player.setDeltaMovement(forward.x, player.getDeltaMovement().y, forward.z);
        }
    }

    /** Third person: spin the whole body during the whirlwind. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderPre(RenderPlayerEvent.Pre event) {
        ClientAnims.Playing playing = ClientAnims.get(event.getEntity());
        if (playing == null || playing.anim() != Anim.SPIN) return;
        event.getPoseStack().pushPose();
        event.getPoseStack().mulPose(Axis.YP.rotationDegrees(playing.age(event.getPartialTick()) * 40.0F));
        SPINNING.add(event.getEntity().getId());
    }

    private static final java.util.Set<Integer> SPINNING = new java.util.HashSet<>();

    @SubscribeEvent
    public static void renderPost(RenderPlayerEvent.Post event) {
        if (SPINNING.remove(event.getEntity().getId())) event.getPoseStack().popPose();
    }
}
