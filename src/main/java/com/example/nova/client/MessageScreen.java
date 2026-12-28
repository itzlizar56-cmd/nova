package com.example.nova.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MessageScreen extends Screen {
    static final String TAG = "[Nova msg] ";
    // Chats are kept until Minecraft is closed
    private static final Map<String, List<String>> CHATS = new HashMap<>();

    private final Screen parent;
    private final String friend;
    private EditBox box;

    MessageScreen(Screen parent, String friend) {
        super(Component.literal("Chat with " + friend));
        this.parent = parent;
        this.friend = friend;
    }

    static void add(String friend, String line) {
        CHATS.computeIfAbsent(friend.toLowerCase(), k -> new ArrayList<>()).add(line);
    }

    @Override
    protected void init() {
        box = new EditBox(font, 20, height - 30, width - 160, 20, Component.literal("Message"));
        box.setMaxLength(180);
        addRenderableWidget(box);
        setInitialFocus(box);
        addRenderableWidget(Button.builder(Component.literal("Send"), b -> send())
                .bounds(width - 130, height - 30, 50, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
                .bounds(width - 70, height - 30, 50, 20).build());
    }

    private void send() {
        String text = box.getValue().trim();
        if (text.isEmpty() || minecraft.player == null) return;
        minecraft.player.connection.sendCommand("msg " + friend + " " + TAG + text);
        add(friend, "You: " + text);
        box.setValue("");
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 257 || key == 335) { // Enter
            send();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xC4B5FD);
        List<String> lines = CHATS.getOrDefault(friend.toLowerCase(), List.of());
        int y = height - 45;
        // Newest message at the bottom
        for (int i = lines.size() - 1; i >= 0 && y > 30; i--) {
            var wrapped = font.split(Component.literal(lines.get(i)), width - 40);
            for (int j = wrapped.size() - 1; j >= 0 && y > 30; j--, y -= 11) {
                graphics.drawString(font, wrapped.get(j), 20, y, 0xFFFFFF);
            }
        }
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
