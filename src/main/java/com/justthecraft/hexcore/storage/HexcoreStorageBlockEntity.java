package com.justthecraft.hexcore.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.justthecraft.hexcore.HexcoreVisuals;
import com.justthecraft.hexcore.farming.HexcoreActivity;
import com.justthecraft.hexcore.farming.HexcoreFarmingBlockEntity;
import com.justthecraft.hexcore.registry.ModBlockEntities;
import com.justthecraft.hexcore.registry.ModSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.ResourceStack;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class HexcoreStorageBlockEntity extends BlockEntity implements HexcoreVisuals {
    private @Nullable UUID ownerUuid;
    private boolean indexed;
    private double transferDebt;
    private HexcoreActivity activity = HexcoreActivity.IDLE;
    private int roundRobin;

    public HexcoreStorageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEXCORE_STORAGE.get(), pos, state);
    }

    public Optional<UUID> ownerUuid() {
        return Optional.ofNullable(ownerUuid);
    }

    public void setOwnerUuid(UUID uuid) {
        this.ownerUuid = uuid;
        setChanged();
    }

    @Override
    public HexcoreActivity activity() {
        return activity;
    }

    @Override
    public float tintR() {
        return 0.4f;
    }

    @Override
    public float tintG() {
        return 0.75f;
    }

    @Override
    public float tintB() {
        return 1.0f;
    }

    @Override
    public boolean glowing() {
        return isOperational();
    }

    public boolean isOperational() {
        return level instanceof ServerLevel serverLevel
                && ownerUuid != null
                && hasValidInventoryBelow(serverLevel);
    }

    private boolean hasValidInventoryBelow(ServerLevel level) {
        return getBelowHandler(level) != null;
    }

    private @Nullable ResourceHandler<ItemResource> getBelowHandler(ServerLevel level) {
        BlockPos below = worldPosition.below();
        return level.getCapability(Capabilities.Item.BLOCK, below, Direction.UP);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HexcoreStorageBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel) || be.ownerUuid == null) {
            return;
        }
        be.ensureIndexed(serverLevel);

        ResourceHandler<ItemResource> target = be.getBelowHandler(serverLevel);
        if (target == null) {
            be.setActivity(HexcoreActivity.IDLE);
            return;
        }

        if (serverLevel.getGameTime() % 8 == 0) {
            serverLevel.sendParticles(
                    ParticleTypes.ENCHANT,
                    pos.getX() + 0.5,
                    pos.getY() + 0.85,
                    pos.getZ() + 0.5,
                    4,
                    0.25,
                    0.2,
                    0.25,
                    0.0
            );
            serverLevel.sendParticles(
                    ParticleTypes.END_ROD,
                    pos.getX() + 0.5,
                    pos.getY() + 0.9,
                    pos.getZ() + 0.5,
                    1,
                    0.15,
                    0.1,
                    0.15,
                    0.0
            );
        }
        if (serverLevel.getGameTime() % 80 == 0) {
            serverLevel.playSound(null, pos, ModSounds.AMBIENT.get(), SoundSource.BLOCKS, 0.2f, 1.05f);
        }

        int n = Math.max(1, OwnerIndex.activeStorageCount(serverLevel, be.ownerUuid));
        be.transferDebt += 1.0 / (n * 20.0);

        boolean transferred = false;
        while (be.transferDebt >= 1.0) {
            if (!be.tryTransferOneStack(serverLevel, target)) {
                break;
            }
            be.transferDebt -= 1.0;
            transferred = true;
        }

        be.setActivity(transferred ? HexcoreActivity.TRANSFERRING : HexcoreActivity.IDLE);
        if (transferred) {
            be.pulseArc(serverLevel);
        }
    }

    private boolean tryTransferOneStack(ServerLevel level, ResourceHandler<ItemResource> target) {
        OwnerIndex.OwnerSet set = OwnerIndex.get(level, ownerUuid);
        if (set == null || set.farming().isEmpty()) {
            return false;
        }

        List<BlockPos> farms = new ArrayList<>(set.farming());
        if (farms.isEmpty()) {
            return false;
        }
        int start = Math.floorMod(roundRobin++, farms.size());
        for (int i = 0; i < farms.size(); i++) {
            BlockPos farmPos = farms.get((start + i) % farms.size());
            if (!level.isLoaded(farmPos)) {
                continue;
            }
            if (!(level.getBlockEntity(farmPos) instanceof HexcoreFarmingBlockEntity farming)) {
                continue;
            }
            if (!ownerUuid.equals(farming.ownerUuid().orElse(null))) {
                continue;
            }
            if (farming.getInventory().isCompletelyEmpty()) {
                continue;
            }

            // Move up to one full stack of the first available item
            try (Transaction tx = Transaction.open(null)) {
                ResourceStack<ItemResource> moved = ResourceHandlerUtil.moveFirst(
                        farming.inventoryHandler(),
                        target,
                        resource -> !resource.isEmpty(),
                        64,
                        tx
                );
                if (moved != null && moved.amount() > 0) {
                    // Cap to max stack of that resource for "1 full stack" semantics when stack size < 64
                    tx.commit();
                    return true;
                }
            }
        }
        return false;
    }

    private void pulseArc(ServerLevel level) {
        BlockPos below = worldPosition.below();
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 0.2;
        double z = worldPosition.getZ() + 0.5;
        double tx = below.getX() + 0.5;
        double ty = below.getY() + 1.0;
        double tz = below.getZ() + 0.5;
        for (int i = 0; i <= 10; i++) {
            double t = i / 10.0;
            level.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK,
                    x + (tx - x) * t,
                    y + (ty - y) * t,
                    z + (tz - z) * t,
                    2,
                    0.04,
                    0.04,
                    0.04,
                    0.0
            );
            if (i % 2 == 0) {
                level.sendParticles(
                        ParticleTypes.END_ROD,
                        x + (tx - x) * t,
                        y + (ty - y) * t,
                        z + (tz - z) * t,
                        1,
                        0.02,
                        0.02,
                        0.02,
                        0.0
                );
            }
        }
        level.sendParticles(ParticleTypes.FIREWORK, x, y, z, 6, 0.05, 0.05, 0.05, 0.02);
        level.playSound(null, worldPosition, ModSounds.TRANSFER.get(), SoundSource.BLOCKS, 0.65f, 1.0f);
    }

    private void setActivity(HexcoreActivity next) {
        if (this.activity != next) {
            this.activity = next;
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    }

    private void ensureIndexed(ServerLevel level) {
        if (ownerUuid != null && !indexed) {
            OwnerIndex.addStorage(level, ownerUuid, worldPosition);
            indexed = true;
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel serverLevel && ownerUuid != null) {
            OwnerIndex.removeStorage(serverLevel, ownerUuid, pos);
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel serverLevel && ownerUuid != null) {
            OwnerIndex.removeStorage(serverLevel, ownerUuid, worldPosition);
            indexed = false;
        }
        super.setRemoved();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ownerUuid = input.read("Owner", UUIDUtil.CODEC).orElse(null);
        transferDebt = input.getDoubleOr("TransferDebt", 0.0);
        try {
            activity = HexcoreActivity.valueOf(input.getStringOr("Activity", HexcoreActivity.IDLE.name()));
        } catch (IllegalArgumentException ex) {
            activity = HexcoreActivity.IDLE;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (ownerUuid != null) {
            output.store("Owner", UUIDUtil.CODEC, ownerUuid);
        }
        output.putDouble("TransferDebt", transferDebt);
        output.putString("Activity", activity.name());
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
