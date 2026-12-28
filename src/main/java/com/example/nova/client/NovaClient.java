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
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class NovaClient implements ClientModInitializer {
    static final String REQUEST = "[Nova] friend request";
    static final Set<String> requests = new LinkedHashSet<>();
    static final String ACCEPTED = "[Nova] friend accepted";
    static final String DENIED = "[Nova] friend denied";
    static final Set<String> sent = new java.util.HashSet<>(); // requests waiting for an answer
    static int version = 0; // goes up when the social screen needs refreshing

    private static void addFriend(String name) {
        var file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("nova_friends.txt");
        try {
            var list = new java.util.ArrayList<String>();
            if (java.nio.file.Files.exists(file)) list.addAll(java.nio.file.Files.readAllLines(file));
            if (!list.contains(name)) list.add(name);
            java.nio.file.Files.write(file, list);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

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

        // Answers to requests you sent
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            if (sender == null) return;
            String text = message.getString();
            boolean yes = text.contains(ACCEPTED);
            if ((yes || text.contains(DENIED)) && sent.remove(sender.getName().toLowerCase())) {
                if (yes) addFriend(sender.getName());
                version++;
                HeadToast.show(yes ? "Request accepted" : "Request denied", sender.getName());
            }
        });

        // Spots friend requests sent by private message
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            var me = net.minecraft.client.Minecraft.getInstance().player;
            if (HubScreen.allowRequests && sender != null && me != null && !sender.getName().equals(me.getGameProfile().getName())
                    && message.getString().contains(REQUEST)) {
                requests.add(sender.getName());
                version++;
                HeadToast.show("Friend request", sender.getName());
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

        // Column of Nova buttons on the title screen and the pause menu
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof TitleScreen) && !(screen instanceof PauseScreen)) return;
            int x = width - 85;
            int y = height / 2 - 60;

            Button host = button("Host", x, y, () -> client.setScreen(new ShareToLanScreen(screen)));
            // Hosting only works inside your own world
            host.active = client.hasSingleplayerServer() && !client.getSingleplayerServer().isPublished();
            Screens.getButtons(screen).add(host);
            Screens.getButtons(screen).add(button("Social", x, y + 24,
                    () -> client.setScreen(new SocialScreen(screen))));
            Screens.getButtons(screen).add(button("Wardrobe", x, y + 48,
                    () -> client.setScreen(new WardrobeScreen(screen))));
            Screens.getButtons(screen).add(button("Pictures", x, y + 72, () -> {
                File folder = new File(client.gameDirectory, "screenshots");
                folder.mkdirs();
                Util.getPlatform().openFile(folder);
            }));
            Screens.getButtons(screen).add(button("Settings", x, y + 96, () -> {
                HubScreen hub = new HubScreen(screen);
                hub.settings = true;
                client.setScreen(hub);
            }));
        });
    }

    private static Button button(String label, int x, int y, Runnable action) {
        return Button.builder(Component.literal(label).withStyle(ChatFormatting.LIGHT_PURPLE), b -> action.run())
                .bounds(x, y, 80, 20).build();
    }
}
