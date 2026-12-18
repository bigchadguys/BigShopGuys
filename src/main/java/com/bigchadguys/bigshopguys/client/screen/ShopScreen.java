package com.bigchadguys.bigshopguys.client.screen;

import com.bigchadguys.bigshopguys.client.theme.ShopTheme;
import com.bigchadguys.bigshopguys.client.theme.ShopColors;
import com.bigchadguys.bigshopguys.shop.ShopLayout;
import com.bigchadguys.bigshopguys.shop.ShopLayout.Bounds;
import com.bigchadguys.bigshopguys.shop.ShopLayout.Canvas;
import com.bigchadguys.bigshopguys.shop.ShopLayout.Shop;
import com.bigchadguys.bigshopguys.shop.ShopLayout.Tile;
import com.bigchadguys.bigshopguys.shop.ShopLayout.Catalog;
import com.bigchadguys.bigshopguys.shop.ShopLayout.Search;
import com.bigchadguys.bigshopguys.shop.ShopLayout.Purchase;
import com.bigchadguys.bigshopguys.shop.ShopLayout.Scrollbar;
import com.bigchadguys.bigshopguys.menu.ShopMenu;
import com.bigchadguys.bigshopguys.network.BuyTradePayload;
import com.bigchadguys.bigshopguys.shop.ShopRegistries;
import com.bigchadguys.bigshopguys.shop.recipe.ModShopRecipes;
import com.bigchadguys.bigshopguys.shop.recipe.ShopTradeRecipe;
import com.bigchadguys.bigshopguys.shop.transaction.ShopPaymentPlan;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;

public class ShopScreen extends AbstractContainerScreen<ShopMenu> {

    // Preserve the existing inventory label and vanilla inventory item rendering.
    private static final int INVENTORY_LABEL_COLOR = 0x3F3F3F;
    private static final int TILE_HOVER_BORDER_COLOR = 0xFF453629;
    private static final int SCROLLBAR_SQUASH_PIXELS = 5;
    private static final long SCROLLBAR_SQUASH_DURATION_MS = 200;
    private static final long SCROLLBAR_MOVE_DURATION_MS = 150;

    private int artLeft;
    private int artTop;

    private ResourceLocation selectedTradeId;
    private int scrollOffset = 0;
    private long scrollbarSquashEndsAt;
    private float scrollbarStartRow;
    private long scrollbarMoveEndsAt;
    private int catalogScrollPixels;
    private int hoveredBuyRow = -1;
    private EditBox searchBox;
    private ShopColors appliedSearchColors;
    private String searchQuery = "";
    @Override
    protected void init() {
        super.init();
        artLeft = Canvas.artLeft(width);
        artTop = Canvas.artTop(height);
        leftPos = artLeft + Canvas.CONTENT_OFFSET_X;
        topPos = artTop + Canvas.CONTENT_OFFSET_Y;
        searchBox = new EditBox(font, leftPos + Search.X, topPos + Search.Y, Search.WIDTH, Search.HEIGHT,
                Component.translatable("gui.bigshopguys.search"));
        // init also runs after resizing; the replacement widget needs the palette again.
        appliedSearchColors = null;
        searchBox.setMaxLength(128);
        searchBox.setHint(Component.translatable("gui.bigshopguys.search"));
        searchBox.setValue(searchQuery);
        searchBox.setResponder(value -> {
            searchQuery = value;
            resetTradeScroll();
        });
        addRenderableWidget(searchBox);
        applySearchColors(getTheme().colors());
    }

    private void applySearchColors(ShopColors colors) {
        if (searchBox == null || appliedSearchColors == colors) return;
        searchBox.setTextColor(colors.searchText());
        searchBox.setTextColorUneditable(colors.mutedText());
        searchBox.setTextShadow(colors.textShadow());
        searchBox.setHint(Component.translatable("gui.bigshopguys.search")
                .withStyle(style -> style.withColor(colors.searchHint())));
        appliedSearchColors = colors;
    }

    private void resetTradeScroll() {
        scrollOffset = 0;
        scrollbarSquashEndsAt = 0;
        scrollbarMoveEndsAt = 0;
        catalogScrollPixels = 0;
        hoveredBuyRow = -1;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Let typing (including the inventory key) reach the search field.
        if (searchBox != null && searchBox.isFocused() && keyCode != 256) {
            searchBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public ShopScreen(ShopMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);

        this.imageWidth = Canvas.CONTENT_WIDTH;
        this.imageHeight = Canvas.CONTENT_HEIGHT;
    }

    @Override
    protected void renderBg(
            @NotNull GuiGraphics graphics,
            float partialTick,
            int mouseX,
            int mouseY) {
        ShopTheme theme = getTheme();
        graphics.blitSprite(
                theme.background(),
                artLeft,
                artTop,
                Canvas.ART_WIDTH,
                Canvas.ART_HEIGHT
        );
        // Wide shop above, native-size inventory centered below: the centered T.
        panel(graphics, leftPos + Shop.X, topPos + Shop.Y, Shop.WIDTH, Shop.HEIGHT, 0xFF755239, 0xFFE5D4B2);
        graphics.blitSprite(theme.essentials(), ShopLayout.Inventory.TEXTURE_WIDTH, ShopLayout.Inventory.TEXTURE_HEIGHT,
                ShopLayout.Inventory.TEXTURE_CROP_X, ShopLayout.Inventory.TEXTURE_CROP_Y,
                leftPos + ShopLayout.Inventory.X, topPos + ShopLayout.Inventory.Y,
                ShopLayout.Inventory.WIDTH, ShopLayout.Inventory.HEIGHT);
    }

    private List<RecipeHolder<ShopTradeRecipe>> getTrades() {
        assert minecraft != null;
        if (minecraft.level == null) {
            return List.of();
        }

        String query = searchQuery.strip().toLowerCase(Locale.ROOT);
        var trades = minecraft.level
                .getRecipeManager()
                .getAllRecipesFor(
                        ModShopRecipes.SHOP_TRADE_RECIPE_TYPE.get()
                )
                .stream()
                .filter(holder ->
                        holder.value()
                                .shop()
                                .equals(menu.getShopId())
                )
                .filter(holder -> query.isEmpty()
                        || holder.value().result().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
                        || BuiltInRegistries.ITEM.getKey(holder.value().result().getItem()).toString()
                                .toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.<RecipeHolder<ShopTradeRecipe>>comparingInt(holder -> holder.value().sortOrder())
                        .thenComparing(holder -> holder.id().toString()))
                .toList();
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScrollRow(trades.size())));
        return trades;
    }

    private static int maxScrollRow(int count) {
        return Math.max(0, (count + Catalog.COLUMNS - 1) / Catalog.COLUMNS - Catalog.ROWS);
    }

    private RecipeHolder<ShopTradeRecipe> selectedTrade(List<RecipeHolder<ShopTradeRecipe>> trades) {
        var selected = trades.stream().filter(t -> t.id().equals(selectedTradeId)).findFirst().orElse(null);
        if (selected == null && !trades.isEmpty()) {
            selected = trades.get(0);
            selectedTradeId = selected.id();
        }
        return selected;
    }

    private static void panel(GuiGraphics g, int x, int y, int w, int h, int border, int fill) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    private void scaledItem(GuiGraphics g, ItemStack item, int x, int y, int size) {
        scaledItem(g, item, x, y, size, false);
    }

    private void scaledItem(GuiGraphics g, ItemStack item, int x, int y, int size, boolean showCount) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 16.0F, size / 16.0F, 1.0F);
        g.renderItem(item, 0, 0);
        if (showCount) {
            // Keep durability/cooldown/addon decorations, suppress only vanilla's white count.
            g.renderItemDecorations(font, item, 0, 0, item.getCount() == 1 ? null : "");
            if (!item.isEmpty() && item.getCount() != 1) {
                ShopColors colors = getTheme().colors();
                String count = Integer.toString(item.getCount());
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.drawString(font, count, 17 - font.width(count), 9,
                        colors.itemCount(), colors.itemCountShadow());
                g.pose().popPose();
            }
        }
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        int mx = mouseX - leftPos, my = mouseY - topPos;
        ShopColors colors = getTheme().colors();
        g.drawString(font, title, Shop.X + Shop.TITLE_X, Shop.Y + Shop.TITLE_Y, colors.text(), colors.textShadow());
        var trades = getTrades();
        var selected = selectedTrade(trades);
        long now = Util.getMillis();
        float visualRow = Math.min(maxScrollRow(trades.size()), scrollbarVisualRow(scrollOffset, now));
        catalogScrollPixels = Math.round(visualRow * Tile.STEP_Y);
        int firstTrade = catalogScrollPixels / Tile.STEP_Y * Catalog.COLUMNS;
        int endTrade = Math.min(trades.size(), firstTrade + Catalog.VISIBLE_TILES + Catalog.COLUMNS);
        int hoveredTrade = catalogTradeAt(mx, my, trades.size());
        g.enableScissor(leftPos + Catalog.X - 1, topPos + Catalog.Y - 1,
                leftPos + Catalog.X + Catalog.WIDTH, topPos + Catalog.Y + Catalog.HEIGHT);
        for (int index = firstTrade; index < endTrade; index++) {
            Bounds tile = scrolledTileBounds(index);
            int x = tile.x(), y = tile.y();
            boolean hovered = index == hoveredTrade;
            var holder = trades.get(index);
            panel(g, x, y, Tile.WIDTH, Tile.HEIGHT, holder.id().equals(selectedTradeId) ? 0xFF55755B : 0xFFAF9879,
                    hovered ? 0xFFFFF5D9 : 0xFFF0E6CE);
            if (hovered) {
                g.renderOutline(x - 1, y - 1, tile.width() + 2, tile.height() + 2, TILE_HOVER_BORDER_COLOR);
            }
            scaledItem(g, holder.value().result(), x + Tile.PRODUCT_X, y + Tile.PRODUCT_Y, Tile.PRODUCT_SIZE, true);
            var costs = holder.value().costs();
            if (costs.size() == 1) {
                var stacks = costs.get(0).ingredient().getItems();
                if (stacks.length > 0) scaledItem(g, stacks[0], x + Tile.COST_X, y + Tile.COST_Y, Tile.COST_ICON_SIZE);
                g.drawString(font, Integer.toString(costs.get(0).count()), x + Tile.COST_TEXT_X, y + Tile.COST_Y,
                        canClientAfford(holder.value()) ? colors.price() : colors.unaffordable(), colors.textShadow());
            } else {
                g.drawString(font, "...", x + Tile.MULTI_COST_X, y + Tile.COST_Y, colors.mutedText(), colors.textShadow());
            }
        }
        g.disableScissor();
        if (trades.isEmpty()) {
            var lines = font.split(Component.translatable("gui.bigshopguys.no_trades"), Catalog.EMPTY_TEXT_WIDTH);
            for (int line = 0; line < lines.size(); line++) {
                g.drawString(font, lines.get(line), Catalog.X + Catalog.EMPTY_TEXT_X,
                        Catalog.Y + Catalog.EMPTY_TEXT_Y + line * font.lineHeight, colors.mutedText(), colors.textShadow());
            }
        }
        renderScrollbar(g, trades, visualRow, now);
        panel(g, Purchase.X, Purchase.Y, Purchase.WIDTH, Purchase.HEIGHT, 0xFFAF9879, 0xFFF0E6CE);
        if (selected != null) {
            var trade = selected.value();
            var nameLines = font.split(trade.result().getHoverName(), Purchase.TITLE_WIDTH);
            for (int line = 0; line < Math.min(Purchase.TITLE_MAX_LINES, nameLines.size()); line++) {
                g.drawString(font, nameLines.get(line), Purchase.X + Purchase.TITLE_X,
                        Purchase.Y + Purchase.TITLE_Y + line * font.lineHeight, colors.text(), colors.textShadow());
            }
            Bounds preview = Purchase.productBounds();
            scaledItem(g, trade.result(), preview.x(), preview.y(), preview.width());
            String quantity = "x" + trade.result().getCount();
            g.drawString(font, quantity, Purchase.X + (Purchase.WIDTH - font.width(quantity)) / 2,
                    Purchase.Y + Purchase.QUANTITY_Y, colors.text(), colors.textShadow());
            Component costLabel = Component.translatable("gui.bigshopguys.cost");
            if (trade.costs().size() > Purchase.VISIBLE_COSTS) costLabel = costLabel.copy().append(" +");
            g.drawString(font, costLabel,
                    Purchase.X + Purchase.COST_LABEL_X, Purchase.Y + Purchase.COST_LABEL_Y, colors.mutedText(), colors.textShadow());
            for (int i = 0; i < Math.min(Purchase.VISIBLE_COSTS, trade.costs().size()); i++) {
                var cost = trade.costs().get(i);
                var stacks = cost.ingredient().getItems();
                int cx = Purchase.costX(i), cy = Purchase.costY(i);
                if (stacks.length > 0) scaledItem(g, stacks[0], cx, cy, Purchase.COST_ICON_SIZE);
                g.drawString(font, Integer.toString(cost.count()), cx + Purchase.COST_ICON_SIZE + Purchase.COST_TEXT_GAP,
                        cy, colors.price(), colors.textShadow());
            }
            renderBuyButton(g, mx, my, canClientAfford(trade));
        }
        g.drawString(font, playerInventoryTitle, ShopLayout.Inventory.X + ShopLayout.Inventory.TITLE_X,
                ShopLayout.Inventory.Y + ShopLayout.Inventory.TITLE_Y, INVENTORY_LABEL_COLOR, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX - leftPos, my = (int) mouseY - topPos;
        if (button == 0) {
            var trades = getTrades();
            int tradeIndex = catalogTradeAt(mx, my, trades.size());
            if (tradeIndex >= 0) {
                selectedTradeId = trades.get(tradeIndex).id();
                playThemeSound(getTheme().clickSound(), 0.5F, 1.0F);
                return true;
            }
            if (Purchase.buyBounds().contains(mx, my)) {
                var selected = selectedTrade(trades);
                if (selected != null && canClientAfford(selected.value())) {
                    PacketDistributor.sendToServer(new BuyTradePayload(menu.getShopPos(), selected.id(), hasShiftDown()));
                    playThemeSound(getTheme().clickSound(), 0.8F, 1.0F);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        // Both arms of the T are interactive, including the purchase card.
        return !Shop.bounds().contains(mouseX - leftPos, mouseY - topPos)
                && !ShopLayout.Inventory.bounds().contains(mouseX - leftPos, mouseY - topPos);
    }
    private void renderBuyButton(GuiGraphics graphics, int mouseX, int mouseY, boolean canAfford) {
        Bounds button = Purchase.buyBounds();
        int x = button.x(), y = button.y();
        ShopTheme theme = getTheme();
        ShopColors colors = theme.colors();
        boolean hovered = button.contains(mouseX, mouseY);

        ResourceLocation buttonSprite;
        if (!canAfford) {
            buttonSprite = theme.buyButtonDisabled();
        }
        else if (hovered) {
            buttonSprite = theme.buyButtonHovered();
        }
        else {
            buttonSprite = theme.buyButton();
        }

        graphics.blitSprite(
                buttonSprite,
                x,
                y,
                Purchase.BUY_WIDTH,
                Purchase.BUY_HEIGHT
        );

        int textColor =
                canAfford ? colors.buttonText() : colors.buttonTextDisabled();

        String text = "BUY";

        int textX =
                x + (Purchase.BUY_WIDTH
                        - this.font.width(text)) / 2;

        graphics.drawString(
                this.font,
                text,
                textX,
                y + Purchase.BUY_TEXT_Y,
                textColor,
                colors.textShadow()
        );
    }

    private void renderBuyButtonTooltips(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        var selected = selectedTrade(getTrades());
        if (selected != null && Purchase.buyBounds().contains(mouseX - leftPos, mouseY - topPos)
                && !canClientAfford(selected.value())) {
            g.renderTooltip(font, Component.translatable("gui.bigshopguys.cannot_afford"), mouseX, mouseY);
        }
    }

    private void updateBuyButtonHoverSound(int mouseX, int mouseY) {
        int hover = selectedTrade(getTrades()) != null
                && Purchase.buyBounds().contains(mouseX - leftPos, mouseY - topPos) ? 0 : -1;
        if (hover == 0 && hoveredBuyRow != 0) playThemeSound(getTheme().hoverSound(), 0.35F, 1.0F);
        hoveredBuyRow = hover;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!Catalog.wheelBounds().contains(mouseX - leftPos, mouseY - topPos)) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        var trades = getTrades();
        int old = scrollOffset;
        int direction = scrollY < 0 ? 1 : scrollY > 0 ? -1 : 0;
        scrollOffset = Math.max(0, Math.min(maxScrollRow(trades.size()), scrollOffset + direction));
        if (old != scrollOffset) {
            long now = Util.getMillis();
            scrollbarStartRow = scrollbarVisualRow(old, now);
            scrollbarMoveEndsAt = now + SCROLLBAR_MOVE_DURATION_MS;
            scrollbarSquashEndsAt = now + SCROLLBAR_SQUASH_DURATION_MS;
            playThemeSound(getTheme().scrollSound(), 0.5F, 1.0F);
        }
        return true;
    }

    private float scrollbarVisualRow(int targetRow, long now) {
        float remaining = Math.max(0L, scrollbarMoveEndsAt - now) / (float) SCROLLBAR_MOVE_DURATION_MS;
        return targetRow + (scrollbarStartRow - targetRow) * remaining * remaining;
    }

    private void renderScrollbar(GuiGraphics graphics, List<RecipeHolder<ShopTradeRecipe>> trades,
                                 float visualRow, long now) {
        // Visibility follows the search results.
        if (trades.size() <= Catalog.VISIBLE_TILES) {
            return;
        }
        ShopTheme theme = getTheme();

        graphics.blitSprite(
                theme.scrollbarTrack(),
                Scrollbar.X,
                Scrollbar.Y,
                Scrollbar.WIDTH,
                Scrollbar.HEIGHT
        );

        int maxScrollOffset = maxScrollRow(trades.size());
        int travel = Scrollbar.HEIGHT - Scrollbar.THUMB_HEIGHT;
        int thumbY = Scrollbar.Y;
        if (maxScrollOffset > 0) {
            thumbY += Math.round(visualRow * travel / maxScrollOffset);
        }

        float squashRemaining = Math.max(0L, scrollbarSquashEndsAt - now)
                / (float) SCROLLBAR_SQUASH_DURATION_MS;
        int squash = Math.round(SCROLLBAR_SQUASH_PIXELS * squashRemaining * squashRemaining);
        graphics.blitSprite(
                theme.scrollbarThumb(),
                Scrollbar.X,
                thumbY + squash / 2,
                Scrollbar.WIDTH,
                Scrollbar.THUMB_HEIGHT - squash
        );
    }

    private Bounds scrolledTileBounds(int index) {
        Bounds tile = Catalog.tileBounds(index);
        return new Bounds(tile.x(), tile.y() - catalogScrollPixels, tile.width(), tile.height());
    }

    private int catalogTradeAt(int x, int y, int tradeCount) {
        if (!Catalog.bounds().contains(x, y)) return -1;
        int column = (x - Catalog.X) / Tile.STEP_X;
        int row = (y - Catalog.Y + catalogScrollPixels) / Tile.STEP_Y;
        int index = row * Catalog.COLUMNS + column;
        return index < tradeCount && scrolledTileBounds(index).contains(x, y) ? index : -1;
    }

    private void renderTradeTooltips(GuiGraphics g, int mouseX, int mouseY) {
        int mx = mouseX - leftPos, my = mouseY - topPos;
        var trades = getTrades();
        int tradeIndex = catalogTradeAt(mx, my, trades.size());
        if (tradeIndex >= 0) {
            g.renderTooltip(font, trades.get(tradeIndex).value().result(), mouseX, mouseY);
            return;
        }
        var selected = selectedTrade(trades);
        if (selected == null) return;
        var trade = selected.value();
        if (Purchase.productBounds().contains(mx, my) || Purchase.titleBounds().contains(mx, my)) {
            g.renderTooltip(font, trade.result(), mouseX, mouseY);
        } else if (Purchase.costHoverBounds().contains(mx, my)) {
            var lines = new ArrayList<Component>();
            for (var cost : trade.costs()) {
                var stacks = cost.ingredient().getItems();
                lines.add(Component.literal(cost.count() + " x ")
                        .append(stacks.length == 0 ? Component.literal("?") : stacks[0].getHoverName()));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }
    private boolean canClientAfford(ShopTradeRecipe trade) {
        assert minecraft != null;
        if (minecraft.player == null) {
            return false;
        }

        return ShopPaymentPlan
                .create(
                        minecraft.player.getInventory(),
                        trade
                )
                .isPresent();
    }

    private void playThemeSound(ResourceLocation soundId, float volume, float pitch) {
        if (minecraft == null) {
            return;
        }

        SoundEvent soundEvent =
                SoundEvent.createVariableRangeEvent(
                        soundId
                );

        minecraft.getSoundManager().play(
                SimpleSoundInstance.forUI(
                        soundEvent,
                        pitch,
                        volume
                )
        );
    }

    private void renderDebugLayout(GuiGraphics g, int mouseX, int mouseY) {
        if (!ShopLayout.DEBUG_LAYOUT) return;
        drawDebugBox(g, artLeft, artTop, Canvas.ART_WIDTH, Canvas.ART_HEIGHT, 0xFFFF00FF);
        drawDebugBox(g, leftPos + Shop.X, topPos + Shop.Y, Shop.WIDTH, Shop.HEIGHT, 0xFFFF0000);
        drawDebugBox(g, leftPos + ShopLayout.Inventory.X, topPos + ShopLayout.Inventory.Y,
                ShopLayout.Inventory.WIDTH, ShopLayout.Inventory.HEIGHT, 0xFFFF0000);
        drawDebugBox(g, leftPos + Purchase.X, topPos + Purchase.Y, Purchase.WIDTH, Purchase.HEIGHT, 0xFFFFFF00);
        drawDebugBox(g, leftPos + Catalog.X, topPos + Catalog.Y,
                Catalog.WIDTH, Catalog.HEIGHT, 0xFF00FFFF);
    }
    private void drawDebugBox(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(
                x,
                y,
                x + width,
                y + 1,
                color
        );

        graphics.fill(
                x,
                y + height - 1,
                x + width,
                y + height,
                color
        );

        graphics.fill(
                x,
                y,
                x + 1,
                y + height,
                color
        );

        graphics.fill(
                x + width - 1,
                y,
                x + width,
                y + height,
                color
        );
    }

    private ShopTheme getTheme(){
        if (minecraft == null || minecraft.level == null){
            return ShopTheme.defaultTheme();
        }

        var shopRegistry =
                minecraft.level.registryAccess().registryOrThrow(ShopRegistries.SHOP_DEFINITION_REGISTRY_KEY);

        var definition =
                shopRegistry.get(menu.getShopId());

        if  (definition == null){
            return ShopTheme.defaultTheme();
        }

        var themeId =
                definition.display().theme().orElse(ShopTheme.DEFAULT_ID);

        return ShopTheme.fromId(themeId);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Detect the new palette object after F3+T, even while this shop stays open.
        applySearchColors(getTheme().colors());
        super.render(graphics, mouseX, mouseY, partialTick);
        updateBuyButtonHoverSound(mouseX, mouseY);
        renderTradeTooltips(graphics, mouseX, mouseY);
        renderBuyButtonTooltips(graphics, mouseX, mouseY);
        renderDebugLayout(graphics, mouseX, mouseY);
    }
}
