package com.tarkovinventory.health;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * Resolves the hit location for a vanilla damage source.
 *
 * <p>Melee attacks are ray-traced from the attacker's eyes against the six
 * {@link BodyHitboxes} part boxes. Projectiles use the exact impact point
 * captured by {@link BodyHealthEvents} before vanilla applies the damage.
 * Environmental damage types without a hit location are mapped to the most
 * plausible body part.</p>
 */
public final class HitPartResolver {
    private static final int PROJECTILE_CACHE_TTL = 200;
    private static final Map<HitKey, CachedHit> PROJECTILE_HITS = new HashMap<>();

    private HitPartResolver() {
    }

    /**
     * Remembers the exact point where a projectile hit a player. The impact
     * event fires before the damage event and knows the real hit location,
     * unlike {@code projectile.position()} which can already be one tick old.
     */
    public static void recordProjectileHit(Projectile projectile, Player target, Vec3 point) {
        long now = projectile.level().getGameTime();
        PROJECTILE_HITS.entrySet().removeIf(entry -> now - entry.getValue().gameTime() > PROJECTILE_CACHE_TTL);
        PROJECTILE_HITS.put(new HitKey(projectile.getId(), target.getUUID()),
                new CachedHit(BodyHitboxes.partAt(target, point), now));
    }

    private static BodyPart takeProjectileHit(Projectile projectile, Player target) {
        HitKey key = new HitKey(projectile.getId(), target.getUUID());
        CachedHit cached = PROJECTILE_HITS.remove(key);
        if (cached == null) {
            return null;
        }
        long age = projectile.level().getGameTime() - cached.gameTime();
        return age >= 0L && age <= 5L ? cached.part() : null;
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
            BodyPart cached = takeProjectileHit(projectile, player);
            if (cached != null) {
                return cached;
            }
            return BodyHitboxes.partAt(player, projectile.position());
        }
        if (direct instanceof LivingEntity attacker) {
            BodyPart hit = BodyHitboxes.raycast(player, attacker.getEyePosition(),
                    attacker.getViewVector(1.0F), 6.0D);
            if (hit != null) {
                return hit;
            }
            return BodyHitboxes.raycastToCenter(player, attacker.getEyePosition());
        }
        if (direct != null) {
            return BodyHitboxes.partAt(player, direct.position());
        }

        Entity attacker = source.getEntity();
        if (attacker != null) {
            return BodyHitboxes.raycastToCenter(player, attacker.getEyePosition());
        }
        return BodyPart.TORSO;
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

    private record HitKey(int projectileId, UUID targetId) {
    }

    private record CachedHit(BodyPart part, long gameTime) {
    }
}
