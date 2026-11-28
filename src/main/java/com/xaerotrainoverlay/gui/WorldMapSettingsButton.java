package com.xaerotrainoverlay.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Adds a small "train overlay settings" button to the top-right corner of Xaero's World Map screen.
 *
 * <p>Xaero's own settings page only lists its own options — there is no public API to register third
 * party entries there — so the next best thing is a button on the map screen itself that opens this
 * mod's configuration.</p>
 *
 * <p>Xaero's World Map is an optional dependency, so the screen is recognised by walking its class
 * hierarchy for {@code xaero.map.gui.GuiMap} instead of linking against it.</p>
 */
public final class WorldMapSettingsButton {
    private static final int SIZE = 18;
    private static final int MARGIN = 8;
    private static final String MAP_SCREEN = "xaero.map.gui.GuiMap";

    private WorldMapSettingsButton() {}

    public static void onRender(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        if (!isWorldMap(screen)) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int x = screen.width - SIZE - MARGIN;
        int y = MARGIN;
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();
        boolean hovered = mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE;

        graphics.fill(x, y, x + SIZE, y + SIZE, hovered ? 0xFF2F4A6B : 0xCC1B1B1F);
        graphics.fill(x, y, x + SIZE, y + 2, 0xFF7C57D4);
        graphics.drawString(Minecraft.getInstance().font, "XTO", x + 2, y + 5, hovered ? 0xFFFFEF9C : 0xFFE8F9F9, false);

        if (hovered) {
            graphics.renderTooltip(Minecraft.getInstance().font,
                    Component.translatable("xaerotrainoverlay.button.settings"), mouseX, mouseY);
        }
    }

    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        Screen screen = event.getScreen();
        if (event.getButton() != 0 || !isWorldMap(screen)) {
            return;
        }
        int x = screen.width - SIZE - MARGIN;
        int y = MARGIN;
        double mouseX = event.getMouseX();
        double mouseY = event.getMouseY();
        if (mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE) {
            OverlayConfigScreen.open(screen);
            event.setCanceled(true);
        }
    }

    private static boolean isWorldMap(Screen screen) {
        for (Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            if (MAP_SCREEN.equals(c.getName())) {
                return true;
            }
        }
        return false;
    }
}
