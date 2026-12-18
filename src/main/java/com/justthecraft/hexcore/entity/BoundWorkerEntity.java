package com.justthecraft.hexcore.entity;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.justthecraft.hexcore.farming.CropAttunement;
import com.justthecraft.hexcore.farming.HexcoreFarmingBlockEntity;
import com.justthecraft.hexcore.registry.ModEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Invulnerable Allay-like worker bound to a Farming Hexcore.
 */
public class BoundWorkerEntity extends Entity {
    public enum TaskType {
        PLANT,
        HARVEST
    }

    public record WorkTask(BlockPos pos, TaskType type) {}

    private @Nullable UUID ownerHexcoreUuid;
    private BlockPos homePos = BlockPos.ZERO;
    private final Deque<WorkTask> tasks = new ArrayDeque<>();
    private boolean returning;
    private int workCooldown;

    public BoundWorkerEntity(EntityType<? extends BoundWorkerEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvulnerable(true);
    }

    public static BoundWorkerEntity create(ServerLevel level, BlockPos home, List<WorkTask> work) {
        BoundWorkerEntity worker = new BoundWorkerEntity(ModEntities.BOUND_WORKER.get(), level);
        worker.homePos = home.immutable();
        worker.tasks.addAll(work);
        worker.setPos(home.getX() + 0.5, home.getY() + 0.85, home.getZ() + 0.5);
        level.addFreshEntity(worker);
        level.playSound(null, home, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.NEUTRAL, 0.5f, 1.4f);
        level.sendParticles(ParticleTypes.END_ROD, home.getX() + 0.5, home.getY() + 0.9, home.getZ() + 0.5, 18, 0.25, 0.25, 0.25, 0.02);
        return worker;
    }

    public void setOwnerHexcore(UUID hexcoreId) {
        this.ownerHexcoreUuid = hexcoreId;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.homePos = input.read("home", BlockPos.CODEC).orElse(BlockPos.ZERO);
        this.returning = input.getBooleanOr("returning", false);
        input.read("owner", net.minecraft.core.UUIDUtil.CODEC).ifPresent(id -> this.ownerHexcoreUuid = id);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.store("home", BlockPos.CODEC, homePos);
        output.putBoolean("returning", returning);
        if (ownerHexcoreUuid != null) {
            output.store("owner", net.minecraft.core.UUIDUtil.CODEC, ownerHexcoreUuid);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource damageSource, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean skipAttackInteraction(Entity entity) {
        return true;
    }

    @Override
    public void playerTouch(Player player) {
        // Non-interactable
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) {
            // Client trail particles
            if (level().isClientSide() && tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.END_ROD, getX(), getY() + 0.3, getZ(), 0, 0.01, 0);
            }
            return;
        }

        if (workCooldown > 0) {
            workCooldown--;
        }

        BlockEntity be = serverLevel.getBlockEntity(homePos);
        if (!(be instanceof HexcoreFarmingBlockEntity farming) || !farming.isBoundWorker(this)) {
            discard();
            return;
        }

        if (returning || tasks.isEmpty()) {
            moveToward(homePos.getX() + 0.5, homePos.getY() + 0.7, homePos.getZ() + 0.5, 0.35);
            if (distanceToSqr(homePos.getX() + 0.5, homePos.getY() + 0.7, homePos.getZ() + 0.5) < 0.35) {
                serverLevel.playSound(null, homePos, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, SoundSource.NEUTRAL, 0.4f, 0.8f);
                serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 0.2, getZ(), 12, 0.15, 0.15, 0.15, 0.01);
                farming.onWorkerReturned();
                discard();
            }
            return;
        }

        WorkTask task = tasks.peek();
        double tx = task.pos().getX() + 0.5;
        double ty = task.pos().getY() + 0.35;
        double tz = task.pos().getZ() + 0.5;
        moveToward(tx, ty, tz, 0.28);

        if (distanceToSqr(tx, ty, tz) < 0.55 && workCooldown <= 0) {
            perform(serverLevel, farming, task);
            tasks.poll();
            workCooldown = 4;
            if (tasks.isEmpty()) {
                returning = true;
            }
        }

        if (tickCount % 3 == 0) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.2, getZ(), 1, 0.05, 0.05, 0.05, 0.0);
        }
    }

    private void moveToward(double x, double y, double z, double speed) {
        Vec3 delta = new Vec3(x - getX(), y - getY(), z - getZ());
        double dist = delta.length();
        if (dist < 1.0E-4) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 step = delta.normalize().scale(Math.min(speed, dist));
        setDeltaMovement(step);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
    }

    private void perform(ServerLevel level, HexcoreFarmingBlockEntity farming, WorkTask task) {
        CropAttunement.CropInfo crop = farming.cropInfo().orElse(null);
        if (crop == null) {
            return;
        }
        BlockPos pos = task.pos();
        if (task.type() == TaskType.PLANT) {
            if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.FARMLAND)) {
                level.setBlock(pos, CropAttunement.youngCrop(crop), 3);
                level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.5f, 1.0f);
            }
        } else {
            if (CropAttunement.isMatureAttunedCrop(level.getBlockState(pos), crop)) {
                List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
                level.setBlock(pos, CropAttunement.youngCrop(crop), 3);
                for (ItemStack drop : drops) {
                    farming.depositHarvest(drop);
                }
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.35f, 1.6f);
                level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.02);
            }
        }
    }
}
