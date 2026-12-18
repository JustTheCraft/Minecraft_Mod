package com.justthecraft.hexcore.item;

import com.justthecraft.hexcore.registry.ModDataComponents;
import com.justthecraft.hexcore.registry.ModSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.ResourceHandler;

/**
 * Storage Hexcore item — right-click an inventory to bind remote transfer,
 * then place the Hexcore anywhere (not required above the inventory).
 */
public class HexcoreStorageItem extends BlockItem {
    public HexcoreStorageItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();

        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, pos, face);
        if (handler == null) {
            // Also try null direction for blocks that expose a general handler
            handler = level.getCapability(Capabilities.Item.BLOCK, pos, null);
        }

        if (handler != null) {
            ItemStack stack = context.getItemInHand();
            stack.set(ModDataComponents.BOUND_INVENTORY.get(), pos.immutable());

            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                pulseBindParticles(serverLevel, pos);
                serverLevel.playSound(null, pos, ModSounds.TRANSFER.get(), SoundSource.BLOCKS, 0.35f, 1.4f);
                if (context.getPlayer() instanceof ServerPlayer player) {
                    player.sendSystemMessage(Component.translatable("message.hexcore.storage.bound"), true);
                }
            }
            return InteractionResult.SUCCESS;
        }

        return super.useOn(context);
    }

    public static void pulseBindParticles(ServerLevel level, BlockPos inventoryPos) {
        double x = inventoryPos.getX() + 0.5;
        double y = inventoryPos.getY() + 0.85;
        double z = inventoryPos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.ENCHANT, x, y, z, 18, 0.35, 0.35, 0.35, 0.02);
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 8, 0.25, 0.25, 0.25, 0.01);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y, z, 6, 0.2, 0.2, 0.2, 0.0);
    }
}
