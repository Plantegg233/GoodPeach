package com.goodpeach.registry;

import com.goodpeach.GoodPeachMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSoundEvents {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, GoodPeachMod.MODID);

    /**
     * A separate sound event id that reuses the meadow music file, so the Peach Colony can have its own music entry.
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_PEACH_COLONY =
            SOUND_EVENTS.register("music.overworld.peach_colony", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(GoodPeachMod.MODID, "music.overworld.peach_colony")));

    private ModSoundEvents() {
    }
}
