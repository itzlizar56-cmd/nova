package com.example.nova.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class SocialScreen extends Screen {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nova_friends.txt");
    private static final int LEFT = 150;
    private static String selected;

    private final Screen parent;
    private final List<String> friends = new ArrayList<>();
    private EditBox addBox;
    private EditBox messageBox;
    private String status = "";
    private String lastTyped = "";
    private long typedAt;
    private int seen = NovaClient.version;

    SocialScreen(Screen parent) {
        super(Component.literal("Nova Social"));
        this.parent = parent;
        try {
            if (Files.exists(FILE)) friends.addAll(Files.readAllLines(FILE));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private Button button(String label, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        addBox = new EditBox(font, 8, 24, 100, 20, Component.literal("Add friend"));
        addBox.setMaxLength(16);
        addRenderableWidget(addBox);
        button("Add", 112, 24, 34, this::addFriend);

        for (int i = 0; i < friends.size() && 64 + i * 26 < height - 130; i++) {
            String name = friends.get(i);
            button("", 8, 64 + i * 26, 138, () -> {
                selected = name;
                rebuildWidgets();
            });
        }
        int y = height - 108;
        for (String from : NovaClient.requests.stream().limit(2).toList()) {
            button("Accept", 30, y + 16, 68, () -> answer(from, true));
            button("Deny", 102, y + 16, 44, () -> answer(from, false));
            y += 38;
        }
        button("Back", 8, height - 28, 138, this::onClose);

        messageBox = null;
        if (selected != null) {
            messageBox = new EditBox(font, LEFT + 8, height - 28, width - LEFT - 70, 20, Component.literal("Message"));
            messageBox.setMaxLength(180);
            addRenderableWidget(messageBox);
            button("Send", width - 56, height - 28, 48, this::send);
            button("Remove", width - 62, 4, 56, () -> {
                friends.remove(selected);
                selected = null;
                save();
            });
        }
    }

    private void addFriend() {
        String name = addBox.getValue().trim();
        if (!name.matches("\\w{3,16}")) {
            status = "Enter a username";
            return;
        }
        if (minecraft.player != null) {
            // Added to the list once they accept
            NovaClient.sent.add(name.toLowerCase());
            minecraft.player.connection.sendCommand("msg " + name + " " + NovaClient.REQUEST);
            status = "Sent friend request";
            HeadToast.show("Request sent", name);
        } else {
            if (!friends.contains(name)) friends.add(name);
            status = "Added. Join a world first";
        }
        addBox.setValue("");
        save();
    }

    private void answer(String from, boolean yes) {
        NovaClient.requests.remove(from);
        if (yes && !friends.contains(from)) friends.add(from);
        if (minecraft.player != null) {
            minecraft.player.connection.sendCommand("msg " + from + " " + (yes ? NovaClient.ACCEPTED : NovaClient.DENIED));
        }
        save();
    }

    // Refreshes the screen when a request or answer arrives
    @Override
    public void tick() {
        if (seen == NovaClient.version) return;
        seen = NovaClient.version;
        try {
            if (Files.exists(FILE)) {
                friends.clear();
                friends.addAll(Files.readAllLines(FILE));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        String add = addBox.getValue();
        String message = messageBox == null ? "" : messageBox.getValue();
        rebuildWidgets();
        addBox.setValue(add);
        if (messageBox != null) messageBox.setValue(message);
    }

    private void send() {
        String text = messageBox.getValue().trim();
        if (text.isEmpty() || minecraft.player == null) return;
        minecraft.player.connection.sendCommand("msg " + selected + " " + MessageScreen.TAG + text);
        MessageScreen.add(selected, "You: " + text);
        messageBox.setValue("");
    }

    private void save() {
        try {
            Files.write(FILE, friends);
        } catch (IOException e) {
            e.printStackTrace();
        }
        rebuildWidgets();
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 257 || key == 335) { // Enter
            if (messageBox != null && messageBox.isFocused()) send();
            else if (addBox.isFocused()) addFriend();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private void face(GuiGraphics graphics, String name, int x, int y) {
        Skins.draw(graphics, name, x, y);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        graphics.fill(0, 0, LEFT, height, 0xF01B1230);
        graphics.fill(LEFT, 0, width, height, 0xF0120C22);
        graphics.fill(LEFT, 0, LEFT + 2, height, 0xFF8B5CF6);
        super.render(graphics, mouseX, mouseY, delta);

        // Drawn after the buttons so faces and names sit on top of them
        graphics.drawString(font, title, 8, 8, 0xC4B5FD);
        // Head preview of the name being typed
        String typed = addBox.getValue().trim();
        if (!typed.equals(lastTyped)) {
            lastTyped = typed;
            typedAt = System.currentTimeMillis();
        }
        // Wait until typing stops before looking the name up
        if (typed.matches("\\w{3,16}") && System.currentTimeMillis() - typedAt > 800) face(graphics, typed, LEFT - 24, 3);
        graphics.drawString(font, status, 8, 50, 0x55FF55);
        for (int i = 0; i < friends.size() && 64 + i * 26 < height - 130; i++) {
            int y = 64 + i * 26;
            face(graphics, friends.get(i), 10, y + 2);
            graphics.drawString(font, friends.get(i), 30, y + 6, friends.get(i).equals(selected) ? 0xC4B5FD : 0xFFFFFF);
        }
        int ry = height - 108;
        for (String from : NovaClient.requests.stream().limit(2).toList()) {
            face(graphics, from, 8, ry);
            graphics.drawString(font, from, 30, ry + 4, 0xFFFFFF);
            ry += 38;
        }
        if (selected == null) {
            graphics.drawCenteredString(font, "Pick a friend to chat", (LEFT + width) / 2, height / 2, 0xAAAAAA);
            return;
        }
        face(graphics, selected, LEFT + 8, 6);
        graphics.drawString(font, selected, LEFT + 30, 10, 0xFFFFFF);
        List<String> lines = MessageScreen.get(selected);
        int y = height - 44;
        for (int i = lines.size() - 1; i >= 0 && y > 30; i--) {
            var wrapped = font.split(Component.literal(lines.get(i)), width - LEFT - 20);
            for (int j = wrapped.size() - 1; j >= 0 && y > 30; j--, y -= 11) {
                graphics.drawString(font, wrapped.get(j), LEFT + 10, y, 0xFFFFFF);
            }
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
