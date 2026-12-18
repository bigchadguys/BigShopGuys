package com.bigchadguys.bigshopguys.shop;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;

public record ShopCategory(String id, Component title, ResourceLocation icon) {
    public static final Codec<ShopCategory> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(ShopCategory::id),
            ComponentSerialization.CODEC.fieldOf("title").forGetter(ShopCategory::title),
            ResourceLocation.CODEC.optionalFieldOf("icon", ResourceLocation.withDefaultNamespace("paper"))
                    .forGetter(ShopCategory::icon)
    ).apply(instance, ShopCategory::new));
}
