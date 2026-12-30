package com.example.killfx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class ConfigScreen extends Screen {
    private final Config config = KillFxClient.config;
    private static final int SETTINGS = 0, FAVORITES = 1, SEARCH = 2;
    private int tab = SETTINGS;
    private int page;
    private String query = "";
    private EditBox searchBox;
    private final Map<Long, Float> glow = new HashMap<>();
    private final long openedAt = System.currentTimeMillis();

    public ConfigScreen() {
        super(Component.literal("Kill Effect Settings"));
    }

    @Override
    protected void init() {
        String[] tabs = {"Settings", "Favorites", "Search"};
        for (int i = 0; i < tabs.length; i++) {
            int target = i;
            button(tab == i ? "> " + tabs[i] : tabs[i], -100 + i * 68, 32, 64, () -> showTab(target));
        }
        if (tab == FAVORITES) {
            initFavorites();
        } else if (tab == SEARCH) {
            initSearch();
        } else {
            initSettings();
        }
    }

    private void initSearch() {
        if (searchBox == null) {
            searchBox = new EditBox(font, 0, 0, 200, 18, Component.literal("Search"));
            searchBox.setHint(Component.literal("Search effects and sounds..."));
            searchBox.setResponder(text -> {
                query = text;
                page = 0;
                rebuildWidgets();
            });
        }
        searchBox.setX(width / 2 - 100);
        searchBox.setY(56);
        addRenderableWidget(searchBox);
        setFocused(searchBox); // keeps typing working when the results refresh

        List<Integer> effects = matches(Config.TYPES);
        List<Integer> sounds = matches(Config.SOUND_NAMES);
        int pages = Math.max(1, (Math.max(effects.size(), sounds.size()) + 3) / 4);
        page %= pages;
        column(-102, 92, 4, effects, config.favoriteTypes, Config.TYPES, () -> config.type, i -> config.type = i);
        column(2, 92, 4, sounds, config.favoriteSounds, Config.SOUND_NAMES, () -> config.sound, i -> config.sound = i);
        pageButtons(pages);
    }

    private List<Integer> matches(String[] names) {
        String wanted = query.trim().toLowerCase(Locale.ROOT);
        List<Integer> found = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            if (names[i].toLowerCase(Locale.ROOT).contains(wanted)) found.add(i);
        }
        return found;
    }

    private void initSettings() {
        button("Effect: " + (config.enabled ? "On" : "Off"), -100, 56, 98, () -> {
            config.enabled = !config.enabled;
            rebuildWidgets();
        });
        button("Streaks: " + (config.streaks ? "On" : "Off"), 2, 56, 98, () -> {
            config.streaks = !config.streaks;
            rebuildWidgets();
        });
        picker(1, () -> "Effect: " + Config.TYPES[config.type],
                step -> config.type = Math.floorMod(config.type + step, Config.TYPES.length),
                config.favoriteTypes, () -> config.type);
        row(2, () -> "Bolt color: " + (config.vanillaBolt ? "Natural" : "Custom"), () -> config.vanillaBolt = !config.vanillaBolt);
        row(3, () -> "Color: " + Config.COLOR_NAMES[config.color], () -> config.color = (config.color + 1) % Config.COLORS.length);
        picker(4, () -> "Sound: " + Config.SOUND_NAMES[config.sound],
                step -> config.sound = Math.floorMod(config.sound + step, Config.SOUNDS.length),
                config.favoriteSounds, () -> config.sound);
        row(5, () -> "Volume: " + config.volume + "%", () -> config.volume = config.volume >= 200 ? 25 : config.volume + 25);
        button("Preview", -100, 200, 98, () -> {
            onClose();
            KillFxClient.preview(minecraft);
        });
        button("Done", 2, 200, 98, this::onClose);
    }

    private void initFavorites() {
        int longest = Math.max(config.favoriteTypes.size(), config.favoriteSounds.size());
        int pages = Math.max(1, (longest + 4) / 5);
        page %= pages;
        column(-102, 68, 5, config.favoriteTypes, config.favoriteTypes, Config.TYPES, () -> config.type, i -> config.type = i);
        column(2, 68, 5, config.favoriteSounds, config.favoriteSounds, Config.SOUND_NAMES, () -> config.sound, i -> config.sound = i);
        pageButtons(pages);
    }

    private void pageButtons(int pages) {
        button("Page " + (page + 1) + "/" + pages, -100, 200, 98, () -> {
            page = (page + 1) % pages;
            rebuildWidgets();
        });
        button("Done", 2, 200, 98, this::onClose);
    }

    // A page of entries: click a name to use it, click the star to favorite or unfavorite
    private void column(int left, int top, int perPage, List<Integer> shown, List<Integer> favs, String[] names,
                        IntSupplier current, IntConsumer choose) {
        for (int n = page * perPage; n < Math.min(shown.size(), (page + 1) * perPage); n++) {
            int id = shown.get(n);
            int y = top + (n - page * perPage) * 24;
            button((current.getAsInt() == id ? "> " : "") + names[id], left, y, 79, () -> {
                choose.accept(id);
                rebuildWidgets();
            });
            star(left + 80, y, favs, id);
        }
    }

    // Hollow when not a favorite, filled yellow when it is
    private void star(int x, int y, List<Integer> favs, int id) {
        Component icon = favs.contains(id)
                ? Component.literal("\u2605").withStyle(ChatFormatting.YELLOW)
                : Component.literal("\u2606");
        addRenderableWidget(new SmoothButton(width / 2 + x, y, 20, icon, glow, () -> {
            if (!favs.remove(Integer.valueOf(id))) favs.add(id);
            rebuildWidgets();
        }));
    }

    private void showTab(int target) {
        tab = target;
        page = 0;
        rebuildWidgets();
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(new SmoothButton(width / 2 + x, y, w, Component.literal(label), glow, action));
    }

    private void row(int index, Supplier<String> label, Runnable change) {
        button(label.get(), -100, 56 + index * 24, 200, () -> {
            change.run();
            rebuildWidgets();
        });
    }

    // "<", name, ">" and a star for long lists
    private void picker(int index, Supplier<String> label, IntConsumer change, List<Integer> list, IntSupplier current) {
        int y = 56 + index * 24;
        button("<", -100, y, 20, () -> {
            change.accept(-1);
            rebuildWidgets();
        });
        button(label.get(), -78, y, 134, () -> {
            change.accept(1);
            rebuildWidgets();
        });
        button(">", 58, y, 20, () -> {
            change.accept(1);
            rebuildWidgets();
        });
        star(80, y, list, current.getAsInt());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int left = width / 2 - 114, right = width / 2 + 114, top = 8, bottom = 228;
        // The panel unfolds from the middle when the menu opens
        float t = Math.min(1f, (System.currentTimeMillis() - openedAt) / 250f);
        float ease = 1f - (1f - t) * (1f - t) * (1f - t);
        int middle = (top + bottom) / 2, half = (int) ((bottom - top) / 2 * ease);
        top = middle - half;
        bottom = middle + half;
        graphics.fill(left, top, right, bottom, 0xE00C0C14);

        // Rainbow border, one pixel steps for a smooth gradient
        int w = right - left, h = bottom - top;
        for (int i = 0; i < w; i++) {
            graphics.fill(left + i, top, left + i + 1, top + 2, rgb(i));
            graphics.fill(right - i - 1, bottom - 2, right - i, bottom, rgb(w + h + i));
        }
        for (int i = 0; i < h; i++) {
            graphics.fill(right - 2, top + i, right, top + i + 1, rgb(w + i));
            graphics.fill(left, bottom - i - 1, left + 2, bottom - i, rgb(2 * w + h + i));
        }
        if (t < 1f) return; // show the contents once the panel is open

        super.render(graphics, mouseX, mouseY, delta); // buttons

        if (tab != SETTINGS) {
            int y = tab == SEARCH ? 80 : 56;
            graphics.drawCenteredString(font, "Effects", width / 2 - 52, y, 0xFFFFFFFF);
            graphics.drawCenteredString(font, "Sounds", width / 2 + 52, y, 0xFFFFFFFF);
        }

        // Title, one color per letter
        String text = title.getString();
        int x = width / 2 - font.width(text) / 2;
        for (int i = 0; i < text.length(); i++) {
            String letter = String.valueOf(text.charAt(i));
            graphics.drawString(font, letter, x, 18, rgb(i * 20));
            x += font.width(letter);
        }
    }

    // Color that shifts smoothly over time; offset spreads it across the screen
    private static int rgb(int offset) {
        float hue = ((System.currentTimeMillis() % 4000) / 4000f + offset / 600f) % 1f;
        return 0xFF000000 | Mth.hsvToRgb(hue, 0.85f, 1.0f);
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
