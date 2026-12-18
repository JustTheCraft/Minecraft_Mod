package com.justthecraft.hexcore.registry;

import com.justthecraft.hexcore.HexcoreMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, HexcoreMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT =
            register("ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TILL =
            register("till");
    public static final DeferredHolder<SoundEvent, SoundEvent> LAUNCH =
            register("launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> RETURN =
            register("return");
    public static final DeferredHolder<SoundEvent, SoundEvent> HARVEST =
            register("harvest");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRANSFER =
            register("transfer");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(HexcoreMod.MOD_ID, name)
        ));
    }

    private ModSounds() {}

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
