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
import net.minecraft.client.gui.screens.ChatScreen;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class NovaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Cosmetics.register();

        // Press N in game to open the menu
        KeyMapping openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Open Nova menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "Nova"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                client.setScreen(new NovaScreen(client.screen));
            }
        });

        // Adds a button to the top left of the title screen
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("Nova"),
                        b -> client.setScreen(new NovaScreen(screen)))
                        .bounds(10, 10, 60, 20).build());
            }
        });
    }

    static class NovaScreen extends Screen {
        private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nova_friends.txt");
        private final Screen parent;
        private final List<String> friends = new ArrayList<>();
        private EditBox nameBox;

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
            addRenderableWidget(Button.builder(Component.literal("Halo: " + (Cosmetics.halo ? "ON" : "OFF")), b -> {
                Cosmetics.halo = !Cosmetics.halo;
                rebuildWidgets();
            }).bounds(10, 30, 90, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Cape: " + (Cosmetics.cape ? "ON" : "OFF")), b -> {
                Cosmetics.cape = !Cosmetics.cape;
                rebuildWidgets();
            }).bounds(10, 55, 90, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Wings: " + (Cosmetics.wings ? "ON" : "OFF")), b -> {
                Cosmetics.wings = !Cosmetics.wings;
                rebuildWidgets();
            }).bounds(10, 80, 90, 20).build());
            nameBox = new EditBox(font, x + 10, 30, 120, 20, Component.literal("Friend name"));
            nameBox.setMaxLength(16);
            addRenderableWidget(nameBox);
            addRenderableWidget(Button.builder(Component.literal("Add"), b -> {
                String name = nameBox.getValue().trim();
                if (name.matches("\\w{3,16}") && !friends.contains(name)) {
                    friends.add(name);
                    save();
                }
            }).bounds(x + 135, 30, 45, 20).build());

            // Shows as many friends as fit on screen
            for (int i = 0; i < friends.size() && 60 + i * 24 < height - 60; i++) {
                String name = friends.get(i);
                int y = 60 + i * 24;
                Button msg = Button.builder(Component.literal("Msg"),
                        b -> minecraft.setScreen(new ChatScreen("/msg " + name + " ")))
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
            graphics.fill(width - 190, 0, width, height, 0xE0151520);
            graphics.fill(width - 190, 0, width - 188, height, 0xFF8B5CF6);
            graphics.drawString(font, title, width - 180, 12, 0xC4B5FD);
            for (int i = 0; i < friends.size() && 60 + i * 24 < height - 60; i++) {
                graphics.drawString(font, friends.get(i), width - 180, 66 + i * 24, 0xFFFFFF);
            }
            super.render(graphics, mouseX, mouseY, delta);
        }

        @Override
        public void onClose() {
            minecraft.setScreen(parent);
        }
    }
}
