package com.justthecraft.hexcore.entity;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.justthecraft.hexcore.farming.CropAttunement;
import com.justthecraft.hexcore.farming.FarmAreaHelper;
import com.justthecraft.hexcore.farming.HexcoreFarmingBlockEntity;
import com.justthecraft.hexcore.registry.ModEntities;
import com.justthecraft.hexcore.registry.ModSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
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
 * Continuous smooth flight (vanilla Allay feel) — no block-to-block teleports,
 * no mid-job bounce home, minimal particle trail.
 */
public class BoundWorkerEntity extends Entity {
    public enum TaskType {
        TILL,
        PLANT,
        HARVEST
    }

    public record WorkTask(BlockPos pos, TaskType type) {}

    /** Cruise near vanilla Allay flying speed. */
    private static final double CRUISE_SPEED = 0.45;
    private static final double RETURN_SPEED = 0.5;
    private static final double ARRIVE_DIST_SQ = 0.55;
    private static final double WORK_RANGE_SQ = 1.15;
    /** Acceleration blend — higher = snappier, lower = floatier. */
    private static final double ACCEL = 0.18;
    private static final double DRAG = 0.91;

    private @Nullable UUID ownerHexcoreUuid;
    private BlockPos homePos = BlockPos.ZERO;
    private final Deque<WorkTask> tasks = new ArrayDeque<>();
    private boolean returning;
    private int workCooldown;
    private Vec3 velocity = Vec3.ZERO;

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
        worker.setPos(home.getX() + 0.5, home.getY() + 1.2, home.getZ() + 0.5);
        level.addFreshEntity(worker);
        level.playSound(null, home, ModSounds.LAUNCH.get(), SoundSource.NEUTRAL, 0.22f, 1.15f);
        level.sendParticles(ParticleTypes.ENCHANT, home.getX() + 0.5, home.getY() + 0.9, home.getZ() + 0.5, 6, 0.2, 0.15, 0.2, 0.0);
        return worker;
    }

    public void setOwnerHexcore(UUID hexcoreId) {
        this.ownerHexcoreUuid = hexcoreId;
    }

    /** Abort remaining work and return home (e.g. re-attune mid-sortie). */
    public void abortAndReturn() {
        tasks.clear();
        returning = true;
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
        // Keep old pos for client interpolation (smooth render between ticks)
        xo = getX();
        yo = getY();
        zo = getZ();
        xRotO = getXRot();
        yRotO = getYRot();

        super.tick();

        if (!(level() instanceof ServerLevel serverLevel)) {
            // No client particle trail — was overbearing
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
            flyToward(homePos.getX() + 0.5, homePos.getY() + 1.0, homePos.getZ() + 0.5, RETURN_SPEED);
            if (distanceToSqr(homePos.getX() + 0.5, homePos.getY() + 1.0, homePos.getZ() + 0.5) < ARRIVE_DIST_SQ) {
                serverLevel.playSound(null, homePos, ModSounds.RETURN.get(), SoundSource.NEUTRAL, 0.18f, 1.1f);
                serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 0.2, getZ(), 4, 0.1, 0.1, 0.1, 0.01);
                farming.onWorkerReturned();
                discard();
            }
            return;
        }

        WorkTask task = tasks.peek();
        double tx = task.pos().getX() + 0.5;
        double ty = FarmAreaHelper.hoverY(serverLevel, task);
        double tz = task.pos().getZ() + 0.5;

        flyToward(tx, ty, tz, CRUISE_SPEED);

        // Work when close enough — keep flying smoothly, don't hard-stop
        if (distanceToSqr(tx, ty, tz) < WORK_RANGE_SQ && workCooldown <= 0) {
            perform(serverLevel, farming, task);
            tasks.poll();
            workCooldown = 4;
            if (tasks.isEmpty()) {
                returning = true;
            }
            // Immediately seek next target this tick for continuous motion
            if (!tasks.isEmpty()) {
                WorkTask next = tasks.peek();
                flyToward(
                        next.pos().getX() + 0.5,
                        FarmAreaHelper.hoverY(serverLevel, next),
                        next.pos().getZ() + 0.5,
                        CRUISE_SPEED
                );
            }
        }
    }

    /**
     * Allay-like flight: accelerate toward target with drag, soft approach near goal.
     * Uses MoverType.SELF so motion integrates continuously (not teleport hops).
     */
    private void flyToward(double x, double y, double z, double maxSpeed) {
        Vec3 to = new Vec3(x - getX(), y - getY(), z - getZ());
        double dist = to.length();
        if (dist < 1.0E-4) {
            velocity = velocity.scale(0.6);
            setDeltaMovement(velocity);
            move(MoverType.SELF, velocity);
            return;
        }

        // Soft approach: slow when close so it floats in like a real Allay
        double wantSpeed = maxSpeed;
        if (dist < 2.5) {
            wantSpeed = Math.max(0.08, maxSpeed * (dist / 2.5));
        }

        Vec3 want = to.scale(wantSpeed / dist);
        velocity = velocity.add(want.subtract(velocity).scale(ACCEL)).scale(DRAG);

        double speed = velocity.length();
        if (speed > maxSpeed) {
            velocity = velocity.scale(maxSpeed / speed);
        }

        setDeltaMovement(velocity);
        move(MoverType.SELF, velocity);

        if (velocity.horizontalDistanceSqr() > 1.0E-6) {
            float yaw = (float) (Mth.atan2(velocity.z, velocity.x) * (180F / Math.PI)) - 90.0F;
            setYRot(Mth.rotLerp(0.35f, getYRot(), yaw));
            setYHeadRot(getYRot());
            float pitch = (float) (-(Mth.atan2(velocity.y, velocity.horizontalDistance()) * (180F / Math.PI)));
            setXRot(Mth.rotLerp(0.25f, getXRot(), pitch * 0.35f));
        }
    }

    private void perform(ServerLevel level, HexcoreFarmingBlockEntity farming, WorkTask task) {
        BlockPos pos = task.pos();
        if (task.type() == TaskType.TILL) {
            // Retill if still untilled / became dirt again
            FarmAreaHelper.tillOne(level, pos);
            return;
        }

        CropAttunement.CropInfo crop = farming.cropInfo().orElse(null);
        if (crop == null) {
            return;
        }

        if (task.type() == TaskType.PLANT) {
            // If soil was trampled since planning, retill then plant
            BlockPos soil = pos.below();
            if (FarmAreaHelper.canTill(level.getBlockState(soil))) {
                FarmAreaHelper.tillOne(level, soil);
            }
            if (level.getBlockState(pos).isAir()
                    && level.getBlockState(soil).is(net.minecraft.world.level.block.Blocks.FARMLAND)) {
                level.setBlock(pos, CropAttunement.youngCrop(crop), 3);
                level.playSound(null, pos, ModSounds.HARVEST.get(), SoundSource.BLOCKS, 0.18f, 1.4f);
                level.sendParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        pos.getX() + 0.5,
                        pos.getY() + 0.35,
                        pos.getZ() + 0.5,
                        2,
                        0.1,
                        0.06,
                        0.1,
                        0.0
                );
            }
        } else {
            if (CropAttunement.isMatureAttunedCrop(level.getBlockState(pos), crop)) {
                List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
                level.setBlock(pos, CropAttunement.youngCrop(crop), 3);
                for (ItemStack drop : drops) {
                    farming.depositHarvest(drop);
                }
                level.playSound(null, pos, ModSounds.HARVEST.get(), SoundSource.BLOCKS, 0.3f, 1.05f);
                level.sendParticles(
                        ParticleTypes.CRIT,
                        pos.getX() + 0.5,
                        pos.getY() + 0.45,
                        pos.getZ() + 0.5,
                        4,
                        0.12,
                        0.12,
                        0.12,
                        0.015
                );
            }
        }
    }
}
