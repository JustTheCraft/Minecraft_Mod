package com.justthecraft.hexcore.farming;

import java.util.function.Consumer;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

/**
 * Sealed 27-slot inventory. Not exposed via Capabilities.Item.BLOCK — Storage Hexcores pull via direct access.
 */
public class HexcoreInventory extends ItemStacksResourceHandler {
    private final Consumer<Void> onChanged;

    public HexcoreInventory(Consumer<Void> onChanged) {
        super(27);
        this.onChanged = onChanged;
    }

    @Override
    protected void onContentsChanged(int index, ItemStack previousContents) {
        onChanged.accept(null);
    }

    public boolean isCompletelyEmpty() {
        for (int i = 0; i < size(); i++) {
            if (!getResource(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
