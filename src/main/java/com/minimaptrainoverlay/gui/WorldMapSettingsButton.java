package com.minimaptrainoverlay.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Adds a small "train overlay settings" button to Xaero's World Map screen, right next to Create's own
 * train map toggle.
 *
 * <p>Xaero's own settings page only lists its own options — there is no public API to register third
 * party entries there — so the button lives on the map screen. It sits beside Create's toggle, because
 * the two control the same feature, and copies its dimensions so they read as one control group.
 * Create's own panel API drags in Catnip types (shaded inside Ponder, not on the compile classpath),
 * so its size is read reflectively and the panel is drawn locally in the same style.</p>
 *
 * <p>Xaero's World Map is an optional dependency, so the screen is recognised by walking its class
 * hierarchy for {@code xaero.map.gui.GuiMap} instead of linking against it.</p>
 */
public final class WorldMapSettingsButton {
    private static final String LABEL = "XTO";
    private static final String MAP_SCREEN = "xaero.map.gui.GuiMap";

    /** Create draws its train map toggle here (see {@code TrainMapManager#renderToggleWidget}). */
    private static final int CREATE_WIDGET_X = 3;
    private static final int CREATE_WIDGET_Y = 30;
    private static final int GAP = 3;
    private static final int FALLBACK_WIDTH = 44;
    private static final int FALLBACK_HEIGHT = 20;

    private static Integer createPanelWidth;
    private static Integer createPanelHeight;

    private WorldMapSettingsButton() {}

    public static void onRender(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        if (!isWorldMap(screen)) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int x = x();
        int y = y();
        int width = width();
        int height = height();
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();
        boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;

        graphics.fill(x, y, x + width, y + height, hovered ? 0xE02F4A6B : 0xE01B1B1F);
        graphics.fill(x, y, x + width, y + 1, 0xFF7C57D4);
        graphics.fill(x, y + height - 1, x + width, y + height, 0xFF0A0A0C);

        int labelX = x + (width - Minecraft.getInstance().font.width(LABEL)) / 2;
        graphics.drawString(Minecraft.getInstance().font, LABEL, labelX, y + (height - 8) / 2 + 1,
                hovered ? 0xFFFFEF9C : 0xFFE8F9F9, false);

        if (hovered) {
            graphics.renderTooltip(Minecraft.getInstance().font,
                    Component.translatable("minimaptrainoverlay.button.settings"), mouseX, mouseY);
        }
    }

    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        Screen screen = event.getScreen();
        if (event.getButton() != 0 || !isWorldMap(screen)) {
            return;
        }
        int x = x();
        int y = y();
        double mouseX = event.getMouseX();
        double mouseY = event.getMouseY();
        if (mouseX >= x && mouseX < x + width() && mouseY >= y && mouseY < y + height()) {
            OverlayConfigScreen.open(screen);
            event.setCanceled(true);
        }
    }

    /** Stacked directly under Create's toggle, in the same column. */
    private static int x() {
        return CREATE_WIDGET_X;
    }

    /** Top edge of the button: right below Create's train map toggle panel. */
    private static int y() {
        return CREATE_WIDGET_Y + height() + GAP;
    }

    /** Follows the label so the text never spills out. */
    private static int width() {
        return Math.max(createPanelWidth(), Minecraft.getInstance().font.width(LABEL) + 10);
    }

    private static int height() {
        if (createPanelHeight == null) {
            createPanelHeight = FALLBACK_HEIGHT;
            try {
                Object panel = createPanel();
                if (panel != null) {
                    createPanelHeight = (int) panel.getClass().getMethod("getHeight").invoke(panel);
                }
            } catch (Throwable ignored) {
                // Keep the fallback.
            }
        }
        return createPanelHeight;
    }

    private static int createPanelWidth() {
        if (createPanelWidth == null) {
            createPanelWidth = FALLBACK_WIDTH;
            try {
                Object panel = createPanel();
                if (panel != null) {
                    createPanelWidth = (int) panel.getClass().getMethod("getWidth").invoke(panel);
                }
            } catch (Throwable ignored) {
                // Keep the fallback.
            }
        }
        return createPanelWidth;
    }

    private static Object createPanel() throws Exception {
        Class<?> textures = Class.forName("com.simibubi.create.foundation.gui.AllGuiTextures");
        return textures.getField("TRAINMAP_TOGGLE_PANEL").get(null);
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
