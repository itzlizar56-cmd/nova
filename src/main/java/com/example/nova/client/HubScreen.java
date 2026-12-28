package com.example.nova.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import java.io.File;

public class HubScreen extends Screen {
    static boolean popups = true;
    static boolean allowRequests = true;

    private final Screen parent;
    boolean settings = false;

    HubScreen(Screen parent) {
        super(Component.literal("NOVA"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 155;
        int y = height / 2 - 10;
        if (!settings) {
            // Same column down the right side as the title screen
            int cx = width - 85;
            int top = height / 2 - 60;
            add("Host", cx, top, 80, () -> minecraft.setScreen(new ShareToLanScreen(this)));
            var host = (Button) children().get(children().size() - 1);
            host.active = minecraft.hasSingleplayerServer() && !minecraft.getSingleplayerServer().isPublished();
            add("Social", cx, top + 24, 80, () -> minecraft.setScreen(new SocialScreen(this)));
            add("Wardrobe", cx, top + 48, 80, () -> minecraft.setScreen(new WardrobeScreen(this)));
            add("Pictures", cx, top + 72, 80, () -> {
                File folder = new File(minecraft.gameDirectory, "screenshots");
                folder.mkdirs();
                Util.getPlatform().openFile(folder);
            });
            add("Settings", cx, top + 96, 80, () -> { settings = true; rebuildWidgets(); });
            add("Back", cx, top + 126, 80, this::onClose);
        } else {
            add("Pop-ups: " + (popups ? "ON" : "OFF"), x + 75, y - 25, 160,
                    () -> { popups = !popups; rebuildWidgets(); });
            add("Friend requests: " + (allowRequests ? "ON" : "OFF"), x + 75, y, 160,
                    () -> { allowRequests = !allowRequests; rebuildWidgets(); });
            add("Back", width / 2 - 50, y + 40, 100, () -> { settings = false; rebuildWidgets(); });
        }
    }

    private void add(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        if (settings) {
            int top = height / 2 - 70;
            graphics.fill(width / 2 - 170, top, width / 2 + 170, top + 140, 0xF01B1230);
            graphics.fill(width / 2 - 170, top, width / 2 + 170, top + 3, 0xFF8B5CF6);
            graphics.drawCenteredString(font, "NOVA SETTINGS", width / 2, top + 14, 0xC4B5FD);
        } else {
            graphics.fill(width - 90, 0, width, height, 0xF01B1230);
            graphics.fill(width - 90, 0, width - 87, height, 0xFF8B5CF6);
            graphics.drawCenteredString(font, "NOVA", width - 45, height / 2 - 76, 0xC4B5FD);
        }
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
