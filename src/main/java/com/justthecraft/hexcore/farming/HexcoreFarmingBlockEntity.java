package com.justthecraft.hexcore.farming;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.justthecraft.hexcore.HexcoreVisuals;
import com.justthecraft.hexcore.entity.BoundWorkerEntity;
import com.justthecraft.hexcore.registry.ModBlockEntities;
import com.justthecraft.hexcore.registry.ModDataComponents;
import com.justthecraft.hexcore.registry.ModItems;
import com.justthecraft.hexcore.registry.ModSounds;
import com.justthecraft.hexcore.storage.OwnerIndex;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

public class HexcoreFarmingBlockEntity extends BlockEntity implements HexcoreVisuals {
    private final HexcoreInventory inventory = new HexcoreInventory(ignored -> {
        setChanged();
    });

    private @Nullable UUID ownerUuid;
    private @Nullable Identifier attunedCrop;
    private boolean indexed;
    private HexcoreActivity activity = HexcoreActivity.IDLE;
    private @Nullable UUID workerUuid;
    private int scanCooldown;

    public HexcoreFarmingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEXCORE_FARMING.get(), pos, state);
    }

    public HexcoreInventory getInventory() {
        return inventory;
    }

    public ItemStacksResourceHandler inventoryHandler() {
        return inventory;
    }

    public Optional<UUID> ownerUuid() {
        return Optional.ofNullable(ownerUuid);
    }

    public void setOwnerUuid(UUID uuid) {
        this.ownerUuid = uuid;
        setChanged();
    }

    public Optional<Identifier> attunedCropId() {
        return Optional.ofNullable(attunedCrop);
    }

    public Optional<CropAttunement.CropInfo> cropInfo() {
        return attunedCrop == null ? Optional.empty() : CropAttunement.get(attunedCrop);
    }

    public void setAttunedCrop(@Nullable Identifier id) {
        this.attunedCrop = id;
        setChanged();
        syncToClient();
    }

    /** Called when fed a seed — allows a fresh till pass by the bound worker. */
    public void resetTillState() {
        this.scanCooldown = 0;
        setChanged();
    }

    /** Abort the bound worker mid-sortie (re-attune). */
    public void abortWorker(ServerLevel level) {
        if (workerUuid == null) {
            return;
        }
        var entity = level.getEntity(workerUuid);
        if (entity instanceof BoundWorkerEntity worker) {
            worker.abortAndReturn();
        } else if (entity != null) {
            entity.discard();
            workerUuid = null;
            activity = HexcoreActivity.IDLE;
        }
        setChanged();
        syncToClient();
    }

    /**
     * Re-attune to a new crop: clear old attuned crops into inventory, abort worker, lock new seed.
     */
    public void reattune(ServerLevel level, Identifier newSeedId) {
        Optional<CropAttunement.CropInfo> old = cropInfo();
        boolean changed = attunedCrop == null || !attunedCrop.equals(newSeedId);
        if (changed && old.isPresent()) {
            FarmAreaHelper.clearAttunedCrops(level, worldPosition, old.get(), this::depositHarvest);
        }
        abortWorker(level);
        setAttunedCrop(newSeedId);
        resetTillState();
    }

    @Override
    public HexcoreActivity activity() {
        return activity;
    }

    public void setActivity(HexcoreActivity activity) {
        this.activity = activity;
        setChanged();
        syncToClient();
    }

    @Override
    public float tintR() {
        return cropInfo().map(CropAttunement.CropInfo::tintR).orElse(0.45f);
    }

    @Override
    public float tintG() {
        return cropInfo().map(CropAttunement.CropInfo::tintG).orElse(0.7f);
    }

    @Override
    public float tintB() {
        return cropInfo().map(CropAttunement.CropInfo::tintB).orElse(1.0f);
    }

    @Override
    public boolean glowing() {
        return isOperational() && attunedCrop != null;
    }

    public boolean isOperational() {
        return level instanceof ServerLevel serverLevel
                && ownerUuid != null
                && FarmAreaHelper.isWaterSourceBelow(serverLevel, worldPosition);
    }

    public boolean isBoundWorker(BoundWorkerEntity worker) {
        return workerUuid != null && workerUuid.equals(worker.getUUID());
    }

    public void onWorkerReturned() {
        this.workerUuid = null;
        this.activity = HexcoreActivity.IDLE;
        setChanged();
        syncToClient();
    }

    public void depositHarvest(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemUtil.insertItemReturnRemaining(inventory, stack, false, null);
        setChanged();
    }

    public void loadFromItem(ItemStack stack) {
        Identifier crop = stack.get(ModDataComponents.ATTUNED_CROP.get());
        this.attunedCrop = crop;
    }

    public ItemStack createItemStack() {
        ItemStack stack = new ItemStack(ModItems.HEXCORE_FARMING.get());
        if (attunedCrop != null) {
            stack.set(ModDataComponents.ATTUNED_CROP.get(), attunedCrop);
        }
        return stack;
    }

    public void dropInventory(ServerLevel level, BlockPos pos) {
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = ItemUtil.getStack(inventory, i);
            if (!stack.isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
                inventory.set(i, net.neoforged.neoforge.transfer.item.ItemResource.EMPTY, 0);
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HexcoreFarmingBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        be.ensureIndexed(serverLevel);

        boolean water = FarmAreaHelper.isWaterSourceBelow(serverLevel, pos);
        if (!water || be.ownerUuid == null) {
            if (be.activity != HexcoreActivity.IDLE) {
                be.activity = HexcoreActivity.IDLE;
                be.syncToClient();
            }
            return;
        }

        // Soft ambient FX only when attuned (on) — sparse rune motes
        if (be.attunedCrop != null) {
            if (serverLevel.getGameTime() % 28 == 0) {
                serverLevel.sendParticles(
                        ParticleTypes.ENCHANT,
                        pos.getX() + 0.5,
                        pos.getY() + 0.9,
                        pos.getZ() + 0.5,
                        1,
                        0.18,
                        0.12,
                        0.18,
                        0.0
                );
            }
            if (serverLevel.getGameTime() % 120 == 0) {
                serverLevel.playSound(null, pos, ModSounds.AMBIENT.get(), SoundSource.BLOCKS, 0.1f, 0.95f + serverLevel.getRandom().nextFloat() * 0.1f);
            }
        }

        if (be.workerUuid != null) {
            if (serverLevel.getEntity(be.workerUuid) == null) {
                be.workerUuid = null;
                be.activity = HexcoreActivity.IDLE;
                be.syncToClient();
            }
            return;
        }

        // Off until fed a seed — no tilling, no worker
        if (be.attunedCrop == null) {
            return;
        }

        Optional<CropAttunement.CropInfo> cropOpt = be.cropInfo();
        if (cropOpt.isEmpty()) {
            return;
        }
        CropAttunement.CropInfo crop = cropOpt.get();

        if (be.scanCooldown > 0) {
            be.scanCooldown--;
            return;
        }
        be.scanCooldown = 20;

        // Full pass: per-block till→plant (or harvest), no mid-job return budget
        List<BoundWorkerEntity.WorkTask> tasks = FarmAreaHelper.buildWorkPass(serverLevel, pos, crop);
        if (tasks.isEmpty()) {
            return;
        }

        boolean tilling = tasks.getFirst().type() == BoundWorkerEntity.TaskType.TILL;
        BoundWorkerEntity worker = BoundWorkerEntity.create(serverLevel, pos, tasks);
        be.workerUuid = worker.getUUID();
        be.activity = tilling ? HexcoreActivity.TILLING : HexcoreActivity.WORKING;
        be.setChanged();
        be.syncToClient();
    }

    private void ensureIndexed(ServerLevel level) {
        if (ownerUuid == null) {
            return;
        }
        if (!indexed) {
            OwnerIndex.addFarming(level, ownerUuid, worldPosition);
            indexed = true;
        }
    }

    private void syncToClient() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel serverLevel) {
            dropInventory(serverLevel, pos);
            if (ownerUuid != null) {
                OwnerIndex.removeFarming(serverLevel, ownerUuid, pos);
            }
            if (workerUuid != null) {
                var entity = serverLevel.getEntity(workerUuid);
                if (entity != null) {
                    entity.discard();
                }
            }
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel serverLevel && ownerUuid != null) {
            OwnerIndex.removeFarming(serverLevel, ownerUuid, worldPosition);
            indexed = false;
        }
        super.setRemoved();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory.deserialize(input.childOrEmpty("Inventory"));
        ownerUuid = input.read("Owner", UUIDUtil.CODEC).orElse(null);
        attunedCrop = input.read("AttunedCrop", Identifier.CODEC).orElse(null);
        workerUuid = input.read("Worker", UUIDUtil.CODEC).orElse(null);
        try {
            activity = HexcoreActivity.valueOf(input.getStringOr("Activity", HexcoreActivity.IDLE.name()));
        } catch (IllegalArgumentException ex) {
            activity = HexcoreActivity.IDLE;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        inventory.serialize(output.child("Inventory"));
        if (ownerUuid != null) {
            output.store("Owner", UUIDUtil.CODEC, ownerUuid);
        }
        if (attunedCrop != null) {
            output.store("AttunedCrop", Identifier.CODEC, attunedCrop);
        }
        if (workerUuid != null) {
            output.store("Worker", UUIDUtil.CODEC, workerUuid);
        }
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
