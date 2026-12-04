package com.tarkovinventory.health;

import java.util.Optional;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Reconstructs the hit location for a vanilla damage source.
 *
 * <p>Projectiles use their position, melee attacks are ray-traced from the
 * attacker's eyes, and environmental damage types are mapped to the most
 * plausible body part.</p>
 */
public final class HitPartResolver {
    private HitPartResolver() {
    }

    public static BodyPart resolve(Player player, DamageSource source) {
        if (source.is(DamageTypeTags.IS_DROWNING)) {
            return BodyPart.HEAD;
        }
        if (source.is(DamageTypeTags.IS_FALL)) {
            return randomLeg(player);
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return player.getRandom().nextBoolean() ? BodyPart.LEFT_LEG : BodyPart.RIGHT_LEG;
        }
        if (source.is(DamageTypeTags.IS_FREEZING)) {
            return randomLeg(player);
        }
        if (source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH)
                || source.is(DamageTypes.STING)) {
            return randomLimb(player);
        }
        if (source.is(DamageTypes.STARVE) || source.is(DamageTypes.WITHER)) {
            return BodyPart.TORSO;
        }
        if (source.is(DamageTypes.LIGHTNING_BOLT)) {
            return BodyPart.TORSO;
        }
        if (source.is(DamageTypes.FALLING_BLOCK) || source.is(DamageTypes.FALLING_ANVIL)
                || source.is(DamageTypes.FALLING_STALACTITE)) {
            return player.getRandom().nextBoolean() ? BodyPart.HEAD : BodyPart.TORSO;
        }
        if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)
                || source.is(DamageTypes.DRAGON_BREATH)) {
            return player.getRandom().nextFloat() < 0.25F ? BodyPart.HEAD : BodyPart.TORSO;
        }

        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile projectile) {
            return fromWorldPoint(player, projectile.position());
        }
        if (direct instanceof LivingEntity attacker) {
            return fromWorldPoint(player, raycast(attacker, player));
        }
        if (direct != null) {
            return fromWorldPoint(player, direct.position());
        }

        Entity attacker = source.getEntity();
        if (attacker != null) {
            return fromWorldPoint(player, attacker.getEyePosition());
        }
        return BodyPart.TORSO;
    }

    private static Vec3 raycast(LivingEntity attacker, Player target) {
        Vec3 eye = attacker.getEyePosition();
        Vec3 look = attacker.getViewVector(1.0F);
        AABB box = target.getBoundingBox().inflate(0.1D);
        Optional<Vec3> hit = box.clip(eye, eye.add(look.scale(4.0D)));
        return hit.orElse(eye.add(look.scale(1.0D)));
    }

    private static BodyPart fromWorldPoint(Player player, Vec3 point) {
        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z);
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        forward = forward.normalize();
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);

        Vec3 delta = point.subtract(player.position());
        double side = delta.dot(right);
        double localY = point.y - player.getY();
        double halfWidth = player.getBbWidth() * 0.5D;

        if (localY >= 1.45D) {
            return BodyPart.HEAD;
        }
        if (localY >= 0.90D) {
            if (Math.abs(side) > halfWidth * 0.55D) {
                return side > 0.0D ? BodyPart.RIGHT_ARM : BodyPart.LEFT_ARM;
            }
            return BodyPart.TORSO;
        }
        if (Math.abs(side) > halfWidth * 0.30D) {
            return side > 0.0D ? BodyPart.RIGHT_LEG : BodyPart.LEFT_LEG;
        }
        return player.getRandom().nextBoolean() ? BodyPart.LEFT_LEG : BodyPart.RIGHT_LEG;
    }

    private static BodyPart randomLeg(Player player) {
        return player.getRandom().nextBoolean() ? BodyPart.LEFT_LEG : BodyPart.RIGHT_LEG;
    }

    private static BodyPart randomLimb(Player player) {
        return switch (player.getRandom().nextInt(4)) {
            case 0 -> BodyPart.LEFT_ARM;
            case 1 -> BodyPart.RIGHT_ARM;
            case 2 -> BodyPart.LEFT_LEG;
            default -> BodyPart.RIGHT_LEG;
        };
    }
}
