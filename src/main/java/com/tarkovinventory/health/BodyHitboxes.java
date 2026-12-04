package com.tarkovinventory.health;

import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Six non-overlapping hit zones matching the player model rather than the
 * coarse vanilla collision box. Coordinates are expressed in model metres,
 * rotated into the player's body frame and vertically adjusted for posing.
 */
public final class BodyHitboxes {
    private static final double STANDING_HEIGHT = 1.8D;

    private BodyHitboxes() {
    }

    public static List<PartBox> boxes(Player player) {
        double scale = player.getBbHeight() / STANDING_HEIGHT;
        return List.of(
                box(BodyPart.HEAD, -0.25, 1.45, -0.25, 0.25, 1.85, 0.25, scale),
                box(BodyPart.TORSO, -0.25, 0.70, -0.15, 0.25, 1.45, 0.15, scale),
                box(BodyPart.RIGHT_ARM, 0.25, 0.70, -0.15, 0.50, 1.45, 0.15, scale),
                box(BodyPart.LEFT_ARM, -0.50, 0.70, -0.15, -0.25, 1.45, 0.15, scale),
                box(BodyPart.RIGHT_LEG, 0.0, 0.0, -0.15, 0.25, 0.70, 0.15, scale),
                box(BodyPart.LEFT_LEG, -0.25, 0.0, -0.15, 0.0, 0.70, 0.15, scale)
        );
    }

    private static PartBox box(BodyPart part, double minX, double minY, double minZ,
                               double maxX, double maxY, double maxZ, double scale) {
        return new PartBox(part, new AABB(minX, minY * scale, minZ,
                maxX, Math.min(maxY * scale, STANDING_HEIGHT * scale), maxZ));
    }

    /**
     * Resolves an impact on the outer vanilla AABB to the closest model zone.
     * This also handles projectiles, whose hit point normally lies on the outer
     * collision surface instead of inside an arm or torso box.
     */
    public static BodyPart partAt(Player player, Vec3 point) {
        Vec3 local = toLocal(player, point);
        BodyPart closest = BodyPart.TORSO;
        double closestDistance = Double.POSITIVE_INFINITY;
        for (PartBox part : boxes(player)) {
            double distance = distanceToSqr(part.box(), local);
            if (distance < closestDistance) {
                closestDistance = distance;
                closest = part.part();
            }
        }
        return closest;
    }

    private static double distanceToSqr(AABB box, Vec3 point) {
        double dx = Math.max(Math.max(box.minX - point.x, point.x - box.maxX), 0.0D);
        double dy = Math.max(Math.max(box.minY - point.y, point.y - box.maxY), 0.0D);
        double dz = Math.max(Math.max(box.minZ - point.z, point.z - box.maxZ), 0.0D);
        return dx * dx + dy * dy + dz * dz;
    }

    /** Returns the first model zone crossed by the ray, or null on a miss. */
    public static BodyPart raycast(Player player, Vec3 from, Vec3 direction, double maxDistance) {
        if (maxDistance <= 0.0D) {
            return null;
        }
        Vec3 origin = toLocal(player, from);
        Vec3 localDirection = directionToLocal(player, direction);
        if (localDirection.lengthSqr() < 1.0E-8D) {
            return null;
        }
        Vec3 end = origin.add(localDirection.normalize().scale(maxDistance));

        BodyPart first = null;
        double firstDistance = Double.POSITIVE_INFINITY;
        for (PartBox part : boxes(player)) {
            Optional<Vec3> hit = part.box().clip(origin, end);
            if (hit.isPresent()) {
                double distance = hit.get().distanceToSqr(origin);
                if (distance < firstDistance) {
                    firstDistance = distance;
                    first = part.part();
                }
            }
        }
        return first;
    }

    /**
     * Fallback for a confirmed vanilla melee hit whose eye ray only intersected
     * the broad collision AABB. Classify the nearest surface point instead of
     * blindly damaging the torso.
     */
    public static BodyPart raycastToCenter(Player player, Vec3 from) {
        Vec3 center = player.position().add(0.0D, player.getBbHeight() * 0.55D, 0.0D);
        Vec3 direction = center.subtract(from);
        double distance = direction.length();
        if (distance < 1.0E-6D) {
            return BodyPart.TORSO;
        }
        BodyPart hit = raycast(player, from, direction, distance + 0.5D);
        if (hit != null) {
            return hit;
        }
        AABB bounds = player.getBoundingBox();
        Vec3 surface = new Vec3(
                Math.max(bounds.minX, Math.min(from.x, bounds.maxX)),
                Math.max(bounds.minY, Math.min(from.y, bounds.maxY)),
                Math.max(bounds.minZ, Math.min(from.z, bounds.maxZ)));
        return partAt(player, surface);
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

    public record PartBox(BodyPart part, AABB box) {
    }
}
