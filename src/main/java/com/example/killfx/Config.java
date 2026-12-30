package com.example.killfx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;

public class Config {
    public static final String[] COLOR_NAMES = {"White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink"};
    public static final int[] COLORS = {0xFFFFFF, 0xFF2020, 0xFF8800, 0xFFEE22, 0x33FF55, 0x22EEFF, 0x3366FF, 0xAA33FF, 0xFF66CC};
    public static final String[] SOUND_NAMES = {"Lightning bolt thunder", "Amethyst block chime", "Anvil land", "Ender dragon growl", "Player levelup", "Wither spawn", "Bell use", "Firework rocket blast", "Totem use", "Experience orb pickup", "Blaze death", "Generic explode", "Ender dragon death", "Wither death", "Ghast scream", "Ghast death", "Enderman teleport", "Enderman scream", "Elder guardian curse", "Warden roar", "Warden sonic boom", "Villager no", "Villager yes", "Pig death", "Cow death", "Chicken death", "Cat ambient", "Wolf ambient", "Goat screaming ambient", "Creeper primed", "Zombie death", "Skeleton death", "Iron golem death", "Evoker prepare summon", "Ravager roar", "Phantom death", "Glass break", "Beacon activate", "Beacon deactivate", "End portal spawn", "Respawn anchor deplete", "Trident thunder", "Trident return", "Goat horn sound 0", "Toast challenge complete", "Arrow hit player", "Note block pling", "Shield break", "Firework rocket twinkle", "Allay death", "None"};
    private static final String[] SOUND_IDS = {"entity.lightning_bolt.thunder", "block.amethyst_block.chime", "block.anvil.land", "entity.ender_dragon.growl", "entity.player.levelup", "entity.wither.spawn", "block.bell.use", "entity.firework_rocket.blast", "item.totem.use", "entity.experience_orb.pickup", "entity.blaze.death", "entity.generic.explode", "entity.ender_dragon.death", "entity.wither.death", "entity.ghast.scream", "entity.ghast.death", "entity.enderman.teleport", "entity.enderman.scream", "entity.elder_guardian.curse", "entity.warden.roar", "entity.warden.sonic_boom", "entity.villager.no", "entity.villager.yes", "entity.pig.death", "entity.cow.death", "entity.chicken.death", "entity.cat.ambient", "entity.wolf.ambient", "entity.goat.screaming.ambient", "entity.creeper.primed", "entity.zombie.death", "entity.skeleton.death", "entity.iron_golem.death", "entity.evoker.prepare_summon", "entity.ravager.roar", "entity.phantom.death", "block.glass.break", "block.beacon.activate", "block.beacon.deactivate", "block.end_portal.spawn", "block.respawn_anchor.deplete", "item.trident.thunder", "item.trident.return", "item.goat_horn.sound.0", "ui.toast.challenge_complete", "entity.arrow.hit_player", "block.note_block.pling", "item.shield.break", "entity.firework_rocket.twinkle", "entity.allay.death"};
    public static final SoundEvent[] SOUNDS = new SoundEvent[SOUND_IDS.length + 1]; // last one is None

    public static final String[] PARTICLE_NAMES = {"Soul fire", "Flame", "Totem", "Heart", "End rod", "Snow"};
    public static final SimpleParticleType[] PARTICLES = {ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.FLAME,
            ParticleTypes.TOTEM_OF_UNDYING, ParticleTypes.HEART, ParticleTypes.END_ROD, ParticleTypes.SNOWFLAKE};
    public static final String[] SHAPES = {"spiral", "burst", "beam", "ring", "sphere", "fountain", "rain", "helix"};
    public static final String[] STRIKES = {"Lightning triple", "Lightning ring", "Lightning spiral",
            "Lightning cross", "Lightning storm", "Lightning square"};
    public static final int FIRST_STRIKE = 2 + 6 * 8;
    public static final String[] HYPIXEL = {"Hypixel anvil smash", "Hypixel gold rain", "Hypixel egg rain",
            "Hypixel blood explosion", "Hypixel tornado", "Hypixel fireworks"};
    public static final int FIRST_HYPIXEL = FIRST_STRIKE + 6;
    // Lightning, Explosion, then every particle in every shape: 50 in total
    public static final String[] TYPES = new String[FIRST_HYPIXEL + HYPIXEL.length];

    static {
        for (int i = 0; i < SOUND_IDS.length; i++) {
            SOUNDS[i] = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(SOUND_IDS[i]));
        }
        System.arraycopy(STRIKES, 0, TYPES, FIRST_STRIKE, STRIKES.length);
        System.arraycopy(HYPIXEL, 0, TYPES, FIRST_HYPIXEL, HYPIXEL.length);
        TYPES[0] = "Lightning";
        TYPES[1] = "Explosion";
        for (int i = 2; i < FIRST_STRIKE; i++) {
            TYPES[i] = PARTICLE_NAMES[(i - 2) / SHAPES.length] + " " + SHAPES[(i - 2) % SHAPES.length];
        }
    }

    public boolean enabled = true;
    public boolean vanillaBolt = false;
    public int color = 5;
    public int type = 0;
    public boolean streaks = true;
    public java.util.List<Integer> favoriteTypes = new java.util.ArrayList<>();
    public java.util.List<Integer> favoriteSounds = new java.util.ArrayList<>();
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
                c.type = Math.floorMod(c.type, TYPES.length);
                if (c.favoriteTypes == null) c.favoriteTypes = new java.util.ArrayList<>();
                if (c.favoriteSounds == null) c.favoriteSounds = new java.util.ArrayList<>();
                c.favoriteTypes.removeIf(i -> i == null || i < 0 || i >= TYPES.length);
                c.favoriteSounds.removeIf(i -> i == null || i < 0 || i >= SOUNDS.length);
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
