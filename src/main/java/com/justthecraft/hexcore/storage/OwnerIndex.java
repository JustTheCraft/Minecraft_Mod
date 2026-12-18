package com.justthecraft.hexcore.storage;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Per-dimension index of Farming / Storage Hexcores by owner UUID.
 */
public final class OwnerIndex {
    private static final Map<ResourceKey<Level>, Map<UUID, OwnerSet>> BY_DIMENSION = new ConcurrentHashMap<>();

    public static final class OwnerSet {
        private final Set<BlockPos> farming = ConcurrentHashMap.newKeySet();
        private final Set<BlockPos> storage = ConcurrentHashMap.newKeySet();

        public Set<BlockPos> farming() {
            return Collections.unmodifiableSet(farming);
        }

        public Set<BlockPos> storage() {
            return Collections.unmodifiableSet(storage);
        }
    }

    private OwnerIndex() {}

    private static Map<UUID, OwnerSet> dim(ServerLevel level) {
        return BY_DIMENSION.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
    }

    private static OwnerSet set(ServerLevel level, UUID owner) {
        return dim(level).computeIfAbsent(owner, k -> new OwnerSet());
    }

    public static void addFarming(ServerLevel level, UUID owner, BlockPos pos) {
        set(level, owner).farming.add(pos.immutable());
    }

    public static void removeFarming(ServerLevel level, UUID owner, BlockPos pos) {
        OwnerSet s = dim(level).get(owner);
        if (s != null) {
            s.farming.remove(pos);
        }
    }

    public static void addStorage(ServerLevel level, UUID owner, BlockPos pos) {
        set(level, owner).storage.add(pos.immutable());
    }

    public static void removeStorage(ServerLevel level, UUID owner, BlockPos pos) {
        OwnerSet s = dim(level).get(owner);
        if (s != null) {
            s.storage.remove(pos);
        }
    }

    public static @Nullable OwnerSet get(ServerLevel level, UUID owner) {
        return dim(level).get(owner);
    }

    public static int activeStorageCount(ServerLevel level, UUID owner) {
        OwnerSet s = get(level, owner);
        if (s == null) {
            return 0;
        }
        int n = 0;
        for (BlockPos pos : s.storage) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof HexcoreStorageBlockEntity storage && storage.isOperational()) {
                n++;
            }
        }
        return n;
    }
}
