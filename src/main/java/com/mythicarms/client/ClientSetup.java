package com.mythicarms.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mythicarms.ModContent;
import com.mythicarms.MythicArms;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.WardenRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = MythicArms.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final KeyMapping POWER_KEY = new KeyMapping("key.mythicarms.power",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.mythicarms");

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(POWER_KEY);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MythicArms.RISING_BLOCK.get(), RisingBlockRenderer::new);
        event.registerEntityRenderer(MythicArms.SHADOW_WARDEN.get(), WardenRenderer::new);
        event.registerEntityRenderer(ModContent.ANCIENT_GUARDIAN.get(),
                context -> new BossRenderer<>(context, BossRenderer.Style.GUARDIAN));
        event.registerEntityRenderer(ModContent.PROTOTYPE_DEFENDER.get(),
                context -> new BossRenderer<>(context, BossRenderer.Style.PROTOTYPE));
        event.registerEntityRenderer(ModContent.KEEPER.get(),
                context -> new BossRenderer<>(context, BossRenderer.Style.KEEPER));
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ModContent.CRAFTER_MENU.get(), CrafterScreen::new));
    }
}
