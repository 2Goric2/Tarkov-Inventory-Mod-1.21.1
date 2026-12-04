package com.tarkovinventory.item;

import com.tarkovinventory.ModAttachments;
import com.tarkovinventory.health.BodyHealth;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A single configurable medical item. It covers every category from the
 * medicine document: medkits, hemostatics, splints, surgery kits, painkillers
 * and stimulators. Behaviour is described by a small {@link Builder}, so the
 * registry stays compact and every item is still a normal Minecraft item.
 */
public class MedicalItem extends Item {
    private final int uses;
    private final float heal;
    private final int bleedCures;
    private final int fractureCures;
    private final float surgeryMin;
    private final float surgeryMax;
    private final int painTicks;
    private final boolean curePoison;
    private final List<EffectSpec> effects;

    private MedicalItem(Properties properties, Builder builder) {
        super(properties);
        this.uses = builder.uses;
        this.heal = builder.heal;
        this.bleedCures = builder.bleedCures;
        this.fractureCures = builder.fractureCures;
        this.surgeryMin = builder.surgeryMin;
        this.surgeryMax = builder.surgeryMax;
        this.painTicks = builder.painTicks;
        this.curePoison = builder.curePoison;
        this.effects = List.copyOf(builder.effects);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }

        BodyHealth body = ModAttachments.getBodyHealth(player);
        boolean used = false;

        if (this.heal > 0.0F && body.needsHealing()) {
            body.healDistributed(this.heal);
            used = true;
        }
        for (int i = 0; i < this.bleedCures; i++) {
            used |= body.stopBleeding();
        }
        for (int i = 0; i < this.fractureCures; i++) {
            used |= body.cureFracture();
        }
        if (this.surgeryMax > 0.0F) {
            used |= body.surgeryRestore(serverPlayer, this.surgeryMin, this.surgeryMax);
        }
        if (this.painTicks > 0) {
            body.relievePain(this.painTicks);
            used = true;
        }
        if (this.curePoison) {
            body.curePoison();
            used = true;
        }
        for (EffectSpec effect : this.effects) {
            player.addEffect(new MobEffectInstance(effect.effect, effect.duration, effect.amplifier, false, true));
            used = true;
        }

        if (!used) {
            player.displayClientMessage(Component.translatable("message.tarkovinventory.nothing_to_heal"), true);
            return InteractionResultHolder.fail(stack);
        }

        body.markDirty();
        level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                SoundSource.PLAYERS, 1.0F, 1.2F);

        if (!player.isCreative()) {
            if (this.uses > 1) {
                EquipmentSlot slot = hand == InteractionHand.MAIN_HAND
                        ? EquipmentSlot.MAINHAND
                        : EquipmentSlot.OFFHAND;
                stack.hurtAndBreak(1, player, slot);
            } else {
                stack.shrink(1);
            }
        }
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (this.uses > 1) {
            tooltip.add(Component.translatable("tooltip.tarkovinventory.uses",
                    this.uses - stack.getDamageValue(), this.uses).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.tarkovinventory.single_use")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (this.heal > 0.0F) {
            tooltip.add(Component.translatable("tooltip.tarkovinventory.heals",
                    Math.round(this.heal)).withStyle(ChatFormatting.GREEN));
        }
        if (this.bleedCures > 0) {
            tooltip.add(Component.translatable("tooltip.tarkovinventory.stops_bleeding")
                    .withStyle(ChatFormatting.RED));
        }
        if (this.fractureCures > 0) {
            tooltip.add(Component.translatable("tooltip.tarkovinventory.fixes_fracture")
                    .withStyle(ChatFormatting.GOLD));
        }
        if (this.surgeryMax > 0.0F) {
            tooltip.add(Component.translatable("tooltip.tarkovinventory.surgery",
                    Math.round(this.surgeryMin * 100.0F), Math.round(this.surgeryMax * 100.0F))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (this.painTicks > 0) {
            tooltip.add(Component.translatable("tooltip.tarkovinventory.painkiller",
                    this.painTicks / 20).withStyle(ChatFormatting.YELLOW));
        }
        if (this.curePoison) {
            tooltip.add(Component.translatable("tooltip.tarkovinventory.antidote")
                    .withStyle(ChatFormatting.GREEN));
        }
        for (EffectSpec effect : this.effects) {
            tooltip.add(effect.effect.value().getDisplayName().copy()
                    .withStyle(ChatFormatting.BLUE));
        }
    }

    private record EffectSpec(Holder<MobEffect> effect, int duration, int amplifier) {
    }

    public static final class Builder {
        private int uses = 1;
        private float heal;
        private int bleedCures;
        private int fractureCures;
        private float surgeryMin;
        private float surgeryMax;
        private int painTicks;
        private boolean curePoison;
        private final List<EffectSpec> effects = new ArrayList<>();

        public Builder uses(int uses) {
            this.uses = Math.max(1, uses);
            return this;
        }

        public Builder heal(float amount) {
            this.heal = amount;
            return this;
        }

        public Builder bleed(int cures) {
            this.bleedCures = cures;
            return this;
        }

        public Builder fracture(int cures) {
            this.fractureCures = cures;
            return this;
        }

        public Builder surgery(float minRatio, float maxRatio) {
            this.surgeryMin = minRatio;
            this.surgeryMax = maxRatio;
            return this;
        }

        public Builder pain(int seconds) {
            this.painTicks = seconds * 20;
            return this;
        }

        public Builder antidote() {
            this.curePoison = true;
            return this;
        }

        public Builder effect(Holder<MobEffect> effect, int seconds, int amplifier) {
            this.effects.add(new EffectSpec(effect, seconds * 20, amplifier));
            return this;
        }

        public MedicalItem build() {
            Properties properties = new Properties();
            if (this.uses > 1) {
                properties.durability(this.uses);
            } else {
                properties.stacksTo(16);
            }
            return new MedicalItem(properties, this);
        }
    }
}
