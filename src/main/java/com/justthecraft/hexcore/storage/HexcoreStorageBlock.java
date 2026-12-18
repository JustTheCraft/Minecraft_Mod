package com.justthecraft.hexcore.storage;

import org.jspecify.annotations.Nullable;

import com.justthecraft.hexcore.item.HexcoreStorageItem;
import com.justthecraft.hexcore.registry.ModBlockEntities;
import com.justthecraft.hexcore.registry.ModSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public class HexcoreStorageBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(3.0, 4.0, 3.0, 13.0, 14.0, 13.0);

    public HexcoreStorageBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HexcoreStorageBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? null
                : createTickerHelper(type, ModBlockEntities.HEXCORE_STORAGE.get(), HexcoreStorageBlockEntity::serverTick);
    }

    @SuppressWarnings("unchecked")
    private static <E extends BlockEntity, A extends BlockEntity> @Nullable BlockEntityTicker<A> createTickerHelper(
            BlockEntityType<A> type,
            BlockEntityType<E> expected,
            BlockEntityTicker<? super E> ticker
    ) {
        return expected == type ? (BlockEntityTicker<A>) ticker : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level.getBlockEntity(pos) instanceof HexcoreStorageBlockEntity be) {
            if (by != null) {
                be.setOwnerUuid(by.getUUID());
            }
            be.loadFromItem(stack);
            if (be.boundInventory().isPresent() && level instanceof ServerLevel serverLevel) {
                HexcoreStorageItem.pulseBindParticles(serverLevel, be.boundInventory().get());
                be.pulseArcToBound(serverLevel);
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof HexcoreStorageBlockEntity be) {
            if (player.isShiftKeyDown()) {
                // Enter linking mode — next inventory right-click binds
                StorageLinkPending.begin(player.getUUID(), level.dimension(), pos);
                serverPlayer.sendSystemMessage(Component.translatable("message.hexcore.storage.link_mode"), true);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.playSound(null, pos, ModSounds.AMBIENT.get(), SoundSource.BLOCKS, 0.25f, 1.4f);
                }
                return InteractionResult.SUCCESS;
            }

            if (be.isOperational()) {
                serverPlayer.sendSystemMessage(Component.translatable("message.hexcore.storage.online"), true);
            } else if (be.boundInventory().isEmpty()) {
                serverPlayer.sendSystemMessage(Component.translatable("message.hexcore.storage.unbound"), true);
            } else {
                serverPlayer.sendSystemMessage(Component.translatable("message.hexcore.storage.offline"), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof HexcoreStorageBlockEntity storage) {
            return List.of(storage.createItemStack());
        }
        return List.of(new ItemStack(this));
    }
}
