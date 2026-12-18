package com.justthecraft.hexcore.storage;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Short-lived "linking mode" after right-clicking a placed Storage Hexcore,
 * so the next inventory right-click binds remote transfer.
 */
public final class StorageLinkPending {
    private static final long TTL_MS = 15_000L;

    private record Entry(ResourceKey<Level> dimension, BlockPos storagePos, long expiresAtMs) {}

    private static final Map<UUID, Entry> PENDING = new ConcurrentHashMap<>();

    private StorageLinkPending() {}

    public static void begin(UUID playerId, ResourceKey<Level> dimension, BlockPos storagePos) {
        PENDING.put(playerId, new Entry(dimension, storagePos.immutable(), System.currentTimeMillis() + TTL_MS));
    }

    public static BlockPos consume(UUID playerId, ResourceKey<Level> dimension) {
        Entry entry = PENDING.get(playerId);
        if (entry == null) {
            return null;
        }
        if (System.currentTimeMillis() > entry.expiresAtMs() || !entry.dimension().equals(dimension)) {
            PENDING.remove(playerId);
            return null;
        }
        PENDING.remove(playerId);
        return entry.storagePos();
    }

    public static boolean hasPending(UUID playerId) {
        Entry entry = PENDING.get(playerId);
        if (entry == null) {
            return false;
        }
        if (System.currentTimeMillis() > entry.expiresAtMs()) {
            PENDING.remove(playerId);
            return false;
        }
        return true;
    }
}
