package com.justthecraft.hexcore.farming;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.justthecraft.hexcore.registry.ModBlockEntities;
import com.justthecraft.hexcore.registry.ModSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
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

public class HexcoreFarmingBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(3.0, 4.0, 3.0, 13.0, 14.0, 13.0);

    public HexcoreFarmingBlock(BlockBehaviour.Properties properties) {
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
        return new HexcoreFarmingBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? null
                : createTickerHelper(type, ModBlockEntities.HEXCORE_FARMING.get(), HexcoreFarmingBlockEntity::serverTick);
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
        if (level.getBlockEntity(pos) instanceof HexcoreFarmingBlockEntity be) {
            if (by != null) {
                be.setOwnerUuid(by.getUUID());
            }
            be.loadFromItem(stack);
        }
    }

    @Override
    protected InteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        if (!(level.getBlockEntity(pos) instanceof HexcoreFarmingBlockEntity be)) {
            return InteractionResult.PASS;
        }

        if (!CropAttunement.isAttunable(stack.getItem())) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        Identifier seedId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        boolean alreadySame = be.attunedCropId().filter(seedId::equals).isPresent();
        if (alreadySame) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(
                        Component.translatable(
                                "message.hexcore.farming.status_attuned",
                                Component.translatable(seedId.toLanguageKey("item"))
                        ),
                        true
                );
            }
            return InteractionResult.SUCCESS;
        }

        boolean wasAttuned = be.attunedCropId().isPresent();
        if (level instanceof ServerLevel serverLevel) {
            // New seed: clear old harvestables into farmer inv, then lock new crop
            be.reattune(serverLevel, seedId);
            serverLevel.playSound(null, pos, ModSounds.AMBIENT.get(), SoundSource.BLOCKS, 0.35f, wasAttuned ? 1.15f : 1.3f);
            serverLevel.sendParticles(
                    ParticleTypes.ENCHANT,
                    pos.getX() + 0.5,
                    pos.getY() + 0.85,
                    pos.getZ() + 0.5,
                    12,
                    0.25,
                    0.2,
                    0.25,
                    0.015
            );
            serverLevel.sendParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5,
                    pos.getY() + 0.9,
                    pos.getZ() + 0.5,
                    5,
                    0.2,
                    0.15,
                    0.2,
                    0.0
            );
        } else {
            be.setAttunedCrop(seedId);
            be.resetTillState();
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(
                    Component.translatable(
                            wasAttuned ? "message.hexcore.farming.reattuned" : "message.hexcore.farming.attuned_on",
                            Component.translatable(seedId.toLanguageKey("item"))
                    ),
                    true
            );
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof HexcoreFarmingBlockEntity be) {
            if (be.attunedCropId().isPresent()) {
                serverPlayer.sendSystemMessage(
                        Component.translatable("message.hexcore.farming.status_attuned", be.attunedCropId().get().toString()),
                        true
                );
            } else {
                serverPlayer.sendSystemMessage(Component.translatable("message.hexcore.farming.status_unattuned"), true);
            }
            serverPlayer.sendSystemMessage(Component.translatable("message.hexcore.farming.sealed"), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof HexcoreFarmingBlockEntity farming) {
            return List.of(farming.createItemStack());
        }
        return List.of(new ItemStack(this));
    }
}
