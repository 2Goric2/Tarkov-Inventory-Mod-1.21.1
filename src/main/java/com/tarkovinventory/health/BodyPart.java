package com.tarkovinventory.health;

/**
 * The six damage zones of a player. Every zone has its own 100 HP pool.
 *
 * <p>Direct hits are resolved against the six per-part boxes in
 * {@link BodyHitboxes}; melee attacks are ray-traced and projectiles use the
 * exact impact point. Environmental damage without a hit location falls back
 * to {@link HitPartResolver}'s damage-type mapping.</p>
 */
public enum BodyPart {
    HEAD("head", 2.0F, false),
    TORSO("torso", 1.0F, false),
    LEFT_ARM("left_arm", 0.8F, true),
    RIGHT_ARM("right_arm", 0.8F, true),
    LEFT_LEG("left_leg", 0.9F, true),
    RIGHT_LEG("right_leg", 0.9F, true);

    private final String id;
    private final float damageMultiplier;
    private final boolean limb;

    BodyPart(String id, float damageMultiplier, boolean limb) {
        this.id = id;
        this.damageMultiplier = damageMultiplier;
        this.limb = limb;
    }

    public String id() {
        return this.id;
    }

    public float damageMultiplier() {
        return this.damageMultiplier;
    }

    public boolean isLimb() {
        return this.limb;
    }

    public boolean isVital() {
        return this == HEAD || this == TORSO;
    }

    public boolean isArm() {
        return this == LEFT_ARM || this == RIGHT_ARM;
    }

    public boolean isLeg() {
        return this == LEFT_LEG || this == RIGHT_LEG;
    }

    public String translationKey() {
        return "body.tarkovinventory." + this.id;
    }

    public String shortKey() {
        return "body.tarkovinventory.short." + this.id;
    }
}
