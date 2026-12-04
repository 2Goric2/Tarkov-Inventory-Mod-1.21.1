package com.tarkovinventory.health;

import com.tarkovinventory.ModNetwork;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;

/**
 * Per-player body health. The player is split into six 100 HP zones; damage
 * is applied to a specific zone instead of only to the vanilla health bar.
 *
 * <p>The vanilla health bar is kept as a secondary "vitality" value: incoming
 * damage is scaled down before it reaches vanilla health, while the body zones
 * receive the full (armor-adjusted) damage. Head or torso reaching zero is
 * lethal. Blacked limbs do not kill directly, but bleed and poison the torso.</p>
 */
public class BodyHealth implements INBTSerializable<CompoundTag> {
    /** Largest zone pool, kept for compatibility with existing HUD code. */
    public static final float MAX_PART_HP = 80.0F;
    public static final int PART_COUNT = BodyPart.values().length;

    /** One vanilla damage point becomes three body-health points. */
    public static final float BODY_DAMAGE_SCALE = 3.0F;

    /** Only a token amount reaches vanilla health to retain hurt feedback. */
    public static final float VANILLA_DAMAGE_SCALE = 0.05F;

    private static final int SYNC_INTERVAL = 5;
    private static final int REGEN_INTERVAL = 100;
    private static final int BLEED_INTERVAL = 20;
    private static final int LIMB_DAMAGE_INTERVAL = 100;

    private final float[] hp = new float[PART_COUNT];
    private final int[] bleedTicks = new int[PART_COUNT];
    private final byte[] bleedLevel = new byte[PART_COUNT];
    private final int[] fractureTicks = new int[PART_COUNT];

    private int blindnessTicks;
    private int tremorTicks;
    private int tunnelTicks;
    private int painTicks;
    private byte painLevel;
    private int painkillerTicks;
    private int poisonTicks;
    private byte poisonLevel;

    private int regenCooldown;
    private int syncCooldown;
    private boolean dirty;

    public BodyHealth() {
        reset();
    }

    private BodyHealth(RegistryFriendlyByteBuf buf) {
        this();
        read(buf);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, BodyHealth> STREAM_CODEC =
            StreamCodec.of((buf, body) -> body.write(buf), BodyHealth::new);

    // ==========================================================================
    // Queries
    // ==========================================================================

    public float hp(BodyPart part) {
        return this.hp[part.ordinal()];
    }

    public int hpInt(BodyPart part) {
        return Math.round(this.hp[part.ordinal()]);
    }

    public float maxHp(BodyPart part) {
        return part.maxHp();
    }

    public float ratio(BodyPart part) {
        return this.hp[part.ordinal()] / part.maxHp();
    }

    public float totalHp() {
        float total = 0.0F;
        for (float value : this.hp) {
            total += value;
        }
        return total;
    }

    public float maxTotalHp() {
        float total = 0.0F;
        for (BodyPart part : BodyPart.values()) {
            total += part.maxHp();
        }
        return total;
    }

    public boolean needsHealing() {
        for (BodyPart part : BodyPart.values()) {
            if (this.hp[part.ordinal()] < part.maxHp() && !(part.isVital() && isBlacked(part))) {
                return true;
            }
        }
        return false;
    }

    public boolean isBlacked(BodyPart part) {
        return this.hp[part.ordinal()] <= 0.0F;
    }

    public boolean isVitalDestroyed() {
        return this.hp[BodyPart.HEAD.ordinal()] <= 0.0F
                || this.hp[BodyPart.TORSO.ordinal()] <= 0.0F;
    }

    public int bleedLevel(BodyPart part) {
        return this.bleedLevel[part.ordinal()];
    }

    public int bleedTicks(BodyPart part) {
        return this.bleedTicks[part.ordinal()];
    }

    public boolean isFractured(BodyPart part) {
        return this.fractureTicks[part.ordinal()] > 0;
    }

    public int fractureTicks(BodyPart part) {
        return this.fractureTicks[part.ordinal()];
    }

    public int blindnessTicks() {
        return this.blindnessTicks;
    }

    public int tremorTicks() {
        return this.tremorTicks;
    }

    public int tunnelTicks() {
        return this.tunnelTicks;
    }

    public int painLevel() {
        return this.painLevel;
    }

    public int painTicks() {
        return this.painTicks;
    }

    public int painkillerTicks() {
        return this.painkillerTicks;
    }

    public int poisonLevel() {
        return this.poisonLevel;
    }

    public int poisonTicks() {
        return this.poisonTicks;
    }

    public boolean hasBleeding() {
        for (byte level : this.bleedLevel) {
            if (level > 0) {
                return true;
            }
        }
        return false;
    }

    public boolean isPristine() {
        if (this.blindnessTicks > 0 || this.tremorTicks > 0 || this.tunnelTicks > 0
                || this.painTicks > 0 || this.painLevel > 0 || this.painkillerTicks > 0
                || this.poisonTicks > 0 || this.poisonLevel > 0) {
            return false;
        }
        for (int i = 0; i < PART_COUNT; i++) {
            if (this.hp[i] < BodyPart.values()[i].maxHp() || this.bleedLevel[i] > 0 || this.fractureTicks[i] > 0) {
                return false;
            }
        }
        return true;
    }

    // ==========================================================================
    // Mutation
    // ==========================================================================

    public void reset() {
        for (int i = 0; i < PART_COUNT; i++) {
            this.hp[i] = BodyPart.values()[i].maxHp();
            this.bleedTicks[i] = 0;
            this.bleedLevel[i] = 0;
            this.fractureTicks[i] = 0;
        }
        this.blindnessTicks = 0;
        this.tremorTicks = 0;
        this.tunnelTicks = 0;
        this.painTicks = 0;
        this.painLevel = 0;
        this.painkillerTicks = 0;
        this.poisonTicks = 0;
        this.poisonLevel = 0;
        this.regenCooldown = 0;
        this.syncCooldown = 0;
        this.dirty = true;
    }

    public void markDirty() {
        this.dirty = true;
    }

    /** Copies another state into this one. Used when returning from the End. */
    public void copyFrom(BodyHealth other) {
        System.arraycopy(other.hp, 0, this.hp, 0, PART_COUNT);
        System.arraycopy(other.bleedTicks, 0, this.bleedTicks, 0, PART_COUNT);
        System.arraycopy(other.bleedLevel, 0, this.bleedLevel, 0, PART_COUNT);
        System.arraycopy(other.fractureTicks, 0, this.fractureTicks, 0, PART_COUNT);
        this.blindnessTicks = other.blindnessTicks;
        this.tremorTicks = other.tremorTicks;
        this.tunnelTicks = other.tunnelTicks;
        this.painTicks = other.painTicks;
        this.painLevel = other.painLevel;
        this.painkillerTicks = other.painkillerTicks;
        this.poisonTicks = other.poisonTicks;
        this.poisonLevel = other.poisonLevel;
        this.regenCooldown = other.regenCooldown;
        this.syncCooldown = 0;
        this.dirty = true;
    }

    /**
     * Applies a normal hit to one zone. Armor covering that zone reduces the
     * damage. Returns true when a vital zone (head/torso) was destroyed.
     */
    public boolean applyIncomingDamage(ServerPlayer player, BodyPart part, float rawAmount, DamageSource source) {
        if (rawAmount <= 0.0F) {
            return isVitalDestroyed();
        }
        float reduction = armorReduction(player, part);
        float amount = rawAmount * BODY_DAMAGE_SCALE * part.damageMultiplier() * (1.0F - reduction);
        damagePart(player, part, amount, true);

        if (source.is(DamageTypeTags.IS_FALL) && part.isLeg() && rawAmount > 6.0F
                && player.getRandom().nextFloat() < 0.35F) {
            fracture(part, 2400);
        }
        return isVitalDestroyed();
    }

    /** Explosions splash over several zones instead of hitting only one. */
    public void applyExplosion(ServerPlayer player, float rawAmount, DamageSource source) {
        applyIncomingDamage(player, BodyPart.TORSO, rawAmount * 0.60F, source);
        applyIncomingDamage(player, BodyPart.LEFT_LEG, rawAmount * 0.15F, source);
        applyIncomingDamage(player, BodyPart.RIGHT_LEG, rawAmount * 0.15F, source);
        applyIncomingDamage(player, BodyPart.LEFT_ARM, rawAmount * 0.10F, source);
        applyIncomingDamage(player, BodyPart.RIGHT_ARM, rawAmount * 0.10F, source);
        applyIncomingDamage(player, BodyPart.HEAD, rawAmount * 0.10F, source);

        for (BodyPart part : BodyPart.values()) {
            if (part.isLimb() && player.getRandom().nextFloat() < 0.20F) {
                fracture(part, 2400);
            }
        }
    }

    /** Fall damage hits both legs and a part of the torso. */
    public void applyFall(ServerPlayer player, float rawAmount, DamageSource source) {
        float legDamage = rawAmount * 0.50F;
        applyIncomingDamage(player, BodyPart.LEFT_LEG, legDamage, source);
        applyIncomingDamage(player, BodyPart.RIGHT_LEG, legDamage, source);
        applyIncomingDamage(player, BodyPart.TORSO, rawAmount * 0.20F, source);
    }

    /** Direct damage used by bleeding, poison and blacked limbs. */
    public void damagePart(ServerPlayer player, BodyPart part, float amount, boolean triggerDebuffs) {
        if (amount <= 0.0F) {
            return;
        }
        int index = part.ordinal();

        if (this.hp[index] <= 0.0F && part.isLimb()) {
            // A blacked limb redirects half of the incoming damage to the torso.
            damagePart(player, BodyPart.TORSO, amount * 0.5F, false);
            return;
        }

        this.hp[index] = Math.max(0.0F, this.hp[index] - amount);
        this.regenCooldown = 100;
        this.dirty = true;

        if (triggerDebuffs) {
            triggerDebuffs(player, part, amount);
        }

        if (this.hp[index] <= 0.0F && part.isLimb()) {
            this.bleedLevel[index] = 2;
            this.bleedTicks[index] = Math.max(this.bleedTicks[index], 600);
            this.fractureTicks[index] = Math.max(this.fractureTicks[index], 1200);
            this.painLevel = 3;
            this.painTicks = 200;
        }
    }

    private void triggerDebuffs(ServerPlayer player, BodyPart part, float damage) {
        int index = part.ordinal();

        if (damage >= 4.0F && player.getRandom().nextFloat() < 0.20F) {
            if (this.bleedLevel[index] < 1) {
                this.bleedLevel[index] = 1;
            }
            this.bleedTicks[index] = Math.max(this.bleedTicks[index], 600);
        }
        if (damage >= 12.0F && player.getRandom().nextFloat() < 0.15F) {
            this.bleedLevel[index] = 2;
            this.bleedTicks[index] = Math.max(this.bleedTicks[index], 400);
        }
        if (part.isLimb() && damage >= 12.0F && player.getRandom().nextFloat() < 0.25F) {
            fracture(part, 2400);
        }
        if (part == BodyPart.HEAD && damage >= 8.0F) {
            this.blindnessTicks = Math.max(this.blindnessTicks, 120);
        }
        if (part.isArm() && damage >= 10.0F) {
            this.tremorTicks = Math.max(this.tremorTicks, 400);
        }
        if (part.isArm() && damage >= 15.0F) {
            this.tunnelTicks = Math.max(this.tunnelTicks, 800);
        }
    }

    private void fracture(BodyPart part, int ticks) {
        if (part.isLimb()) {
            this.fractureTicks[part.ordinal()] = Math.max(this.fractureTicks[part.ordinal()], ticks);
            this.painLevel = 3;
            this.painTicks = 200;
            this.dirty = true;
        }
    }

    public void heal(BodyPart part, float amount) {
        if (amount <= 0.0F) {
            return;
        }
        int index = part.ordinal();
        if (part.isVital() && this.hp[index] <= 0.0F) {
            // A destroyed head/torso is lethal; healing cannot revive it.
            return;
        }
        this.hp[index] = Math.min(part.maxHp(), this.hp[index] + amount);
        if (this.hp[index] > 0.0F && this.bleedLevel[index] == 2) {
            this.bleedLevel[index] = 1;
            this.bleedTicks[index] = Math.min(this.bleedTicks[index], 200);
        }
        this.dirty = true;
    }

    public void healDistributed(float amount) {
        float remaining = amount;
        while (remaining > 0.0F) {
            BodyPart worst = null;
            float lowestRatio = 1.0F;
            for (BodyPart part : BodyPart.values()) {
                float value = this.hp[part.ordinal()];
                if (part.isVital() && value <= 0.0F) {
                    continue;
                }
                float ratio = value / part.maxHp();
                if (ratio < lowestRatio) {
                    lowestRatio = ratio;
                    worst = part;
                }
            }
            if (worst == null) {
                break;
            }
            float heal = Math.min(remaining, worst.maxHp() - this.hp[worst.ordinal()]);
            heal(worst, heal);
            remaining -= heal;
        }
        this.dirty = true;
    }

    /** Stops the strongest active bleeding. Returns true when something was treated. */
    public boolean stopBleeding() {
        int best = -1;
        int bestLevel = 0;
        for (int i = 0; i < PART_COUNT; i++) {
            if (this.bleedLevel[i] > bestLevel) {
                bestLevel = this.bleedLevel[i];
                best = i;
            }
        }
        if (best < 0) {
            return false;
        }
        this.bleedLevel[best] = 0;
        this.bleedTicks[best] = 0;
        this.dirty = true;
        return true;
    }

    /** Applies a painkiller: pain is suppressed while the timer runs. */
    public void relievePain(int ticks) {
        if (ticks > 0) {
            this.painkillerTicks = Math.max(this.painkillerTicks, ticks);
            this.painLevel = 0;
            this.dirty = true;
        }
    }

    /** Clears the strongest fracture. Returns true when a fracture was treated. */
    public boolean cureFracture() {
        for (BodyPart part : BodyPart.values()) {
            if (part.isLimb() && this.fractureTicks[part.ordinal()] > 0) {
                this.fractureTicks[part.ordinal()] = 0;
                this.dirty = true;
                return true;
            }
        }
        return false;
    }

    /** Clears poisoning. */
    public void curePoison() {
        this.poisonTicks = 0;
        this.poisonLevel = 0;
        this.dirty = true;
    }

    /**
     * Repairs one destroyed limb to a random condition between the two ratios.
     * Returns true when a destroyed limb was found.
     */
    public boolean surgeryRestore(ServerPlayer player, float minRatio, float maxRatio) {
        for (BodyPart part : BodyPart.values()) {
            if (part.isLimb() && this.hp[part.ordinal()] <= 0.0F) {
                float ratio = minRatio + player.getRandom().nextFloat() * (maxRatio - minRatio);
                this.hp[part.ordinal()] = Mth.clamp(part.maxHp() * ratio, 1.0F, part.maxHp());
                this.bleedLevel[part.ordinal()] = 0;
                this.bleedTicks[part.ordinal()] = 0;
                this.fractureTicks[part.ordinal()] = 0;
                this.dirty = true;
                return true;
            }
        }
        return false;
    }

    // ==========================================================================
    // Server tick
    // ==========================================================================

    public void tick(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) {
            if (!isPristine()) {
                reset();
                ModNetwork.syncBodyHealth(player);
            }
            return;
        }

        // Keep the client HUD in sync while anything is missing or active,
        // including the tick when the last debuff expires.
        if (!isPristine()) {
            this.dirty = true;
        }

        if (this.regenCooldown > 0) {
            this.regenCooldown--;
        }
        for (int i = 0; i < PART_COUNT; i++) {
            if (this.bleedTicks[i] > 0) {
                this.bleedTicks[i]--;
            }
            if (this.bleedTicks[i] <= 0) {
                this.bleedLevel[i] = 0;
            }
            if (this.fractureTicks[i] > 0) {
                this.fractureTicks[i]--;
            }
        }
        if (this.blindnessTicks > 0) {
            this.blindnessTicks--;
        }
        if (this.tremorTicks > 0) {
            this.tremorTicks--;
        }
        if (this.tunnelTicks > 0) {
            this.tunnelTicks--;
        }
        if (this.painTicks > 0) {
            this.painTicks--;
        }
        if (this.painkillerTicks > 0) {
            this.painkillerTicks--;
        }
        if (this.poisonTicks > 0) {
            this.poisonTicks--;
        } else {
            this.poisonLevel = 0;
        }

        if (player.hasEffect(MobEffects.POISON)) {
            MobEffectInstance poison = player.getEffect(MobEffects.POISON);
            this.poisonLevel = (byte) (poison != null && poison.getAmplifier() > 0 ? 2 : 1);
            this.poisonTicks = Math.max(this.poisonTicks, 100);
        }

        if (player.tickCount % BLEED_INTERVAL == 0) {
            for (BodyPart part : BodyPart.values()) {
                int index = part.ordinal();
                if (this.bleedLevel[index] > 0) {
                    float damage = this.bleedLevel[index] == 2 ? 2.0F : 0.5F;
                    damagePart(player, part, damage, false);
                    if (this.bleedLevel[index] == 2) {
                        damagePart(player, BodyPart.TORSO, 0.5F, false);
                    }
                    spawnBleedParticles(player, part);
                }
            }
        }

        if (this.poisonLevel > 0 && player.tickCount % BLEED_INTERVAL == 0) {
            damagePart(player, BodyPart.TORSO, this.poisonLevel >= 2 ? 1.0F : 0.5F, false);
        }

        if (player.tickCount % LIMB_DAMAGE_INTERVAL == 0) {
            int blackedLimbs = 0;
            for (BodyPart part : BodyPart.values()) {
                if (part.isLimb() && isBlacked(part)) {
                    blackedLimbs++;
                }
            }
            if (blackedLimbs > 0) {
                damagePart(player, BodyPart.TORSO, blackedLimbs * 2.0F, false);
                this.painLevel = 3;
                this.painTicks = 200;
            }
        }

        // Death must happen before any regeneration in the same tick can heal
        // a destroyed head/torso.
        if (isVitalDestroyed()) {
            killFromBody(player);
            return;
        }

        if (player.hasEffect(MobEffects.REGENERATION) && player.tickCount % 50 == 0) {
            MobEffectInstance regeneration = player.getEffect(MobEffects.REGENERATION);
            int amplifier = regeneration == null ? 0 : regeneration.getAmplifier();
            healDistributed(2.0F * (amplifier + 1));
        }

        if (this.regenCooldown <= 0 && !hasBleeding()
                && player.getFoodData().getFoodLevel() >= 18
                && player.tickCount % REGEN_INTERVAL == 0) {
            healDistributed(1.0F);
        }

        updatePain();
        applyEffects(player);

        if (isVitalDestroyed()) {
            killFromBody(player);
            return;
        }

        if (this.syncCooldown > 0) {
            this.syncCooldown--;
        }
        if (this.dirty && this.syncCooldown <= 0) {
            ModNetwork.syncBodyHealth(player);
            this.syncCooldown = SYNC_INTERVAL;
            this.dirty = false;
        }
    }

    private static void killFromBody(ServerPlayer player) {
        if (!player.isDeadOrDying()) {
            player.hurt(player.damageSources().genericKill(), 1000.0F);
        }
    }

    private void updatePain() {
        if (this.painkillerTicks > 0) {
            this.painLevel = 0;
            return;
        }

        float lowest = 1.0F;
        for (BodyPart part : BodyPart.values()) {
            lowest = Math.min(lowest, ratio(part));
        }

        int level = 0;
        if (lowest < 0.15F) {
            level = 3;
        } else if (lowest < 0.35F) {
            level = 2;
        } else if (lowest < 0.60F) {
            level = 1;
        }

        if (level > 0) {
            this.painLevel = (byte) level;
            this.painTicks = 200;
        } else if (this.painTicks <= 0) {
            this.painLevel = 0;
        }
    }

    private void applyEffects(ServerPlayer player) {
        if (this.blindnessTicks > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, false));
            if (this.hp[BodyPart.HEAD.ordinal()] < 10.0F) {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false));
            }
        }
        if (this.tremorTicks > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 0, false, false));
        }
        if (this.tunnelTicks > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 1, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false));
        }
        if (this.painLevel > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, this.painLevel - 1, false, false));
            if (this.painLevel >= 2) {
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false));
            }
            if (this.painLevel >= 3) {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40, 0, false, false));
            }
        }
        if (this.poisonLevel >= 2) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40, 0, false, false));
        }
        if (isFractured(BodyPart.LEFT_LEG) || isFractured(BodyPart.RIGHT_LEG)) {
            player.setSprinting(false);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false));
        }
        if (isFractured(BodyPart.LEFT_ARM) || isFractured(BodyPart.RIGHT_ARM)) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false));
        }
    }

    private void spawnBleedParticles(ServerPlayer player, BodyPart part) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        double y = player.getY() + switch (part) {
            case HEAD -> 1.55D;
            case TORSO -> 1.10D;
            case LEFT_ARM, RIGHT_ARM -> 1.20D;
            case LEFT_LEG, RIGHT_LEG -> 0.50D;
        };
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                player.getX(), y, player.getZ(), 2, 0.15D, 0.15D, 0.15D, 0.0D);
    }

    private static float armorReduction(Player player, BodyPart part) {
        float helmet = armorPoints(player.getItemBySlot(EquipmentSlot.HEAD));
        float chest = armorPoints(player.getItemBySlot(EquipmentSlot.CHEST));
        float legs = armorPoints(player.getItemBySlot(EquipmentSlot.LEGS));
        float feet = armorPoints(player.getItemBySlot(EquipmentSlot.FEET));

        float reduction = switch (part) {
            case HEAD -> helmet * 0.045F;
            case TORSO -> chest * 0.040F;
            case LEFT_ARM, RIGHT_ARM -> chest * 0.018F;
            case LEFT_LEG, RIGHT_LEG -> legs * 0.032F + feet * 0.015F;
        };
        return Mth.clamp(reduction, 0.0F, 0.60F);
    }

    private static float armorPoints(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ArmorItem armor ? armor.getDefense() : 0.0F;
    }

    // ==========================================================================
    // Debuff list for the HUD / inventory screen
    // ==========================================================================

    /**
     * Returns all active debuffs sorted by severity. {@link DebuffView#part()}
     * may be null for global debuffs.
     */
    public List<DebuffView> activeDebuffs() {
        List<DebuffView> list = new ArrayList<>();
        for (BodyPart part : BodyPart.values()) {
            int index = part.ordinal();
            if (this.bleedLevel[index] > 0) {
                list.add(new DebuffView(
                        this.bleedLevel[index] >= 2
                                ? "debuff.tarkovinventory.bleeding_strong"
                                : "debuff.tarkovinventory.bleeding_weak",
                        part, this.bleedTicks[index], this.bleedLevel[index]));
            }
            if (this.fractureTicks[index] > 0) {
                list.add(new DebuffView("debuff.tarkovinventory.fracture", part,
                        this.fractureTicks[index], 2));
            }
        }
        if (this.blindnessTicks > 0) {
            list.add(new DebuffView("debuff.tarkovinventory.blindness", null, this.blindnessTicks, 3));
        }
        if (this.tremorTicks > 0) {
            list.add(new DebuffView("debuff.tarkovinventory.tremor", null, this.tremorTicks, 1));
        }
        if (this.tunnelTicks > 0) {
            list.add(new DebuffView("debuff.tarkovinventory.tunnel_syndrome", null, this.tunnelTicks, 2));
        }
        if (this.painLevel > 0) {
            String key = switch (this.painLevel) {
                case 3 -> "debuff.tarkovinventory.pain_strong";
                case 2 -> "debuff.tarkovinventory.pain_medium";
                default -> "debuff.tarkovinventory.pain_weak";
            };
            list.add(new DebuffView(key, null, this.painTicks, this.painLevel));
        }
        if (this.poisonLevel > 0) {
            list.add(new DebuffView("debuff.tarkovinventory.poisoning", null, this.poisonTicks, this.poisonLevel));
        }
        list.sort((a, b) -> Integer.compare(b.severity(), a.severity()));
        return list;
    }

    public record DebuffView(String translationKey, @Nullable BodyPart part, int ticks, int severity) {
    }

    // ==========================================================================
    // Persistence
    // ==========================================================================

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        CompoundTag parts = new CompoundTag();
        for (BodyPart part : BodyPart.values()) {
            int index = part.ordinal();
            CompoundTag partTag = new CompoundTag();
            partTag.putFloat("hp", this.hp[index]);
            partTag.putInt("bleedTicks", this.bleedTicks[index]);
            partTag.putByte("bleedLevel", this.bleedLevel[index]);
            partTag.putInt("fractureTicks", this.fractureTicks[index]);
            parts.put(part.id(), partTag);
        }
        tag.put("parts", parts);
        tag.putInt("blindness", this.blindnessTicks);
        tag.putInt("tremor", this.tremorTicks);
        tag.putInt("tunnel", this.tunnelTicks);
        tag.putInt("painTicks", this.painTicks);
        tag.putByte("painLevel", this.painLevel);
        tag.putInt("painkiller", this.painkillerTicks);
        tag.putInt("poisonTicks", this.poisonTicks);
        tag.putByte("poisonLevel", this.poisonLevel);
        tag.putInt("regenCooldown", this.regenCooldown);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        reset();
        CompoundTag parts = tag.getCompound("parts");
        for (BodyPart part : BodyPart.values()) {
            if (parts.contains(part.id(), Tag.TAG_COMPOUND)) {
                CompoundTag partTag = parts.getCompound(part.id());
                int index = part.ordinal();
                this.hp[index] = Mth.clamp(partTag.getFloat("hp"), 0.0F, part.maxHp());
                this.bleedTicks[index] = partTag.getInt("bleedTicks");
                this.bleedLevel[index] = partTag.getByte("bleedLevel");
                this.fractureTicks[index] = partTag.getInt("fractureTicks");
            }
        }
        this.blindnessTicks = tag.getInt("blindness");
        this.tremorTicks = tag.getInt("tremor");
        this.tunnelTicks = tag.getInt("tunnel");
        this.painTicks = tag.getInt("painTicks");
        this.painLevel = tag.getByte("painLevel");
        this.painkillerTicks = tag.getInt("painkiller");
        this.poisonTicks = tag.getInt("poisonTicks");
        this.poisonLevel = tag.getByte("poisonLevel");
        this.regenCooldown = tag.getInt("regenCooldown");
        this.dirty = true;
    }

    // ==========================================================================
    // Network
    // ==========================================================================

    private void write(RegistryFriendlyByteBuf buf) {
        for (int i = 0; i < PART_COUNT; i++) {
            buf.writeFloat(this.hp[i]);
            buf.writeVarInt(this.bleedTicks[i]);
            buf.writeByte(this.bleedLevel[i]);
            buf.writeVarInt(this.fractureTicks[i]);
        }
        buf.writeVarInt(this.blindnessTicks);
        buf.writeVarInt(this.tremorTicks);
        buf.writeVarInt(this.tunnelTicks);
        buf.writeVarInt(this.painTicks);
        buf.writeByte(this.painLevel);
        buf.writeVarInt(this.painkillerTicks);
        buf.writeVarInt(this.poisonTicks);
        buf.writeByte(this.poisonLevel);
    }

    private void read(RegistryFriendlyByteBuf buf) {
        for (int i = 0; i < PART_COUNT; i++) {
            this.hp[i] = buf.readFloat();
            this.bleedTicks[i] = buf.readVarInt();
            this.bleedLevel[i] = buf.readByte();
            this.fractureTicks[i] = buf.readVarInt();
        }
        this.blindnessTicks = buf.readVarInt();
        this.tremorTicks = buf.readVarInt();
        this.tunnelTicks = buf.readVarInt();
        this.painTicks = buf.readVarInt();
        this.painLevel = buf.readByte();
        this.painkillerTicks = buf.readVarInt();
        this.poisonTicks = buf.readVarInt();
        this.poisonLevel = buf.readByte();
        this.dirty = false;
    }
}
