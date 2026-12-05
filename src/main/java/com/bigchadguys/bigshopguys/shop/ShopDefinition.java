package com.bigchadguys.bigshopguys.shop;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

public record ShopDefinition (
    Component title,
    ShopDisplay display,
    ShopSettings settings,
    java.util.List<ShopCategory> categories
) {
    public static final Codec<ShopDefinition> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                ComponentSerialization.CODEC
                        .fieldOf("title")
                        .forGetter(ShopDefinition::title),
                ShopDisplay.CODEC
                        .optionalFieldOf("display", ShopDisplay.DEFAULT)
                        .forGetter(ShopDefinition::display),
                ShopSettings.CODEC
                        .optionalFieldOf("settings", ShopSettings.DEFAULT)
                        .forGetter(ShopDefinition::settings),
                ShopCategory.CODEC.listOf()
                        .optionalFieldOf("categories", java.util.List.of())
                        .forGetter(ShopDefinition::categories)
            ).apply(instance, ShopDefinition::new));
}
