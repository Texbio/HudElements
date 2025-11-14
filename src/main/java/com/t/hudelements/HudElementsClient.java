package com.t.hudelements;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = HudElements.MOD_ID, dist = Dist.CLIENT)
public class HudElementsClient {

    public HudElementsClient(IEventBus modEventBus, ModContainer modContainer) {
        // Register client setup
        modEventBus.addListener(this::onClientSetup);

        // Register the config screen factory
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (mc, parent) -> new HudElementsConfigScreen(parent)
        );
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            HudElementsConfig.load();
        });
    }
}