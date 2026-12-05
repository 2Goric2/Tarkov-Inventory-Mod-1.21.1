package com.tarkovinventory;

import com.tarkovinventory.item.Ak74Item;
import com.tarkovinventory.item.Ar2ArmorItem;
import com.tarkovinventory.item.GeoBackpackItem;
import com.tarkovinventory.item.MedicalItem;
import com.tarkovinventory.item.TacticalVestItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Every medicine item from the design document: medkits, hemostatics, splints,
 * surgery kits, painkillers, stimulators and medical barter items.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TarkovInventoryMod.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TarkovInventoryMod.MODID);

    private static final List<DeferredItem<Item>> ALL = new ArrayList<>();

    // --- Medkits --------------------------------------------------------------
    public static final DeferredItem<Item> AI2 = med("ai2",
            MedicalItem.builder().uses(2).heal(50));
    public static final DeferredItem<Item> CAR_MEDKIT = med("car_medkit",
            MedicalItem.builder().uses(2).heal(70).bleed(1));
    public static final DeferredItem<Item> SALEWA = med("salewa",
            MedicalItem.builder().uses(4).heal(85).bleed(2));
    public static final DeferredItem<Item> IFAK = med("ifak",
            MedicalItem.builder().uses(3).heal(50).bleed(2).antidote());
    public static final DeferredItem<Item> AFAK = med("afak",
            MedicalItem.builder().uses(4).heal(60).bleed(2).antidote());
    public static final DeferredItem<Item> GRIZZLY = med("grizzly",
            MedicalItem.builder().uses(5).heal(175).bleed(3).fracture(3).antidote());

    // --- Hemostatics ----------------------------------------------------------
    public static final DeferredItem<Item> STERILE_BANDAGE = med("sterile_bandage",
            MedicalItem.builder().bleed(1));
    public static final DeferredItem<Item> ARMY_BANDAGE = med("army_bandage",
            MedicalItem.builder().uses(2).bleed(1));
    public static final DeferredItem<Item> ESMARCH_TOURNIQUET = med("esmarch_tourniquet",
            MedicalItem.builder().bleed(1));
    public static final DeferredItem<Item> CAT_TOURNIQUET = med("cat_tourniquet",
            MedicalItem.builder().bleed(1));
    public static final DeferredItem<Item> CALOK_B = med("calok_b",
            MedicalItem.builder().uses(3).bleed(1));

    // --- Splints --------------------------------------------------------------
    public static final DeferredItem<Item> IMMOBILIZING_SPLINT = med("immobilizing_splint",
            MedicalItem.builder().fracture(1));
    public static final DeferredItem<Item> ALUMINUM_SPLINT = med("aluminum_splint",
            MedicalItem.builder().uses(3).fracture(1));
    public static final DeferredItem<Item> TIGZRESQ = med("tigzresq",
            MedicalItem.builder().uses(7).fracture(1));

    // --- Surgery --------------------------------------------------------------
    public static final DeferredItem<Item> CMS = med("cms",
            MedicalItem.builder().uses(3).surgery(0.25F, 0.45F));
    public static final DeferredItem<Item> SURV12 = med("surv12",
            MedicalItem.builder().uses(9).surgery(0.60F, 0.72F).fracture(1));

    // --- Painkillers ----------------------------------------------------------
    public static final DeferredItem<Item> ANALGIN = med("analgin",
            MedicalItem.builder().pain(95));
    public static final DeferredItem<Item> AUGMENTIN = med("augmentin",
            MedicalItem.builder().pain(155));
    public static final DeferredItem<Item> IBUPROFEN = med("ibuprofen",
            MedicalItem.builder().pain(290));
    public static final DeferredItem<Item> VASELINE = med("vaseline",
            MedicalItem.builder().pain(350));
    public static final DeferredItem<Item> GOLDEN_STAR = med("golden_star",
            MedicalItem.builder().pain(370));

    // --- Stimulators ----------------------------------------------------------
    public static final DeferredItem<Item> MORPHINE = med("morphine",
            MedicalItem.builder().pain(305));
    public static final DeferredItem<Item> TRAMADOL = med("tramadol",
            MedicalItem.builder().pain(120)
                    .effect(MobEffects.MOVEMENT_SPEED, 120, 1)
                    .effect(MobEffects.DAMAGE_BOOST, 120, 0));
    public static final DeferredItem<Item> PROPITAL = med("propital",
            MedicalItem.builder().effect(MobEffects.REGENERATION, 300, 0));
    public static final DeferredItem<Item> ETG_CHANGE = med("etg_change",
            MedicalItem.builder().effect(MobEffects.REGENERATION, 60, 2));
    public static final DeferredItem<Item> AHF1M = med("ahf1m",
            MedicalItem.builder().heal(20).bleed(1));
    public static final DeferredItem<Item> ZAGUSTIN = med("zagustin",
            MedicalItem.builder().bleed(2).effect(MobEffects.DAMAGE_RESISTANCE, 120, 1));
    public static final DeferredItem<Item> PERFOTORAN = med("perfotoran",
            MedicalItem.builder().heal(40).bleed(1).antidote()
                    .effect(MobEffects.REGENERATION, 100, 1));
    public static final DeferredItem<Item> PNB = med("pnb",
            MedicalItem.builder().effect(MobEffects.DAMAGE_BOOST, 120, 1)
                    .effect(MobEffects.REGENERATION, 40, 1));
    public static final DeferredItem<Item> ADRENALINE = med("adrenaline",
            MedicalItem.builder().effect(MobEffects.MOVEMENT_SPEED, 120, 1)
                    .effect(MobEffects.DIG_SPEED, 120, 1)
                    .effect(MobEffects.REGENERATION, 100, 1));
    public static final DeferredItem<Item> L1 = med("l1",
            MedicalItem.builder().effect(MobEffects.MOVEMENT_SPEED, 180, 1)
                    .effect(MobEffects.DAMAGE_BOOST, 180, 0));
    public static final DeferredItem<Item> SJ1 = med("sj1",
            MedicalItem.builder().effect(MobEffects.MOVEMENT_SPEED, 180, 1)
                    .effect(MobEffects.DAMAGE_RESISTANCE, 180, 0));
    public static final DeferredItem<Item> SJ6 = med("sj6",
            MedicalItem.builder().effect(MobEffects.MOVEMENT_SPEED, 180, 1)
                    .effect(MobEffects.REGENERATION, 180, 0));
    public static final DeferredItem<Item> SJ9 = med("sj9",
            MedicalItem.builder().effect(MobEffects.FIRE_RESISTANCE, 300, 0));
    public static final DeferredItem<Item> SJ12 = med("sj12",
            MedicalItem.builder().effect(MobEffects.REGENERATION, 240, 0)
                    .effect(MobEffects.SATURATION, 60, 0));
    public static final DeferredItem<Item> BTG3 = med("btg3",
            MedicalItem.builder().effect(MobEffects.NIGHT_VISION, 300, 0)
                    .effect(MobEffects.MOVEMENT_SPEED, 180, 0));
    public static final DeferredItem<Item> BTG2A2 = med("btg2a2",
            MedicalItem.builder().effect(MobEffects.MOVEMENT_SPEED, 300, 0));
    public static final DeferredItem<Item> MELDONIN = med("meldonin",
            MedicalItem.builder().effect(MobEffects.DAMAGE_BOOST, 300, 0)
                    .effect(MobEffects.MOVEMENT_SPEED, 300, 0));
    public static final DeferredItem<Item> MULE = med("mule",
            MedicalItem.builder().effect(MobEffects.DAMAGE_BOOST, 300, 1)
                    .effect(MobEffects.MOVEMENT_SPEED, 300, 0));
    public static final DeferredItem<Item> P22 = med("p22",
            MedicalItem.builder().effect(MobEffects.DAMAGE_RESISTANCE, 300, 1)
                    .effect(MobEffects.REGENERATION, 200, 0));
    public static final DeferredItem<Item> OBDOLBOS = med("obdolbos",
            MedicalItem.builder().effect(MobEffects.REGENERATION, 200, 0)
                    .effect(MobEffects.CONFUSION, 200, 0)
                    .effect(MobEffects.NIGHT_VISION, 200, 0));
    public static final DeferredItem<Item> OBDOLBOS_2 = med("obdolbos_2",
            MedicalItem.builder().effect(MobEffects.DAMAGE_BOOST, 300, 1)
                    .effect(MobEffects.MOVEMENT_SPEED, 300, 1)
                    .effect(MobEffects.REGENERATION, 200, 0));
    public static final DeferredItem<Item> XTG12 = med("xtg12",
            MedicalItem.builder().antidote());

    // --- Medical barter items -------------------------------------------------
    public static final DeferredItem<Item> LEDX = simple("ledx");
    public static final DeferredItem<Item> OPHTHALMOSCOPE = simple("ophthalmoscope");
    public static final DeferredItem<Item> BLOODSET = simple("bloodset");
    public static final DeferredItem<Item> DISPOSABLE_SYRINGE = simple("disposable_syringe");
    public static final DeferredItem<Item> SALINE_SOLUTION = simple("saline_solution");
    public static final DeferredItem<Item> MEDICAL_TOOLS = simple("medical_tools");
    public static final DeferredItem<Item> PILE_OF_MEDS = simple("pile_of_meds");
    public static final DeferredItem<Item> DEFIBRILLATOR = simple("defibrillator");
    public static final DeferredItem<Item> ACESO_XPRESS = simple("aceso_xpress");
    public static final DeferredItem<Item> AQUAPEPS = simple("aquapeps");
    public static final DeferredItem<Item> HYDROGEN_PEROXIDE = simple("hydrogen_peroxide");
    public static final DeferredItem<Item> OLOLO_MULTIVITAMINS = simple("ololo_multivitamins");
    public static final DeferredItem<Item> NOOBY_SHIELD = simple("nooby_shield");

    // --- 3D equipment (GeckoLib) ----------------------------------------------
    public static final DeferredItem<Item> AK74 = equipment("ak74",
            () -> new Ak74Item(new Item.Properties().durability(750)));
    public static final DeferredItem<Item> BACKPACK = equipment("backpack",
            () -> new GeoBackpackItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> TACTICAL_VEST = equipment("tactical_vest",
            () -> new TacticalVestItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> AR2 = equipment("ar2",
            () -> new Ar2ArmorItem(new Item.Properties().durability(420)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MEDICAL_TAB =
            TABS.register("medical", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tarkovinventory.medical"))
                    .icon(() -> new ItemStack(GRIZZLY.get()))
                    .displayItems((parameters, output) -> {
                        for (DeferredItem<Item> item : ALL) {
                            output.accept(item.get());
                        }
                    })
                    .build());

    private ModItems() {
    }

    private static DeferredItem<Item> med(String name, MedicalItem.Builder builder) {
        DeferredItem<Item> item = ITEMS.register(name, builder::build);
        ALL.add(item);
        return item;
    }

    private static DeferredItem<Item> equipment(String name, java.util.function.Supplier<Item> factory) {
        DeferredItem<Item> item = ITEMS.register(name, factory);
        ALL.add(item);
        return item;
    }

    private static DeferredItem<Item> simple(String name) {
        DeferredItem<Item> item = ITEMS.registerSimpleItem(name);
        ALL.add(item);
        return item;
    }
}
