package com.minimaptrainoverlay.gui;

import com.minimaptrainoverlay.MinimapTrainOverlay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

/**
 * Opens NeoForge's generated configuration screen for this mod.
 *
 * <p>The screen is built from the {@code ModConfigSpec}, so every option declared in
 * {@code TrainOverlayConfig} shows up with the right widget (slider for ranges, toggle for
 * booleans, text field for the colour) and takes effect immediately — no restart, no file editing.
 * It is reachable in game through a key bind and through the button added to Xaero's world map.</p>
 */
public final class OverlayConfigScreen {
    private OverlayConfigScreen() {}

    public static void open(Screen parent) {
        ModContainer container = ModList.get().getModContainerById(MinimapTrainOverlay.MODID).orElse(null);
        if (container == null) {
            return;
        }
        Minecraft.getInstance().setScreen(new ConfigurationScreen(container, parent));
    }
}
