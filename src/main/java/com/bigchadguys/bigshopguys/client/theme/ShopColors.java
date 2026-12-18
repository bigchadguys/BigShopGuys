package com.bigchadguys.bigshopguys.client.theme;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.function.Consumer;

/** Text colors for our shop rendering only; never applied to vanilla inventory slots. */
public record ShopColors(
        int text, int mutedText, int price, int unaffordable, int itemCount,
        int buttonText, int buttonTextDisabled, int searchText, int searchHint,
        boolean textShadow, boolean itemCountShadow
) {
    public static final ShopColors DEFAULT = new ShopColors(
            0x453629, 0x786E5E, 0x405B43, 0xA64A39, 0xFFFFFF,
            0xFFF4DC, 0x786E5E, 0xFFF4DC, 0xB6AD9D, false, true);

    /** Missing or invalid fields inherit individually, so one typo cannot break the shop. */
    public static ShopColors parse(JsonElement json, ShopColors fallback, Consumer<String> warning) {
        if (!json.isJsonObject()) {
            warning.accept("Expected a JSON object; using inherited colors");
            return fallback;
        }
        JsonObject data = json.getAsJsonObject();
        return new ShopColors(
                color(data, "text", fallback.text, warning),
                color(data, "muted_text", fallback.mutedText, warning),
                color(data, "price", fallback.price, warning),
                color(data, "unaffordable", fallback.unaffordable, warning),
                color(data, "item_count", fallback.itemCount, warning),
                color(data, "button_text", fallback.buttonText, warning),
                color(data, "button_text_disabled", fallback.buttonTextDisabled, warning),
                color(data, "search_text", fallback.searchText, warning),
                color(data, "search_hint", fallback.searchHint, warning),
                flag(data, "text_shadow", fallback.textShadow, warning),
                flag(data, "item_count_shadow", fallback.itemCountShadow, warning));
    }

    private static int color(JsonObject data, String key, int fallback, Consumer<String> warning) {
        if (!data.has(key)) return fallback;
        JsonElement value = data.get(key);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            String hex = value.getAsString().trim();
            if (hex.matches("#[0-9a-fA-F]{6}")) return Integer.parseInt(hex.substring(1), 16);
        }
        warning.accept(key + " must be a quoted #RRGGBB color; using inherited value");
        return fallback;
    }

    private static boolean flag(JsonObject data, String key, boolean fallback, Consumer<String> warning) {
        if (!data.has(key)) return fallback;
        JsonElement value = data.get(key);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) return value.getAsBoolean();
        warning.accept(key + " must be true or false; using inherited value");
        return fallback;
    }
}
