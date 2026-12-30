package com.example.killfx;

import java.util.function.Supplier;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ConfigScreen extends Screen {
    private final Config config = KillFxClient.config;

    public ConfigScreen() {
        super(Component.literal("Kill Effect Settings"));
    }

    @Override
    protected void init() {
        row(0, () -> "Effect: " + (config.enabled ? "On" : "Off"), () -> config.enabled = !config.enabled);
        row(1, () -> "Style: " + (config.vanillaBolt ? "Vanilla bolt" : "Colored bolt"), () -> config.vanillaBolt = !config.vanillaBolt);
        row(2, () -> "Color: " + Config.COLOR_NAMES[config.color], () -> config.color = (config.color + 1) % Config.COLORS.length);
        row(3, () -> "Sound: " + Config.SOUND_NAMES[config.sound], () -> config.sound = (config.sound + 1) % Config.SOUNDS.length);
        row(4, () -> "Volume: " + config.volume + "%", () -> config.volume = config.volume >= 200 ? 25 : config.volume + 25);

        addRenderableWidget(Button.builder(Component.literal("Preview"), b -> {
            onClose();
            KillFxClient.preview(minecraft);
        }).bounds(width / 2 - 100, 40 + 5 * 24, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 + 2, 40 + 5 * 24, 98, 20).build());
    }

    private void row(int index, Supplier<String> label, Runnable change) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            change.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 100, 40 + index * 24, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFF000000 | Config.COLORS[config.color]);
    }

    @Override
    public void onClose() {
        config.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
