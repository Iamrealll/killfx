package com.example.killfx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Config {
    public static final String[] COLOR_NAMES = {"White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink"};
    public static final int[] COLORS = {0xFFFFFF, 0xFF2020, 0xFF8800, 0xFFEE22, 0x33FF55, 0x22EEFF, 0x3366FF, 0xAA33FF, 0xFF66CC};
    public static final String[] SOUND_NAMES = {"Thunder", "Chime", "Anvil", "Dragon", "Level up", "None"};
    public static final SoundEvent[] SOUNDS = {SoundEvents.LIGHTNING_BOLT_THUNDER, SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundEvents.ANVIL_LAND, SoundEvents.ENDER_DRAGON_GROWL, SoundEvents.PLAYER_LEVELUP, null};

    public boolean enabled = true;
    public boolean vanillaBolt = false;
    public int color = 5;
    public int sound = 0;
    public int volume = 100; // percent

    private static final Gson GSON = new Gson();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("killfx.json");
    }

    public static Config load() {
        try {
            Config c = GSON.fromJson(Files.readString(file()), Config.class);
            if (c != null) {
                c.color = Math.floorMod(c.color, COLORS.length);
                c.sound = Math.floorMod(c.sound, SOUNDS.length);
                return c;
            }
        } catch (IOException | RuntimeException ignored) {
            // no config yet, or a broken one: use defaults
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
