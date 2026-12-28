package com.example.nova.client;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.resources.ResourceLocation;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

// Looks up the public skin for a Java Edition username. No login or password needed.
public class Skins {
    private static final Map<String, ResourceLocation> FOUND = new ConcurrentHashMap<>();
    private static final Set<String> ASKED = new HashSet<>();

    static void draw(GuiGraphics graphics, String name, int x, int y) {
        String key = name.toLowerCase();
        if (ASKED.add(key)) CompletableFuture.runAsync(() -> fetch(name, key));
        ResourceLocation skin = FOUND.get(key);
        if (skin != null) PlayerFaceRenderer.draw(graphics, skin, x, y, 16);
        else graphics.fill(x, y, x + 16, y + 16, 0xFF8B5CF6); // shown while loading or if not found
    }

    private static void fetch(String name, String key) {
        try {
            var request = HttpRequest.newBuilder(URI.create("https://api.mojang.com/users/profiles/minecraft/" + name)).build();
            var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return;
            String id = JsonParser.parseString(response.body()).getAsJsonObject().get("id").getAsString();
            UUID uuid = UUID.fromString(id.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));

            Minecraft mc = Minecraft.getInstance();
            GameProfile profile = mc.getMinecraftSessionService().fillProfileProperties(new GameProfile(uuid, name), true);
            mc.execute(() -> mc.getSkinManager().registerSkins(profile, (type, location, texture) -> {
                if (type == MinecraftProfileTexture.Type.SKIN) FOUND.put(key, location);
            }, true));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
