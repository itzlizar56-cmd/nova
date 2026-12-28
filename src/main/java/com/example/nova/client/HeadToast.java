package com.example.nova.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;

// Pop-up that slides in from the top right with a player's head
public class HeadToast implements Toast {
    private final String name;
    private final String line;

    private HeadToast(String line, String name) {
        this.line = line;
        this.name = name;
    }

    static void show(String line, String name) {
        if (HubScreen.popups) Minecraft.getInstance().getToasts().addToast(new HeadToast(line, name));
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long time) {
        graphics.fill(0, 0, width(), height(), 0xF01B1230);
        graphics.fill(0, 0, 3, height(), 0xFF8B5CF6);
        Skins.draw(graphics, name, 8, 8);
        var font = Minecraft.getInstance().font;
        graphics.drawString(font, line, 30, 7, 0x55FF55, false);
        graphics.drawString(font, name, 30, 18, 0xFFFFFF, false);
        return time < 6000 ? Visibility.SHOW : Visibility.HIDE;
    }
}
