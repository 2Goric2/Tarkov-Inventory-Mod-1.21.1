package com.tarkovinventory.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.health.BodyHitboxes;
import com.tarkovinventory.health.BodyPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Draws the six per-part hitboxes when vanilla entity hitbox rendering is
 * enabled (F3 + B). This is purely a debug view; damage resolution uses the
 * same {@link BodyHitboxes} data on the server.
 */
@EventBusSubscriber(modid = TarkovInventoryMod.MODID, value = Dist.CLIENT)
public final class BodyHitboxRenderer {
    private BodyHitboxRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.getEntityRenderDispatcher().shouldRenderHitBoxes()) {
            return;
        }

        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();

        for (Player player : minecraft.level.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            pose.pushPose();
            pose.translate(player.getX() - camera.x, player.getY() - camera.y, player.getZ() - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(-player.yBodyRot));
            // BodyHitboxes uses local +X = player's right; mirror the rotated
            // pose so the debug boxes line up with the model.
            pose.scale(-1.0F, 1.0F, 1.0F);
            for (BodyHitboxes.PartBox part : BodyHitboxes.boxes(player)) {
                float[] color = color(part.part());
                LevelRenderer.renderLineBox(pose, lines, part.box(), color[0], color[1], color[2], 1.0F);
            }
            pose.popPose();
        }

        buffers.endBatch(RenderType.lines());
    }

    private static float[] color(BodyPart part) {
        return switch (part) {
            case HEAD -> new float[]{1.00F, 0.25F, 0.25F};
            case TORSO -> new float[]{1.00F, 0.80F, 0.20F};
            case LEFT_ARM -> new float[]{0.25F, 1.00F, 0.35F};
            case RIGHT_ARM -> new float[]{0.20F, 0.75F, 1.00F};
            case LEFT_LEG -> new float[]{0.75F, 0.45F, 1.00F};
            case RIGHT_LEG -> new float[]{1.00F, 0.45F, 0.75F};
        };
    }
}
