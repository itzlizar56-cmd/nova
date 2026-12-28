package com.example.nova.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class HubScreen extends Screen {
    static boolean popups = true;
    static boolean allowRequests = true;

    private final Screen parent;
    private boolean settings = false;

    HubScreen(Screen parent) {
        super(Component.literal("NOVA"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 155;
        int y = height / 2 - 10;
        if (!settings) {
            add("Social", x, y, 100, () -> minecraft.setScreen(new NovaClient.NovaScreen(this)));
            add("Wardrobe", x + 105, y, 100, () -> minecraft.setScreen(new WardrobeScreen(this)));
            add("Settings", x + 210, y, 100, () -> { settings = true; rebuildWidgets(); });
        } else {
            add("Pop-ups: " + (popups ? "ON" : "OFF"), x + 75, y - 25, 160,
                    () -> { popups = !popups; rebuildWidgets(); });
            add("Friend requests: " + (allowRequests ? "ON" : "OFF"), x + 75, y, 160,
                    () -> { allowRequests = !allowRequests; rebuildWidgets(); });
        }
        add("Back", width / 2 - 50, y + 40, 100, () -> {
            if (settings) { settings = false; rebuildWidgets(); } else onClose();
        });
    }

    private void add(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        int top = height / 2 - 70;
        graphics.fill(width / 2 - 170, top, width / 2 + 170, top + 140, 0xF01B1230);
        graphics.fill(width / 2 - 170, top, width / 2 + 170, top + 3, 0xFF8B5CF6);
        graphics.drawCenteredString(font, settings ? "NOVA SETTINGS" : "NOVA", width / 2, top + 14, 0xC4B5FD);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
