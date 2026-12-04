package com.tarkovinventory.health;

import com.tarkovinventory.ModAttachments;
import com.tarkovinventory.ModNetwork;
import com.tarkovinventory.TarkovInventoryMenu;
import com.tarkovinventory.TarkovInventoryMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server-side glue between vanilla damage/healing and {@link BodyHealth}.
 */
@EventBusSubscriber(modid = TarkovInventoryMod.MODID)
public final class BodyHealthEvents {
    private BodyHealthEvents() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }

        DamageSource source = event.getSource();
        if (isBypass(source)) {
            return;
        }

        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }

        // Incoming damage is fired before vanilla shield blocking and before
        // the invulnerability-frame check. A blocked hit must not hurt body
        // zones, and a hit inside the i-frame window is handled by vanilla.
        if (player.isBlocking() && player.isDamageSourceBlocked(source)) {
            return;
        }
        if (player.invulnerableTime > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) {
            event.setAmount(amount * BodyHealth.VANILLA_DAMAGE_SCALE);
            return;
        }

        BodyHealth body = ModAttachments.getBodyHealth(player);
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            body.applyExplosion(player, amount, source);
        } else if (source.is(DamageTypeTags.IS_FALL)) {
            body.applyFall(player, amount, source);
        } else {
            BodyPart part = HitPartResolver.resolve(player, source);
            body.applyIncomingDamage(player, part, amount, source);
        }
        body.markDirty();

        if (body.isVitalDestroyed()) {
            // Let vanilla perform the death with the correct damage source.
            event.setAmount(player.getHealth() + 1000.0F);
        } else {
            // The body zones are the primary health pool. The vanilla bar is a
            // slow "vitality" value that still keeps hurt animations and death
            // messages working.
            event.setAmount(amount * BodyHealth.VANILLA_DAMAGE_SCALE);
        }
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getProjectile().level().isClientSide()) {
            return;
        }
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) {
            return;
        }
        if (hit.getEntity() instanceof ServerPlayer target) {
            HitPartResolver.recordProjectileHit(event.getProjectile(), target, hit.getLocation());
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        // Natural regeneration heals 1 HP and only tops up the vanilla bar.
        // Instant health potions heal 2+ HP and also repair body zones. The
        // Regeneration effect is handled by BodyHealth.tick so it works even
        // when the vanilla bar is already full.
        if (event.getAmount() >= 2.0F) {
            ModAttachments.getBodyHealth(player).healDistributed(event.getAmount() * 8.0F);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ModAttachments.getBodyHealth(player).tick(player);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        BodyHealth body = ModAttachments.getBodyHealth(event.getEntity());
        if (event.isWasDeath()) {
            body.reset();
        } else {
            // Returning from the End is a clone too, but it is not a death:
            // keep the current condition.
            body.copyFrom(ModAttachments.getBodyHealth(event.getOriginal()));
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ModNetwork.syncBodyHealth(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ModAttachments.getBodyHealth(player);
            ModNetwork.syncBodyHealth(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ModNetwork.syncBodyHealth(player);
        }
    }

    @SubscribeEvent
    public static void onGameModeChange(PlayerEvent.PlayerChangeGameModeEvent event) {
        if (event.getNewGameMode() != GameType.CREATIVE && event.getNewGameMode() != GameType.SPECTATOR) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.containerMenu instanceof TarkovInventoryMenu) {
                player.closeContainer();
            }
            BodyHealth body = ModAttachments.getBodyHealth(player);
            body.reset();
            ModNetwork.syncBodyHealth(player);
        }
    }

    /**
     * Field bandage: Shift + right click with paper stops the strongest bleed.
     * Kept as a cheap emergency fallback alongside the dedicated medical items.
     */
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.PAPER)) {
            return;
        }
        BodyHealth body = ModAttachments.getBodyHealth(player);
        if (!body.stopBleeding()) {
            return;
        }
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        player.displayClientMessage(Component.translatable("message.tarkovinventory.bandage_used"), true);
        player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, 1.2F);
        event.setCanceled(true);
    }

    private static boolean isBypass(DamageSource source) {
        return source.is(DamageTypes.GENERIC_KILL)
                || source.is(DamageTypes.FELL_OUT_OF_WORLD)
                || source.is(DamageTypes.OUTSIDE_BORDER)
                || source.is(DamageTypes.BAD_RESPAWN_POINT);
    }
}
