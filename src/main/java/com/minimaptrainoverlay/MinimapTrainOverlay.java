package com.minimaptrainoverlay;

import com.mojang.blaze3d.platform.InputConstants;
import com.minimaptrainoverlay.config.TrainOverlayConfig;
import com.minimaptrainoverlay.gui.OverlayConfigScreen;
import com.minimaptrainoverlay.gui.WorldMapSettingsButton;
import com.minimaptrainoverlay.map.MinimapHook;
import com.minimaptrainoverlay.map.TrackData;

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

@Mod(value = MinimapTrainOverlay.MODID, dist = Dist.CLIENT)
public class MinimapTrainOverlay {
    public static final String MODID = "minimaptrainoverlay";

    public static final KeyMapping OPEN_SETTINGS = new KeyMapping(
            "key.minimaptrainoverlay.settings",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_F9,
            "key.categories.minimaptrainoverlay");

    public MinimapTrainOverlay(IEventBus modBus, ModContainer container) {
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
