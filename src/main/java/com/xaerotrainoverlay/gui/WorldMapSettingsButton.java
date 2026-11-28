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
    private static final String LABEL = "XTO";
    private static final int HEIGHT = 18;
    private static final int PADDING_X = 3;
    // Top-left, below Create's own train map toggle (which sits at 3,30 and is ~26 high) so the two
    // buttons and Xaero's map chrome do not overlap.
    private static final int OFFSET_X = 8;
    private static final int OFFSET_Y = 60;
    private static final String MAP_SCREEN = "xaero.map.gui.GuiMap";

    private WorldMapSettingsButton() {}

    /** Width follows the label so the text never spills out of the button. */
    private static int width() {
        return Minecraft.getInstance().font.width(LABEL) + PADDING_X * 2;
    }

    public static void onRender(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        if (!isWorldMap(screen)) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int x = OFFSET_X;
        int y = OFFSET_Y;
        int width = width();
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();
        boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + HEIGHT;

        graphics.fill(x, y, x + width, y + HEIGHT, hovered ? 0xFF2F4A6B : 0xCC1B1B1F);
        graphics.fill(x, y, x + width, y + 2, 0xFF7C57D4);
        graphics.drawString(Minecraft.getInstance().font, LABEL, x + PADDING_X, y + 5,
                hovered ? 0xFFFFEF9C : 0xFFE8F9F9, false);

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
        int x = OFFSET_X;
        int y = OFFSET_Y;
        int width = width();
        double mouseX = event.getMouseX();
        double mouseY = event.getMouseY();
        if (mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + HEIGHT) {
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
