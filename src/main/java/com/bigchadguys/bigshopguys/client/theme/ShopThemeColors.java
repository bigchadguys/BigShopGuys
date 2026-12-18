package com.bigchadguys.bigshopguys.client.theme;

import com.bigchadguys.bigshopguys.BigShopGuys;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.HashMap;
import java.util.Map;

/** Loads assets/<namespace>/shop_themes/<theme path>/colors.json on resource reload. */
public final class ShopThemeColors extends SimpleJsonResourceReloadListener {
    public static final ShopThemeColors INSTANCE = new ShopThemeColors();
    private static volatile Map<ResourceLocation, ShopColors> palettes = Map.of();

    private ShopThemeColors() {
        super(new GsonBuilder().create(), "shop_themes");
    }

    public static ShopColors get(ResourceLocation themeId) {
        Map<ResourceLocation, ShopColors> current = palettes;
        return current.getOrDefault(themeId, current.getOrDefault(ShopTheme.DEFAULT_ID, ShopColors.DEFAULT));
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        // JSON listener keys have the directory prefix and .json extension removed.
        ResourceLocation defaultFile = ResourceLocation.fromNamespaceAndPath(
                ShopTheme.DEFAULT_ID.getNamespace(), ShopTheme.DEFAULT_ID.getPath() + "/colors");
        ShopColors defaults = files.containsKey(defaultFile)
                ? read(defaultFile, files.get(defaultFile), ShopColors.DEFAULT) : ShopColors.DEFAULT;
        Map<ResourceLocation, ShopColors> loaded = new HashMap<>();
        loaded.put(ShopTheme.DEFAULT_ID, defaults);
        files.forEach((file, json) -> {
            if (!file.getPath().endsWith("/colors") || file.equals(defaultFile)) return;
            String path = file.getPath().substring(0, file.getPath().length() - "/colors".length());
            if (path.isEmpty()) return;
            ResourceLocation themeId = ResourceLocation.fromNamespaceAndPath(file.getNamespace(), path);
            loaded.put(themeId, read(file, json, defaults));
        });
        palettes = Map.copyOf(loaded);
    }

    private static ShopColors read(ResourceLocation file, JsonElement json, ShopColors fallback) {
        return ShopColors.parse(json, fallback,
                message -> BigShopGuys.LOGGER.warn("Shop theme colors {}: {}", file, message));
    }
}
