package com.goodpeach.registry;

import com.goodpeach.GoodPeachMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's own creative tab: everything the mod adds lives here instead of being scattered over vanilla tabs. */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GoodPeachMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PEACH =
            CREATIVE_MODE_TABS.register("peach",
                    () -> CreativeModeTab.builder()
                            .title(Component.translatable("itemGroup.goodpeach"))
                            .icon(() -> new ItemStack(ModItems.WIZARD_PEACH.get()))
                            .displayItems((parameters, output) -> {
                                output.accept(ModItems.WIZARD_PEACH.get());
                                output.accept(ModItems.PEACH_STAFF.get());
                                output.accept(ModItems.BONE_WHISTLE.get());
                                output.accept(ModItems.PEA_INTED_HAT.get());
                                output.accept(ModItems.WIZARD_PEACH_SPAWN_EGG.get());
                            })
                            .build());

    private ModCreativeTabs() {
    }
}
