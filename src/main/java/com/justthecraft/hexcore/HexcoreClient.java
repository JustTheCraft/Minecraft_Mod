package com.justthecraft.hexcore;

import com.justthecraft.hexcore.client.BoundWorkerRenderer;
import com.justthecraft.hexcore.client.HexcoreBlockEntityRenderer;
import com.justthecraft.hexcore.registry.ModBlockEntities;
import com.justthecraft.hexcore.registry.ModEntities;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = HexcoreMod.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = HexcoreMod.MOD_ID, value = Dist.CLIENT)
public class HexcoreClient {
    public HexcoreClient(ModContainer container) {}

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        HexcoreMod.LOGGER.info("Hexcore client setup (Arcane visuals)");
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BOUND_WORKER.get(), BoundWorkerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HEXCORE_FARMING.get(), HexcoreBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HEXCORE_STORAGE.get(), HexcoreBlockEntityRenderer::new);
    }
}
