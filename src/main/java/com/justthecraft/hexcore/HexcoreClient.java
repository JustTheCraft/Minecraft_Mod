package com.justthecraft.hexcore;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(value = HexcoreMod.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = HexcoreMod.MOD_ID, value = Dist.CLIENT)
public class HexcoreClient {
    public HexcoreClient(ModContainer container) {
        // Client-only bootstrap. BER / entity renderers register in later PRs.
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        HexcoreMod.LOGGER.info("Hexcore client setup");
    }
}
