package com.justthecraft.hexcore.registry;

import java.util.function.Supplier;

import com.justthecraft.hexcore.HexcoreMod;
import com.justthecraft.hexcore.entity.BoundWorkerEntity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister.Entities ENTITY_TYPES = DeferredRegister.createEntities(HexcoreMod.MOD_ID);

    public static final Supplier<EntityType<BoundWorkerEntity>> BOUND_WORKER = ENTITY_TYPES.registerEntityType(
            "bound_worker",
            BoundWorkerEntity::new,
            MobCategory.MISC,
            builder -> builder
                    .sized(0.6f, 0.8f)
                    .eyeHeight(0.5f)
                    .clientTrackingRange(8)
                    .updateInterval(3)
                    .fireImmune()
    );

    private ModEntities() {}

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
    }
}
