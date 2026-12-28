package com.example.nova.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.EditBox;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.toasts.SystemToast;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class NovaClient implements ClientModInitializer {
    private static final String REQUEST = "[Nova] friend request";
    static final Set<String> requests = new LinkedHashSet<>();

    @Override
    public void onInitializeClient() {
        Cosmetics.register();

        // Saves Nova chat messages so they show in the chat window
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            var me = net.minecraft.client.Minecraft.getInstance().player;
            String text = message.getString();
            int at = text.indexOf(MessageScreen.TAG);
            if (at >= 0 && sender != null && me != null && !sender.getName().equals(me.getGameProfile().getName())) {
                MessageScreen.add(sender.getName(), sender.getName() + ": " + text.substring(at + MessageScreen.TAG.length()));
            }
        });

        // Spots friend requests sent by private message
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            var me = net.minecraft.client.Minecraft.getInstance().player;
            if (HubScreen.allowRequests && sender != null && me != null && !sender.getName().equals(me.getGameProfile().getName())
                    && message.getString().contains(REQUEST)) {
                requests.add(sender.getName());
                var mc = net.minecraft.client.Minecraft.getInstance();
                if (HubScreen.popups) SystemToast.add(mc.getToasts(), SystemToast.SystemToastIds.PERIODIC_NOTIFICATION,
                        Component.literal("Friend request"), Component.literal(sender.getName() + " - press N"));
                me.displayClientMessage(Component.literal("Nova: friend request from " + sender.getName() + ". Press N."), false);
            }
        });

        // Press N in game to open the menu
        KeyMapping openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Open Nova menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "Nova"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                client.setScreen(new HubScreen(client.screen));
            }
        });

        // Adds a button to the top left of the title screen
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("Nova"),
                        b -> client.setScreen(new HubScreen(screen)))
                        .bounds(10, 10, 60, 20).build());
            }
        });
    }

    static class NovaScreen extends Screen {
        private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nova_friends.txt");
        private final Screen parent;
        private final List<String> friends = new ArrayList<>();
        private EditBox nameBox;
        private String status = "";

        NovaScreen(Screen parent) {
            super(Component.literal("Nova Social"));
            this.parent = parent;
            try {
                if (Files.exists(FILE)) friends.addAll(Files.readAllLines(FILE));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        @Override
        protected void init() {
            int x = width - 190;
            addRenderableWidget(Button.builder(Component.literal("Wardrobe"),
                    btn -> minecraft.setScreen(new WardrobeScreen(this)))
                    .bounds(10, 30, 90, 20).build());
            int ry = 115;
            for (String from : requests.stream().limit(3).toList()) {
                addRenderableWidget(Button.builder(Component.literal("Accept " + from), b -> {
                    requests.remove(from);
                    if (!friends.contains(from)) friends.add(from);
                    save();
                }).bounds(10, ry, 130, 20).build());
                addRenderableWidget(Button.builder(Component.literal("Ignore"), b -> {
                    requests.remove(from);
                    rebuildWidgets();
                }).bounds(145, ry, 45, 20).build());
                ry += 25;
            }
            nameBox = new EditBox(font, x + 10, 30, 120, 20, Component.literal("Friend name"));
            nameBox.setMaxLength(16);
            addRenderableWidget(nameBox);
            addRenderableWidget(Button.builder(Component.literal("Add"), b -> {
                String name = nameBox.getValue().trim();
                if (name.matches("\\w{3,16}") && !friends.contains(name)) {
                    friends.add(name);
                    if (minecraft.player != null) {
                        minecraft.player.connection.sendCommand("msg " + name + " " + REQUEST);
                        status = "Sent friend request";
                        if (HubScreen.popups) SystemToast.add(minecraft.getToasts(), SystemToast.SystemToastIds.PERIODIC_NOTIFICATION,
                                Component.literal("Friend request sent"), Component.literal("to " + name));
                    } else {
                        status = "Added (join a world to send)";
                    }
                    save();
                }
            }).bounds(x + 135, 30, 45, 20).build());

            // Shows as many friends as fit on screen
            for (int i = 0; i < friends.size() && 80 + i * 24 < height - 60; i++) {
                String name = friends.get(i);
                int y = 80 + i * 24;
                Button msg = Button.builder(Component.literal("Msg"),
                        b -> minecraft.setScreen(new MessageScreen(this, name)))
                        .bounds(x + 110, y, 45, 20).build();
                msg.active = minecraft.level != null;
                addRenderableWidget(msg);
                addRenderableWidget(Button.builder(Component.literal("X"), b -> {
                    friends.remove(name);
                    save();
                }).bounds(x + 160, y, 20, 20).build());
            }
            addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
                    .bounds(x + 10, height - 30, 170, 20).build());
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
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            renderBackground(graphics);
            graphics.fill(width - 190, 0, width, height, 0xF01B1230);
            graphics.fill(width - 190, 0, width - 188, height, 0xFF8B5CF6);
            graphics.drawString(font, title, width - 180, 12, 0xC4B5FD);
            for (int i = 0; i < friends.size() && 80 + i * 24 < height - 60; i++) {
                drawFace(graphics, friends.get(i), width - 180, 82 + i * 24);
                graphics.drawString(font, friends.get(i), width - 160, 86 + i * 24, 0xFFFFFF);
            }
            // Preview of the name being typed, or the last result
            String typed = nameBox.getValue().trim();
            if (!typed.isEmpty()) {
                boolean here = drawFace(graphics, typed, width - 180, 55);
                graphics.drawString(font, here ? typed : "Not in your world", width - 160, 59, 0xFFFFFF);
            } else {
                graphics.drawString(font, status, width - 180, 59, 0x55FF55);
            }
            super.render(graphics, mouseX, mouseY, delta);
        }

        // Faces can only be shown for players in the same world or server
        private boolean drawFace(GuiGraphics graphics, String name, int x, int y) {
            var connection = minecraft.getConnection();
            var info = connection == null ? null : connection.getPlayerInfo(name);
            if (info == null) return false;
            PlayerFaceRenderer.draw(graphics, info.getSkinLocation(), x, y, 16);
            return true;
        }

        @Override
        public void onClose() {
            minecraft.setScreen(parent);
        }
    }
}
