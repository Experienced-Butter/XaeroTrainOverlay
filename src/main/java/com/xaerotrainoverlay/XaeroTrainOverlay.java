package com.xaerotrainoverlay;

import com.xaerotrainoverlay.config.TrainOverlayConfig;
import com.xaerotrainoverlay.map.MinimapHook;
import com.xaerotrainoverlay.map.TrackData;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = XaeroTrainOverlay.MODID, dist = Dist.CLIENT)
public class XaeroTrainOverlay {
    public static final String MODID = "xaerotrainoverlay";

    public XaeroTrainOverlay(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, TrainOverlayConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        // Attach lazily: Xaero's Minimap builds its render handlers during its own client setup,
        // which may happen before or after ours.
        MinimapHook.tick();
        TrackData.tick();
    }
}
