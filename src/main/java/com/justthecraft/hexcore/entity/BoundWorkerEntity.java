package com.justthecraft.hexcore.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.network.syncher.SynchedEntityData;

/**
 * Bound Hexcore worker stub (Allay-like). Invulnerable; plant/harvest AI comes later.
 */
public class BoundWorkerEntity extends Entity {
    public BoundWorkerEntity(EntityType<? extends BoundWorkerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // Synced fields added when worker state is implemented.
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        // Persistence added with Farming binding.
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        // Persistence added with Farming binding.
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource damageSource, float amount) {
        // Invulnerable by design.
        return false;
    }
}
