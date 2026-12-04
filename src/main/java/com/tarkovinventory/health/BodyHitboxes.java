package com.tarkovinventory.health;

import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Per-part hitboxes for a player.
 *
 * <p>Minecraft gives every entity a single AABB, so a normal hit cannot tell
 * an arm from a leg. This class builds six smaller boxes in the player's local
 * space (forward/right/up), then converts world points and rays into that
 * space. Melee attacks and projectiles can therefore be resolved against the
 * actual body part they hit instead of guessing from the damage type.</p>
 *
 * <p>The boxes are intentionally a little wider than the visible model so a
 * hit on the edge of an arm still registers as an arm hit.</p>
 */
public final class BodyHitboxes {
    // Fractions of the player's current bounding-box height.
    private static final double HEAD_BOTTOM = 0.82D;
    private static final double TORSO_BOTTOM = 0.42D;
    private static final double ARM_TOP = 0.80D;

    // Fractions of half the player's bounding-box width.
    private static final double HEAD_HALF_X = 0.80D;
    private static final double TORSO_HALF_X = 0.70D;
    private static final double ARM_INNER_X = 0.70D;
    private static final double ARM_OUTER_X = 0.98D;
    private static final double LEG_INNER_X = 0.02D;
    private static final double LEG_OUTER_X = 0.50D;

    private static final double HEAD_HALF_Z = 0.80D;
    private static final double TORSO_HALF_Z = 0.45D;
    private static final double ARM_HALF_Z = 0.35D;
    private static final double LEG_HALF_Z = 0.40D;

    private BodyHitboxes() {
    }

    /** Returns all part boxes in the player's local forward/right/up space. */
    public static List<PartBox> boxes(Player player) {
        double height = player.getBbHeight();
        double halfWidth = player.getBbWidth() * 0.5D;

        double headBottom = height * HEAD_BOTTOM;
        double torsoBottom = height * TORSO_BOTTOM;
        double armTop = height * ARM_TOP;

        double headX = halfWidth * HEAD_HALF_X;
        double headZ = halfWidth * HEAD_HALF_Z;
        double torsoX = halfWidth * TORSO_HALF_X;
        double torsoZ = halfWidth * TORSO_HALF_Z;
        double armInner = halfWidth * ARM_INNER_X;
        double armOuter = halfWidth * ARM_OUTER_X;
        double armZ = halfWidth * ARM_HALF_Z;
        double legInner = halfWidth * LEG_INNER_X;
        double legOuter = halfWidth * LEG_OUTER_X;
        double legZ = halfWidth * LEG_HALF_Z;

        return List.of(
                new PartBox(BodyPart.HEAD,
                        new AABB(-headX, headBottom, -headZ, headX, height, headZ)),
                new PartBox(BodyPart.TORSO,
                        new AABB(-torsoX, torsoBottom, -torsoZ, torsoX, headBottom, torsoZ)),
                new PartBox(BodyPart.RIGHT_ARM,
                        new AABB(armInner, torsoBottom, -armZ, armOuter, armTop, armZ)),
                new PartBox(BodyPart.LEFT_ARM,
                        new AABB(-armOuter, torsoBottom, -armZ, -armInner, armTop, armZ)),
                new PartBox(BodyPart.RIGHT_LEG,
                        new AABB(legInner, 0.0D, -legZ, legOuter, torsoBottom, legZ)),
                new PartBox(BodyPart.LEFT_LEG,
                        new AABB(-legOuter, 0.0D, -legZ, -legInner, torsoBottom, legZ))
        );
    }

    /**
     * Classifies a world-space point (usually a projectile impact point on the
     * outside of the player's AABB). Points on the surface of the AABB are not
     * inside the narrow limb boxes, so the part is chosen from the local
     * height/side bands instead of a raw nearest-box distance.
     */
    public static BodyPart partAt(Player player, Vec3 point) {
        Vec3 local = toLocal(player, point);
        double height = player.getBbHeight();
        double halfWidth = player.getBbWidth() * 0.5D;
        double headBottom = height * HEAD_BOTTOM;
        double torsoBottom = height * TORSO_BOTTOM;
        double torsoHalfX = halfWidth * TORSO_HALF_X;

        if (local.y >= headBottom) {
            return BodyPart.HEAD;
        }
        if (local.y < torsoBottom) {
            return local.x >= 0.0D ? BodyPart.RIGHT_LEG : BodyPart.LEFT_LEG;
        }
        if (Math.abs(local.x) >= torsoHalfX) {
            return local.x >= 0.0D ? BodyPart.RIGHT_ARM : BodyPart.LEFT_ARM;
        }
        return BodyPart.TORSO;
    }

    /**
     * Ray-traces a world-space ray against all part boxes and returns the first
     * part hit, or {@code null} when the ray misses the player.
     */
    public static BodyPart raycast(Player player, Vec3 from, Vec3 direction, double maxDistance) {
        Vec3 origin = toLocal(player, from);
        Vec3 localDirection = directionToLocal(player, direction);
        if (localDirection.lengthSqr() < 1.0E-6D) {
            return null;
        }
        Vec3 end = origin.add(localDirection.normalize().scale(maxDistance));

        BodyPart first = null;
        double firstDistance = maxDistance * maxDistance;

        for (PartBox part : boxes(player)) {
            Optional<Vec3> hit = part.box().clip(origin, end);
            if (hit.isPresent()) {
                double distance = hit.get().distanceToSqr(origin);
                if (distance <= firstDistance) {
                    firstDistance = distance;
                    first = part.part();
                }
            }
        }
        return first;
    }

    /** Ray-traces from a point towards the middle of the player's torso. */
    public static BodyPart raycastToCenter(Player player, Vec3 from) {
        Vec3 center = player.position().add(0.0D, player.getBbHeight() * 0.55D, 0.0D);
        Vec3 direction = center.subtract(from);
        double distance = direction.length();
        if (distance < 1.0E-6D) {
            return BodyPart.TORSO;
        }
        BodyPart hit = raycast(player, from, direction.scale(1.0D / distance), distance + 1.0D);
        return hit == null ? BodyPart.TORSO : hit;
    }

    private static Vec3 toLocal(Player player, Vec3 world) {
        Vec3 delta = world.subtract(player.position());
        Vec3 forward = forward(player);
        Vec3 right = right(forward);
        return new Vec3(delta.dot(right), delta.y, delta.dot(forward));
    }

    private static Vec3 directionToLocal(Player player, Vec3 direction) {
        Vec3 forward = forward(player);
        Vec3 right = right(forward);
        return new Vec3(direction.dot(right), direction.y, direction.dot(forward));
    }

    private static Vec3 forward(Player player) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, player.yBodyRot);
        return forward.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : forward.normalize();
    }

    private static Vec3 right(Vec3 forward) {
        return new Vec3(-forward.z, 0.0D, forward.x);
    }

    /** A body part and its axis-aligned box in the player's local space. */
    public record PartBox(BodyPart part, AABB box) {
    }
}
