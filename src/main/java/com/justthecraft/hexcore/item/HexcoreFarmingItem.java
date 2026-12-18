package com.justthecraft.hexcore.item;

import org.jspecify.annotations.Nullable;

import com.justthecraft.hexcore.registry.ModDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * Farming Hexcore item — places above water instead of replacing it.
 * Attunement is done by right-clicking a placed Hexcore with a seed (not crafting).
 */
public class HexcoreFarmingItem extends BlockItem {
    public HexcoreFarmingItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Identifier crop = stack.get(ModDataComponents.ATTUNED_CROP.get());
        if (crop != null) {
            return Component.translatable(
                    "item.hexcore.hexcore_farming.attuned",
                    Component.translatable(crop.toLanguageKey("item"))
            );
        }
        return super.getName(stack);
    }

    /**
     * Clicking a water source places the Hexcore in the air block above the water,
     * without removing or replacing the water.
     */
    @Override
    public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        BlockPos placePos = context.getClickedPos();
        FluidState fluid = context.getLevel().getFluidState(placePos);
        BlockState state = context.getLevel().getBlockState(placePos);

        boolean waterSource = fluid.is(Fluids.WATER) && fluid.isSource();
        boolean waterBlock = state.is(Blocks.WATER) || waterSource;

        if (waterBlock || waterSource) {
            BlockPos above = placePos.above();
            BlockState aboveState = context.getLevel().getBlockState(above);
            if (aboveState.canBeReplaced(context)) {
                return BlockPlaceContext.at(context, above, Direction.DOWN);
            }
            return null;
        }

        return context;
    }
}
