package com.justthecraft.hexcore;

import org.slf4j.Logger;

import com.justthecraft.hexcore.registry.ModBlockEntities;
import com.justthecraft.hexcore.registry.ModBlocks;
import com.justthecraft.hexcore.registry.ModCreativeTabs;
import com.justthecraft.hexcore.registry.ModDataComponents;
import com.justthecraft.hexcore.registry.ModEntities;
import com.justthecraft.hexcore.registry.ModItems;
import com.justthecraft.hexcore.registry.ModParticles;
import com.justthecraft.hexcore.registry.ModRecipes;
import com.justthecraft.hexcore.registry.ModSounds;
import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(HexcoreMod.MOD_ID)
public class HexcoreMod {
    public static final String MOD_ID = "hexcore";
    public static final Logger LOGGER = LogUtils.getLogger();

    public HexcoreMod(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);

        ModDataComponents.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModEntities.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModSounds.register(modEventBus);
        ModParticles.register(modEventBus);
        ModRecipes.register(modEventBus);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Hexcore common setup (Minecraft 26.1.2 / NeoForge)");
    }
}
