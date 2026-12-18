package com.justthecraft.hexcore;

import com.justthecraft.hexcore.item.HexcoreStorageItem;
import com.justthecraft.hexcore.registry.ModSounds;
import com.justthecraft.hexcore.storage.HexcoreStorageBlockEntity;
import com.justthecraft.hexcore.storage.StorageLinkPending;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Completes Storage Hexcore remote binding when the player is in link mode
 * and right-clicks an inventory.
 */
@EventBusSubscriber(modid = HexcoreMod.MOD_ID)
public final class HexcoreEvents {
    private HexcoreEvents() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!StorageLinkPending.hasPending(player.getUUID())) {
            return;
        }

        BlockPos clicked = event.getPos();
        Direction face = event.getFace() != null ? event.getFace() : Direction.UP;
        var handler = level.getCapability(Capabilities.Item.BLOCK, clicked, face);
        if (handler == null) {
            handler = level.getCapability(Capabilities.Item.BLOCK, clicked, null);
        }
        if (handler == null) {
            return;
        }

        BlockPos storagePos = StorageLinkPending.consume(player.getUUID(), level.dimension());
        if (storagePos == null || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(serverLevel.getBlockEntity(storagePos) instanceof HexcoreStorageBlockEntity storage)) {
            return;
        }

        storage.setBoundInventory(clicked.immutable());
        HexcoreStorageItem.pulseBindParticles(serverLevel, clicked);
        storage.pulseArcToBound(serverLevel);
        serverLevel.playSound(null, storagePos, ModSounds.TRANSFER.get(), SoundSource.BLOCKS, 0.35f, 1.35f);
        serverPlayer.sendSystemMessage(Component.translatable("message.hexcore.storage.bound"), true);

        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
