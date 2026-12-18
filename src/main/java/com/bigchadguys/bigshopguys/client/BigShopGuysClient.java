package com.bigchadguys.bigshopguys.client;

import com.bigchadguys.bigshopguys.BigShopGuys;
import com.bigchadguys.bigshopguys.client.screen.ShopScreen;
import com.bigchadguys.bigshopguys.client.theme.ShopThemeColors;
import com.bigchadguys.bigshopguys.menu.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

@Mod(value = BigShopGuys.MOD_ID, dist = Dist.CLIENT)
public final class BigShopGuysClient {

    public BigShopGuysClient(IEventBus modEventBus) {
        modEventBus.addListener(this::registerScreens);
        modEventBus.addListener(this::registerReloadListeners);
    }

    private void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(ShopThemeColors.INSTANCE);
    }

    private void registerScreens(
            RegisterMenuScreensEvent event
    ) {
        event.register(
                ModMenus.SHOP.get(),
                ShopScreen::new
        );
    }
}
