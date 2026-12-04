package com.tarkovinventory.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Renders the player model in the gear screen, rotating it towards the mouse.
 * This is the same math vanilla uses for the inventory player preview, but without
 * the scissor call (the screen is rendered inside a scaled pose, where screen-space
 * scissors would clip the model incorrectly).
 */
public final class PlayerPreview {
    private PlayerPreview() {
    }

    public static void render(GuiGraphics graphics, int centerX, int centerY, int scale,
                              float mouseX, float mouseY, LivingEntity entity) {
        float angleX = (float) Math.atan((centerX - mouseX) / 40.0);
        float angleY = (float) Math.atan((centerY - mouseY) / 40.0);

        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(angleY * 20.0F * (float) (Math.PI / 180.0));
        pose.mul(camera);

        float oldBodyRot = entity.yBodyRot;
        float oldYRot = entity.getYRot();
        float oldXRot = entity.getXRot();
        float oldHeadRotO = entity.yHeadRotO;
        float oldHeadRot = entity.yHeadRot;

        entity.yBodyRot = 180.0F + angleX * 20.0F;
        entity.setYRot(180.0F + angleX * 40.0F);
        entity.setXRot(-angleY * 20.0F);
        entity.yHeadRot = entity.getYRot();
        entity.yHeadRotO = entity.getYRot();

        float entityScale = entity.getScale();
        Vector3f offset = new Vector3f(0.0F, entity.getBbHeight() / 2.0F + 0.0625F * entityScale, 0.0F);
        InventoryScreen.renderEntityInInventory(graphics, centerX, centerY, scale / entityScale,
                offset, pose, camera, entity);

        entity.yBodyRot = oldBodyRot;
        entity.setYRot(oldYRot);
        entity.setXRot(oldXRot);
        entity.yHeadRotO = oldHeadRotO;
        entity.yHeadRot = oldHeadRot;
    }

    public static void renderLocalPlayer(GuiGraphics graphics, int centerX, int centerY, int scale,
                                         float mouseX, float mouseY) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            render(graphics, centerX, centerY, scale, mouseX, mouseY, minecraft.player);
        }
    }
}
