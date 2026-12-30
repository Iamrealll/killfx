package com.example.killfx;

import java.util.HashSet;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.particles.DustParticleOptions;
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

    @Override
    public void onInitializeClient() {
        config = Config.load();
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
            lastLevel = client.level;
        }
        if (client.level == null || client.player == null) return;

        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity == client.player || !(entity instanceof Player living)) continue;
            if (!living.isDeadOrDying()) {
                done.remove(living.getId()); // respawned players can reuse an id
                continue;
            }

            DamageSource source = living.getLastDamageSource();
            if (source == null || source.getEntity() != client.player) continue;

            if (done.add(living.getId()) && config.enabled) play(client.level, living.getX(), living.getY(), living.getZ());
        }
    }

    static void preview(Minecraft client) {
        if (client.level == null || client.player == null) return;
        Vec3 look = client.player.getLookAngle();
        play(client.level, client.player.getX() + look.x * 6, client.player.getY(),
                client.player.getZ() + look.z * 6);
    }

    private static void play(ClientLevel level, double x, double y, double z) {
        if (config.vanillaBolt) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
            if (bolt != null) {
                bolt.setPos(x, y, z);
                bolt.setVisualOnly(true);
                level.addEntity(bolt);
            }
        } else {
            drawBolt(level, x, y, z);
        }

        SoundEvent sound = Config.SOUNDS[config.sound];
        if (sound != null) {
            level.playLocalSound(x, y, z, sound, SoundSource.PLAYERS, config.volume / 100f, 1.0f, false);
        }
    }

    // A jagged line of colored dust from the sky down to the target
    private static void drawBolt(ClientLevel level, double x, double y, double z) {
        DustParticleOptions dust = new DustParticleOptions(Config.COLORS[config.color], 2.0f);
        double px = x, py = y, pz = z;
        for (int segment = 1; segment <= 8; segment++) {
            double nx = x + (Math.random() - 0.5) * 2;
            double ny = y + segment * 2;
            double nz = z + (Math.random() - 0.5) * 2;
            for (int i = 0; i < 12; i++) {
                double t = i / 12.0;
                level.addParticle(dust, true, true,
                        px + (nx - px) * t, py + (ny - py) * t, pz + (nz - pz) * t, 0, 0, 0);
            }
            px = nx;
            py = ny;
            pz = nz;
        }
    }
}
