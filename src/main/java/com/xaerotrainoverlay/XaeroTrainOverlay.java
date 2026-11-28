package com.xaerotrainoverlay;

import com.mojang.blaze3d.platform.InputConstants;
import com.xaerotrainoverlay.config.TrainOverlayConfig;
import com.xaerotrainoverlay.gui.OverlayConfigScreen;
import com.xaerotrainoverlay.gui.WorldMapSettingsButton;
import com.xaerotrainoverlay.map.MinimapHook;
import com.xaerotrainoverlay.map.TrackData;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = XaeroTrainOverlay.MODID, dist = Dist.CLIENT)
public class XaeroTrainOverlay {
    public static final String MODID = "xaerotrainoverlay";

    public static final KeyMapping OPEN_SETTINGS = new KeyMapping(
            "key.xaerotrainoverlay.settings",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_F9,
            "key.categories.xaerotrainoverlay");

    public XaeroTrainOverlay(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, TrainOverlayConfig.SPEC);
        modBus.addListener(this::registerKeys);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(WorldMapSettingsButton::onRender);
        NeoForge.EVENT_BUS.addListener(WorldMapSettingsButton::onMousePressed);
    }

    private void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_SETTINGS);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        // Attach lazily: Xaero's Minimap builds its render handlers during its own client setup,
        // which may happen before or after ours.
        MinimapHook.tick();
        TrackData.tick();

        while (OPEN_SETTINGS.consumeClick()) {
            OverlayConfigScreen.open(Minecraft.getInstance().screen);
        }
    }
}
