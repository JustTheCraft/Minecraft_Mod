package com.justthecraft.hexcore.item;

import java.util.function.Consumer;

import com.justthecraft.hexcore.registry.ModDataComponents;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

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

    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            TooltipDisplay display,
            Consumer<Component> consumer,
            TooltipFlag flag
    ) {
        Identifier crop = stack.get(ModDataComponents.ATTUNED_CROP.get());
        if (crop != null) {
            consumer.accept(Component.translatable("tooltip.hexcore.attuned", Component.translatable(crop.toLanguageKey("item"))));
        } else {
            consumer.accept(Component.translatable("tooltip.hexcore.unattuned"));
        }
        consumer.accept(Component.translatable("tooltip.hexcore.farming.hint"));
    }
}
