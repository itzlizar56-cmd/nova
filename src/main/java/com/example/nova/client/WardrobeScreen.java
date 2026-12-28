package com.example.nova.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import java.util.function.BooleanSupplier;

public class WardrobeScreen extends Screen {
    private final Screen parent;

    WardrobeScreen(Screen parent) {
        super(Component.literal("Nova Wardrobe"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        toggle("Halo", 50, () -> Cosmetics.halo, () -> Cosmetics.halo = !Cosmetics.halo);
        toggle("Cape", 80, () -> Cosmetics.cape, () -> Cosmetics.cape = !Cosmetics.cape);
        toggle("Wings", 110, () -> Cosmetics.wings, () -> Cosmetics.wings = !Cosmetics.wings);
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
                .bounds(30, height - 40, 110, 20).build());
    }

    private void toggle(String name, int y, BooleanSupplier on, Runnable flip) {
        addRenderableWidget(Button.builder(Component.literal(name + (on.getAsBoolean() ? ": ON" : ": OFF")), b -> {
            flip.run();
            rebuildWidgets();
        }).bounds(30, y, 110, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        graphics.fill(20, 20, 150, height - 15, 0xF01B1230);
        graphics.fill(160, 20, width - 20, height - 15, 0xF0120C22);
        graphics.fill(20, 20, width - 20, 23, 0xFF8B5CF6);
        graphics.drawString(font, title, 30, 32, 0xC4B5FD);

        int x = (160 + width - 20) / 2;
        if (minecraft.player != null) {
            int y = height - 50;
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x, y, height / 4,
                    x - mouseX, y - height / 3 - mouseY, minecraft.player);
        } else {
            graphics.drawCenteredString(font, "Join a world to see your character", x, height / 2, 0xFFFFFF);
        }
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
