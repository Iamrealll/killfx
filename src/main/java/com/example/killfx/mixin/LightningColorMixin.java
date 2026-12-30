package com.example.killfx.mixin;

import com.example.killfx.KillFxClient;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.LightningBoltRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightningBoltRenderer.class)
public class LightningColorMixin {
    // require = 0: if this ever fails to match, the bolt stays natural instead of crashing
    @Redirect(method = "quad", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private static VertexConsumer killfx$tint(VertexConsumer consumer, float r, float g, float b, float a) {
        if (System.currentTimeMillis() < KillFxClient.tintUntil) {
            int color = KillFxClient.tintColor();
            r = ((color >> 16) & 255) / 255f * 0.6f;
            g = ((color >> 8) & 255) / 255f * 0.6f;
            b = (color & 255) / 255f * 0.6f;
        }
        return consumer.setColor(r, g, b, a);
    }
}
