package com.example.killfx;

import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class SmoothButton extends AbstractWidget {
    private final Runnable action;
    // Kept by the screen, so the glow survives the menu being rebuilt after a click
    private final Map<Long, Float> glow;
    private long last = System.currentTimeMillis();

    public SmoothButton(int x, int y, int w, Component label, Map<Long, Float> glow, Runnable action) {
        super(x, y, w, 20, label);
        this.glow = glow;
        this.action = action;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        long key = ((long) getX() << 32) | getY();
        float amount = glow.getOrDefault(key, 0f);
        // Ease toward 1 while hovered and back to 0 afterwards, at the same speed on any frame rate
        float step = 1f - (float) Math.exp(-(now - last) / 70.0);
        amount += ((isHovered() ? 1f : 0f) - amount) * step;
        last = now;
        glow.put(key, amount);

        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        int shade = 0x22 + (int) (amount * 0x22);
        int fill = 0xFF000000 | (shade << 16) | (shade << 8) | (shade + 14);
        g.fill(x + 1, y, x + w - 1, y + h, fill);
        g.fill(x, y + 1, x + w, y + h - 1, fill);

        // Rainbow underline that grows from the middle
        int half = (int) (amount * (w / 2 - 2));
        for (int i = -half; i < half; i++) {
            float hue = ((now % 4000) / 4000f + (x + w / 2 + i) / 600f) % 1f;
            g.fill(x + w / 2 + i, y + h - 2, x + w / 2 + i + 1, y + h - 1, 0xFF000000 | Mth.hsvToRgb(hue, 0.85f, 1f));
        }

        var font = Minecraft.getInstance().font;
        Component text = getMessage();
        g.enableScissor(x + 3, y, x + w - 3, y + h);
        int textX = Math.max(x + 3, x + (w - font.width(text)) / 2);
        g.drawString(font, text, textX, y + 6, 0xFFFFFFFF);
        g.disableScissor();
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        action.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
