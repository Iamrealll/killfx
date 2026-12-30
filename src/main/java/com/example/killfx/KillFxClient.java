package com.example.killfx;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.block.Blocks;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class KillFxClient implements ClientModInitializer {
    // Entities that already got their effect, so it only plays once
    private final Set<Integer> done = new HashSet<>();
    private ClientLevel lastLevel;

    static Config config;
    public static long tintUntil;

    // Your recent crystal hits and anchor uses: where and when
    private final List<Vec3> blasts = new ArrayList<>();
    private final List<Long> blastTimes = new ArrayList<>();
    private long ticks;

    // Bolts waiting to strike
    private static final List<Vec3> strikes = new ArrayList<>();
    private static final List<Integer> delays = new ArrayList<>();

    private static void strikeLater(int delay, double x, double y, double z) {
        strikes.add(new Vec3(x, y, z));
        delays.add(delay);
    }

    private static void pattern(int style, double x, double y, double z) {
        int count = style == 0 ? 3 : style == 3 ? 5 : style == 4 ? 10 : 8;
        for (int i = 0; i < count; i++) {
            double turn = i * Math.PI * 2 / count;
            double dx = 0, dz = 0;
            int delay = 0;
            switch (style) {
                case 0 -> delay = i * 6;
                case 1 -> { dx = Math.cos(turn) * 3; dz = Math.sin(turn) * 3; }
                case 2 -> {
                    dx = Math.cos(turn) * (1 + i * 0.5);
                    dz = Math.sin(turn) * (1 + i * 0.5);
                    delay = i * 2;
                }
                case 3 -> { // middle first, then four arms
                    if (i > 0) {
                        dx = i == 1 ? 3 : i == 2 ? -3 : 0;
                        dz = i == 3 ? 3 : i == 4 ? -3 : 0;
                    }
                }
                case 4 -> {
                    dx = (Math.random() - 0.5) * 10;
                    dz = (Math.random() - 0.5) * 10;
                    delay = i * 3;
                }
                default -> { // square: corners and edge middles
                    int[][] points = {{1, 1}, {1, 0}, {1, -1}, {0, -1}, {-1, -1}, {-1, 0}, {-1, 1}, {0, 1}};
                    dx = points[i][0] * 3;
                    dz = points[i][1] * 3;
                }
            }
            strikeLater(delay, x + dx, y, z + dz);
        }
    }

    private int streak, multi;
    private long lastKill;

    // Streak = kills since you last died. Multi kill = kills within 10 seconds of each other.
    private void countKill(Minecraft client) {
        multi = streak > 0 && ticks - lastKill <= 200 ? multi + 1 : 1;
        streak++;
        lastKill = ticks;
        if (!config.streaks) return;
        String name = switch (multi) {
            case 1 -> "Kill";
            case 2 -> "Double Kill!";
            case 3 -> "Triple Kill!";
            case 4 -> "Quadra Kill!";
            default -> "Rampage!";
        };
        client.player.displayClientMessage(Component.literal(name + "  |  Streak: " + streak)
                .withStyle(multi > 1 ? ChatFormatting.GOLD : ChatFormatting.AQUA, ChatFormatting.BOLD), true);
    }

    public static int tintColor() {
        return Config.COLORS[config.color];
    }

    private void remember(Vec3 pos) {
        blasts.add(pos);
        blastTimes.add(ticks);
    }

    private boolean nearMyBlast(Entity victim) {
        for (Vec3 pos : blasts) {
            if (victim.position().distanceTo(pos) <= 10) return true;
        }
        return false;
    }

    @Override
    public void onInitializeClient() {
        config = Config.load();
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof EndCrystal) remember(entity.position());
            return InteractionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide() && level.getBlockState(hit.getBlockPos()).is(Blocks.RESPAWN_ANCHOR)) {
                remember(Vec3.atCenterOf(hit.getBlockPos()));
            }
            return InteractionResult.PASS;
        });
        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.killfx.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) client.setScreen(new ConfigScreen());
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        if (client.level != lastLevel) {
            done.clear();
            blasts.clear();
            blastTimes.clear();
            streak = 0;
            strikes.clear();
            delays.clear();
            lastLevel = client.level;
        }
        if (client.level == null || client.player == null) return;

        ticks++;
        if (client.player.isDeadOrDying()) streak = 0;
        for (int i = strikes.size() - 1; i >= 0; i--) {
            if (delays.get(i) > 0) {
                delays.set(i, delays.get(i) - 1);
                continue;
            }
            Vec3 at = strikes.remove(i);
            delays.remove(i);
            lightning(client.level, at.x, at.y, at.z);
        }
        while (!blastTimes.isEmpty() && ticks - blastTimes.get(0) > 60) {
            blastTimes.remove(0);
            blasts.remove(0);
        }

        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity == client.player || !(entity instanceof Player living)) continue;
            if (!living.isDeadOrDying()) {
                done.remove(living.getId()); // respawned players can reuse an id
                continue;
            }

            DamageSource source = living.getLastDamageSource();
            boolean direct = source != null && source.getEntity() == client.player;
            if (!direct && !nearMyBlast(living)) continue;

            if (done.add(living.getId())) {
                countKill(client);
                if (config.enabled) play(client.level, living.getX(), living.getY(), living.getZ());
            }
        }
    }

    static void preview(Minecraft client) {
        if (client.level == null || client.player == null) return;
        Vec3 look = client.player.getLookAngle();
        play(client.level, client.player.getX() + look.x * 6, client.player.getY(),
                client.player.getZ() + look.z * 6);
    }

    private static void play(ClientLevel level, double x, double y, double z) {
        if (config.type >= Config.FIRST_HYPIXEL) {
            hypixel(level, config.type - Config.FIRST_HYPIXEL, x, y, z);
        } else if (config.type >= Config.FIRST_STRIKE) {
            pattern(config.type - Config.FIRST_STRIKE, x, y, z);
        } else if (config.type == 0) {
            lightning(level, x, y, z);
        } else if (config.type == 1) {
            particle(level, ParticleTypes.EXPLOSION_EMITTER, x, y + 1, z, 0, 0, 0);
        } else {
            int index = config.type - 2;
            shape(level, Config.PARTICLES[index / Config.SHAPES.length], index % Config.SHAPES.length, x, y, z);
        }

        SoundEvent sound = Config.SOUNDS[config.sound];
        if (sound != null) {
            level.playLocalSound(x, y, z, sound, SoundSource.PLAYERS, config.volume / 100f, 1.0f, false);
        }
    }

    private static void hypixel(ClientLevel level, int style, double x, double y, double z) {
        for (int i = 0; i < 100; i++) {
            double rx = Math.random() - 0.5, rz = Math.random() - 0.5;
            switch (style) {
                case 0 -> particle(level, item(Items.ANVIL), x + rx, y + 4 + Math.random(), z + rz, 0, -0.6, 0);
                case 1 -> particle(level, item(Items.GOLD_INGOT), x + rx * 3, y + 3 + Math.random() * 2, z + rz * 3, 0, 0, 0);
                case 2 -> particle(level, item(Items.EGG), x + rx * 3, y + 3 + Math.random() * 2, z + rz * 3, 0, 0, 0);
                case 3 -> particle(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                        x + rx, y + 0.5 + Math.random(), z + rz, rx, Math.random(), rz);
                case 4 -> {
                    double a = i * 0.5, r = 0.3 + i * 0.015;
                    particle(level, ParticleTypes.CLOUD, x + Math.cos(a) * r, y + i * 0.04, z + Math.sin(a) * r,
                            -Math.sin(a) * 0.1, 0.02, Math.cos(a) * 0.1);
                }
                default -> particle(level, ParticleTypes.FIREWORK, x, y + 3, z, rx * 0.5, (Math.random() - 0.5) * 0.5, rz * 0.5);
            }
        }
    }

    private static ItemParticleOption item(Item item) {
        return new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(item));
    }

    private static void lightning(ClientLevel level, double x, double y, double z) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.setPos(x, y, z);
        bolt.setVisualOnly(true);
        if (!config.vanillaBolt) tintUntil = System.currentTimeMillis() + 1500;
        level.addEntity(bolt);
    }

    // The two "true" flags draw particles even when the Particles setting is turned down
    private static void particle(ClientLevel level, ParticleOptions type, double x, double y, double z,
                                 double dx, double dy, double dz) {
        level.addParticle(type, true, true, x, y, z, dx, dy, dz);
    }

    private static void shape(ClientLevel level, ParticleOptions type, int shape, double x, double y, double z) {
        for (int i = 0; i < 80; i++) {
            double a = i * 0.35, turn = i * Math.PI * 2 / 80;
            double rx = Math.random() - 0.5, rz = Math.random() - 0.5;
            switch (shape) {
                case 0 -> particle(level, type, x + Math.cos(a), y + i * 0.04, z + Math.sin(a), 0, 0.02, 0);
                case 1 -> particle(level, type, x, y + 1, z, rx * 0.6, Math.random() * 0.4, rz * 0.6);
                case 2 -> particle(level, type, x, y + i * 0.15, z, 0, 0.01, 0);
                case 3 -> particle(level, type, x + Math.cos(turn) * 1.5, y + 0.2, z + Math.sin(turn) * 1.5, 0, 0.02, 0);
                case 4 -> {
                    double h = 1 - 2 * (i + 0.5) / 80, r = Math.sqrt(1 - h * h), g = i * 2.4;
                    particle(level, type, x + Math.cos(g) * r * 1.5, y + 1 + h * 1.5, z + Math.sin(g) * r * 1.5, 0, 0, 0);
                }
                case 5 -> particle(level, type, x, y + 0.5, z, rx * 0.2, 0.4 + Math.random() * 0.3, rz * 0.2);
                case 6 -> particle(level, type, x + rx * 4, y + 3 + Math.random(), z + rz * 4, 0, -0.1, 0);
                default -> {
                    double side = i % 2 == 0 ? 1 : -1;
                    particle(level, type, x + Math.cos(a) * side, y + i * 0.04, z + Math.sin(a) * side, 0, 0.02, 0);
                }
            }
        }
    }
}
