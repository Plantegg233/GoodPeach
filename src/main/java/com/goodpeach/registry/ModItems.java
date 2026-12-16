package com.goodpeach.registry;

import com.goodpeach.GoodPeachMod;
import com.goodpeach.item.BoneWhistleItem;
import com.goodpeach.item.PeachStaffItem;
import com.goodpeach.item.PeaIntedHatItem;
import com.goodpeach.item.WizardPeachItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GoodPeachMod.MODID);

    public static final DeferredItem<SpawnEggItem> WIZARD_PEACH_SPAWN_EGG =
            ITEMS.register("wizard_peach_spawn_egg",
                    () -> new SpawnEggItem(ModEntities.WIZARD_PEACH.get(), 0xF7A8C0, 0x2B2B3A, new Item.Properties()));

    public static final DeferredItem<WizardPeachItem> WIZARD_PEACH =
            ITEMS.register("wizard_peach",
                    () -> new WizardPeachItem(new Item.Properties()
                            .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.1667F).build())
                            .stacksTo(64)));

    public static final DeferredItem<PeachStaffItem> PEACH_STAFF =
            ITEMS.register("peach_staff",
                    () -> new PeachStaffItem(new Item.Properties()
                            .stacksTo(1)
                            .durability(250)
                            .attributes(PeachStaffItem.createAttributes())));

    public static final DeferredItem<BoneWhistleItem> BONE_WHISTLE =
            ITEMS.register("bone_whistle",
                    () -> new BoneWhistleItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<PeaIntedHatItem> PEA_INTED_HAT =
            ITEMS.register("pea_inted_hat",
                    () -> new PeaIntedHatItem(new Item.Properties()
                            .durability(165)
                            .attributes(PeaIntedHatItem.createAttributes())));

    /** Sprite-only item, used as the icon of the "Caution: Reversing" advancement. */
    public static final DeferredItem<Item> BEWITCHMENT_ICON =
            ITEMS.register("bewitchment_icon", () -> new Item(new Item.Properties()));

    /** Sprite-only item, used as the icon of the "Utopia" advancement. */
    public static final DeferredItem<Item> COLONY_ICON =
            ITEMS.register("colony_icon", () -> new Item(new Item.Properties()));

    /** Sprite-only item, used as the icon of the "Chill Out!" advancement. */
    public static final DeferredItem<Item> CHILL_ICON =
            ITEMS.register("chill_icon", () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> BOMBER_ICON =
            ITEMS.register("bomber_icon", () -> new Item(new Item.Properties()));

    private ModItems() {
    }
}
