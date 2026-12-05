package com.bigchadguys.bigshopguys.client.screen;

import com.bigchadguys.bigshopguys.client.theme.ShopTheme;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.registries.BuiltInRegistries;
import com.bigchadguys.bigshopguys.shop.ShopCategory;

public class ShopScreen extends AbstractContainerScreen<ShopMenu> {

    private static final int TEXT_COLOR = 0x3F3F3F;

    private static final int ART_WIDTH = 320;
    private static final int ART_HEIGHT = 256;
    private int artLeft;
    private int artTop;

    private static final int ESSENTIALS_WIDTH = 176;
    private static final int ESSENTIALS_HEIGHT = 242;

    private static final int CONTENT_OFFSET_X = 72;
    private static final int CONTENT_OFFSET_Y = 8;

    private static final int STORE_TITLE_Y = 8;

    private static final int VISIBLE_TRADE_ROWS = 4;
    private static final int TRADE_ROW_HEIGHT = 20;
    private static final int TRADE_ROW_GAP = 1;
    private static final int TRADE_ROW_STRIDE = TRADE_ROW_HEIGHT + TRADE_ROW_GAP;
    private static final int TRADE_START_Y = 62;
    private static final int CATEGORY_Y = 20;
    private static final int SEARCH_Y = 41;
    private static final int TRADE_ITEM_ADVANCE = 20;

    private static final int BUY_BUTTON_X = 128;
    private static final int BUY_BUTTON_WIDTH = 32;
    private static final int BUY_BUTTON_HEIGHT = 16;

    private static final int INVENTORY_TITLE_Y = 150;

    private static final int SCROLLBAR_X = 162;
    private static final int SCROLLBAR_Y = TRADE_START_Y;
    private static final int SCROLLBAR_WIDTH = 6;
    private static final int SCROLLBAR_HEIGHT = VISIBLE_TRADE_ROWS * TRADE_ROW_STRIDE - TRADE_ROW_GAP;
    private static final int SCROLLBAR_THUMB_HEIGHT = 16;

    private static final boolean DEBUG_LAYOUT = false;

    private int scrollOffset = 0;
    private int hoveredBuyRow = -1;
    private EditBox searchBox;
    private String searchQuery = "";
    private String selectedCategory = "";
    private int categoryPage = 0;
    private Button previousCategoryPage;
    private Button nextCategoryPage;
    private final List<Button> categoryButtons = new ArrayList<>();
    private static final int TABS_PER_PAGE = 3;

    @Override
    protected void init() {
        super.init();
        artLeft = (width - ART_WIDTH) / 2;
        artTop = (height - ART_HEIGHT) / 2;
        leftPos = artLeft + CONTENT_OFFSET_X;
        topPos = artTop + CONTENT_OFFSET_Y;
        searchBox = new EditBox(font, leftPos + 8, topPos + SEARCH_Y, 160, 18,
                Component.translatable("gui.bigshopguys.search"));
        searchBox.setMaxLength(128);
        searchBox.setHint(Component.translatable("gui.bigshopguys.search"));
        searchBox.setValue(searchQuery);
        searchBox.setResponder(value -> {
            searchQuery = value;
            resetTradeScroll();
        });
        addRenderableWidget(searchBox);
        categoryButtons.clear();
        for (int i = 0; i < TABS_PER_PAGE; i++) {
            final int slot = i;
            categoryButtons.add(addRenderableWidget(Button.builder(Component.empty(), button -> {
                var categories = getCategories();
                int index = categoryPage * TABS_PER_PAGE + slot;
                if (index < categories.size()) {
                    selectedCategory = categories.get(index).id();
                    resetTradeScroll();
                    refreshCategoryButtons();
                }
            }).bounds(leftPos + 8 + i * 44, topPos + CATEGORY_Y, 43, 18).build()));
        }
        previousCategoryPage = addRenderableWidget(Button.builder(Component.literal("<"), button -> {
            categoryPage = Math.max(0, categoryPage - 1);
            refreshCategoryButtons();
        }).bounds(leftPos + 140, topPos + CATEGORY_Y, 14, 18).build());
        nextCategoryPage = addRenderableWidget(Button.builder(Component.literal(">"), button -> {
            categoryPage = Math.min((getCategories().size() - 1) / TABS_PER_PAGE, categoryPage + 1);
            refreshCategoryButtons();
        }).bounds(leftPos + 154, topPos + CATEGORY_Y, 14, 18).build());
        refreshCategoryButtons();
    }

    private void resetTradeScroll() {
        scrollOffset = 0;
        hoveredBuyRow = -1;
    }

    private List<ShopCategory> getCategories() {
        var categories = new ArrayList<ShopCategory>();
        categories.add(new ShopCategory("", Component.translatable("gui.bigshopguys.all")));
        if (minecraft != null && minecraft.level != null) {
            var definition = minecraft.level.registryAccess()
                    .registryOrThrow(ShopRegistries.SHOP_DEFINITION_REGISTRY_KEY).get(menu.getShopId());
            if (definition != null) {
                for (var category : definition.categories()) {
                    if (!category.id().isBlank() && categories.stream().noneMatch(c -> c.id().equals(category.id()))) {
                        categories.add(category);
                    }
                }
            }
        }
        return categories;
    }

    private void refreshCategoryButtons() {
        var categories = getCategories();
        categoryPage = Math.min(categoryPage, (categories.size() - 1) / TABS_PER_PAGE);
        boolean hasMultiplePages = categories.size() > TABS_PER_PAGE;
        previousCategoryPage.visible = hasMultiplePages;
        nextCategoryPage.visible = hasMultiplePages;
        previousCategoryPage.active = hasMultiplePages && categoryPage > 0;
        nextCategoryPage.active = hasMultiplePages
                && categoryPage < (categories.size() - 1) / TABS_PER_PAGE;
        for (int i = 0; i < categoryButtons.size(); i++) {
            int index = categoryPage * TABS_PER_PAGE + i;
            Button button = categoryButtons.get(i);
            button.visible = index < categories.size();
            if (button.visible) {
                var category = categories.get(index);
                button.setMessage(Component.literal(font.plainSubstrByWidth(category.title().getString(), 35)));
                button.setTooltip(Tooltip.create(category.title()));
                button.active = !category.id().equals(selectedCategory);
            }
        }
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

        this.imageWidth = ESSENTIALS_WIDTH;
        this.imageHeight = ESSENTIALS_HEIGHT;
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
                ART_WIDTH,
                ART_HEIGHT
        );
        graphics.blitSprite(
                theme.essentials(),
                leftPos,
                topPos,
                imageWidth,
                imageHeight
        );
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
                .filter(holder -> selectedCategory.isEmpty() || selectedCategory.equals(holder.value().category()))
                .filter(holder -> query.isEmpty()
                        || holder.value().result().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
                        || BuiltInRegistries.ITEM.getKey(holder.value().result().getItem()).toString()
                                .toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.<RecipeHolder<ShopTradeRecipe>>comparingInt(holder -> holder.value().sortOrder())
                        .thenComparing(holder -> holder.id().toString()))
                .toList();
        scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, trades.size() - VISIBLE_TRADE_ROWS)));
        return trades;
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        int localMouseX =
                mouseX - this.leftPos;
        int localMouseY =
                mouseY - this.topPos;

        // Shop title
        graphics.drawString(
                this.font,
                this.title,
                8,
                STORE_TITLE_Y,
                TEXT_COLOR,
                false
        );

        // Shop ID
        /* graphics.drawString(
                this.font,
                "Shop ID: " + this.menu.getShopId(),
                8,
                28,
                TEXT_COLOR,
                false
        ); */

        // Get all trades belonging to this shop
        var trades = getTrades();

        if (trades.isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable("gui.bigshopguys.no_trades"),
                    12, TRADE_START_Y + 6, 144, TEXT_COLOR);
        }

        // Scroll Bar
        renderScrollbar(
                graphics,
                trades
        );

        // Trade count
        /* graphics.drawString(
                this.font,
                "Trades available: " + trades.size(),
                8,
                46,
                TEXT_COLOR,
                false
        ); */

        int endIndex = Math.min(
                scrollOffset + VISIBLE_TRADE_ROWS,
                trades.size()
        );

        // Trade rows
        for (int i = scrollOffset; i < endIndex; i++) {

            int visibleRow = i - scrollOffset;

            renderTradeRow(
                    graphics,
                    trades.get(i).value(),
                    12,
                    TRADE_START_Y
                            + (visibleRow * TRADE_ROW_STRIDE)
            );

            var trade = trades.get(i).value();
            boolean canAfford = canClientAfford(trade);

            renderBuyButton(
                    graphics,
                    BUY_BUTTON_X,
                    TRADE_START_Y + (visibleRow * TRADE_ROW_STRIDE),
                    localMouseX,
                    localMouseY,
                    canAfford
            );
        }

        graphics.drawString(
                this.font,
                this.playerInventoryTitle,
                8,
                INVENTORY_TITLE_Y,
                TEXT_COLOR,
                false
        );
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            var trades = getTrades();

            int localMouseX =
                    (int) mouseX - this.leftPos;

            int localMouseY =
                    (int) mouseY - this.topPos;

            int endIndex = Math.min(
                    scrollOffset + VISIBLE_TRADE_ROWS,
                    trades.size()
            );

            for (int i = scrollOffset; i < endIndex; i++) {

                int visibleRow = i - scrollOffset;

                int buttonY =
                        TRADE_START_Y
                                + (visibleRow * TRADE_ROW_STRIDE);

                boolean clicked =
                        localMouseX >= BUY_BUTTON_X
                                && localMouseX
                                < BUY_BUTTON_X + BUY_BUTTON_WIDTH
                                && localMouseY >= buttonY
                                && localMouseY
                                < buttonY + BUY_BUTTON_HEIGHT;

                if (clicked) {
                    var holder = trades.get(i);
                    var trade = holder.value();

                    if(!canClientAfford(trade)) {
                        return true;
                    }

                    playThemeSound(getTheme().clickSound(), 0.8F, 1.0F);

                    boolean bulkRequested = hasShiftDown();

                    PacketDistributor.sendToServer(
                            new BuyTradePayload(
                                    menu.getShopPos(),
                                    holder.id(),
                                    bulkRequested
                            )
                    );

                    return true;
                }
            }
        }

        return super.mouseClicked(
                mouseX,
                mouseY,
                button
        );
    }

    private void renderBuyButton(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, boolean canAfford) {
        ShopTheme theme = getTheme();
        boolean hovered =
                mouseX >= x
                        && mouseX < x + BUY_BUTTON_WIDTH
                        && mouseY >= y
                        && mouseY < y + BUY_BUTTON_HEIGHT;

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
                y + 2,
                BUY_BUTTON_WIDTH,
                BUY_BUTTON_HEIGHT
        );

        int textColor =
                canAfford ? 0xFFFFFF : 0x777777;

        String text = "BUY";

        int textX =
                x + (BUY_BUTTON_WIDTH
                        - this.font.width(text)) / 2;

        graphics.drawString(
                this.font,
                text,
                textX,
                y + 6,
                textColor,
                false
        );
    }

    private void renderBuyButtonTooltips(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        var trades = getTrades();

        int endIndex = Math.min(
                scrollOffset + VISIBLE_TRADE_ROWS,
                trades.size()
        );

        for (int i = scrollOffset; i < endIndex; i++) {
            int visibleRow = i - scrollOffset;
            var trade = trades.get(i).value();

            if(canClientAfford(trade)) {
                continue;
            }

            int buttonX = this.leftPos + BUY_BUTTON_X;

            int buttonY =
                    this.topPos
                            + TRADE_START_Y
                            + (visibleRow * TRADE_ROW_STRIDE);

            boolean hovered =
                    mouseX >= buttonX
                            && mouseX < buttonX + BUY_BUTTON_WIDTH
                            && mouseY >= buttonY
                            && mouseY < buttonY + BUY_BUTTON_HEIGHT;

            if (hovered) {
                graphics.renderTooltip(
                        this.font,
                        Component.literal("You cannot afford this trade"),
                        mouseX,
                        mouseY
                );

                return;
            }
        }
    }

    private void updateBuyButtonHoverSound(int mouseX, int mouseY) {
        var trades =
                getTrades();

        int hoveredRow =
                -1;

        int endIndex =
                Math.min(
                        scrollOffset
                                + VISIBLE_TRADE_ROWS,
                        trades.size()
                );

        for (int i = scrollOffset;
             i < endIndex;
             i++) {

            int visibleRow =
                    i - scrollOffset;

            int buttonX =
                    this.leftPos
                            + BUY_BUTTON_X;

            int buttonY =
                    this.topPos
                            + TRADE_START_Y
                            + visibleRow
                            * TRADE_ROW_STRIDE;

            boolean hovered =
                    mouseX >= buttonX
                            && mouseX
                            < buttonX
                            + BUY_BUTTON_WIDTH
                            && mouseY >= buttonY
                            && mouseY
                            < buttonY
                            + BUY_BUTTON_HEIGHT;

            if (hovered) {
                hoveredRow =
                        visibleRow;
                break;
            }
        }

        /*
         * Entered a different BUY button.
         */
        if (hoveredRow != -1
                && hoveredRow != hoveredBuyRow) {

            playThemeSound(
                    getTheme().hoverSound(),
                    0.35F,
                    1.0F
            );
        }

        hoveredBuyRow =
                hoveredRow;
    }

    private void renderTradeRow(GuiGraphics graphics, ShopTradeRecipe trade, int x, int y) {
        int currentX = x;

        for (int i = 0; i < trade.costs().size(); i++) {
            var cost = trade.costs().get(i);

            ItemStack[] possibleStacks =
                    cost.ingredient().getItems();

            if (possibleStacks.length == 0) {
                continue;
            }

            ItemStack costStack =
                    possibleStacks[0].copy();

            costStack.setCount(cost.count());

            graphics.renderItem(
                    costStack,
                    currentX,
                    y + 1
            );

            graphics.renderItemDecorations(
                    this.font,
                    costStack,
                    currentX,
                    y + 1
            );

            currentX += 20;

            if (i < trade.costs().size() - 1) {
                graphics.drawString(
                        this.font,
                        "+",
                        currentX,
                        y + 6,
                        0xFFFFFF,
                        false
                );

                currentX += 14;
            }
        }

        graphics.drawString(
                this.font,
                "→",
                currentX,
                y + 6,
                0xFFFFFF,
                false
        );

        currentX += 22;

        ItemStack resultStack =
                trade.result().copy();

        graphics.renderItem(
                resultStack,
                currentX,
                y + 1
        );

        graphics.renderItemDecorations(
                this.font,
                resultStack,
                currentX,
                y + 1
        );
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        var trades = getTrades();

        int oldScrollOffset =
                scrollOffset;

        int maxScrollOffset =
                Math.max(
                        0,
                        trades.size()
                                - VISIBLE_TRADE_ROWS
                );

        if (scrollY < 0) {
            scrollOffset =
                    Math.min(
                            scrollOffset + 1,
                            maxScrollOffset
                    );
        }
        else if (scrollY > 0) {
            scrollOffset =
                    Math.max(
                            scrollOffset - 1,
                            0
                    );
        }

        if (scrollOffset != oldScrollOffset) {

            playThemeSound(
                    getTheme().scrollSound(),
                    0.5F,
                    1.0F
            );
        }

        return true;
    }

    private void renderScrollbar(GuiGraphics graphics, List<RecipeHolder<ShopTradeRecipe>> trades) {
        // This is the filtered list, so visibility follows both search and category.
        if (trades.size() <= VISIBLE_TRADE_ROWS) {
            return;
        }
        ShopTheme theme = getTheme();

        graphics.blitSprite(
                theme.scrollbarTrack(),
                SCROLLBAR_X,
                SCROLLBAR_Y,
                SCROLLBAR_WIDTH,
                SCROLLBAR_HEIGHT
        );

        int maxScrollOffset = Math.max(0, trades.size() - VISIBLE_TRADE_ROWS);
        int travel = SCROLLBAR_HEIGHT - SCROLLBAR_THUMB_HEIGHT;
        int thumbY = SCROLLBAR_Y;

        if (maxScrollOffset > 0) {
            thumbY += (scrollOffset * travel) / maxScrollOffset;
        }

        graphics.blitSprite(
                theme.scrollbarThumb(),
                SCROLLBAR_X,
                thumbY,
                SCROLLBAR_WIDTH,
                SCROLLBAR_THUMB_HEIGHT
        );
    }

    private void renderTradeTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        var trades = getTrades();

        int endIndex = Math.min(
                scrollOffset + VISIBLE_TRADE_ROWS,
                trades.size()
        );

        for (int i = scrollOffset; i < endIndex; i++) {

            int visibleRow = i - scrollOffset;
            int rowX = this.leftPos + 12;
            int rowY = this.topPos + TRADE_START_Y + (visibleRow * TRADE_ROW_STRIDE);

            ItemStack hoveredStack =
                    getHoveredTradeStack(
                            trades.get(i).value(),
                            rowX,
                            rowY,
                            mouseX,
                            mouseY
                    );

            if (!hoveredStack.isEmpty()) {

                graphics.renderTooltip(
                        this.font,
                        hoveredStack,
                        mouseX,
                        mouseY
                );

                return;
            }
        }
    }

    private ItemStack getHoveredTradeStack(ShopTradeRecipe trade, int x, int y, double mouseX, double mouseY) {
        int currentX = x;

        // Check every cost
        for (int i = 0; i < trade.costs().size(); i++) {

            var cost = trade.costs().get(i);

            ItemStack[] possibleStacks =
                    cost.ingredient().getItems();

            if (possibleStacks.length == 0) {
                continue;
            }

            ItemStack costStack =
                    possibleStacks[0].copy();

            costStack.setCount(cost.count());

            if (isMouseOverItem(
                    mouseX,
                    mouseY,
                    currentX,
                    y
            )) {
                return costStack;
            }

            currentX += TRADE_ITEM_ADVANCE;

            if (i < trade.costs().size() - 1) {
                currentX += 14;
            }
        }

        // Skip past the arrow
        currentX += 22;

        // Check result
        ItemStack resultStack =
                trade.result().copy();

        if (isMouseOverItem(
                mouseX,
                mouseY,
                currentX,
                y
        )) {
            return resultStack;
        }

        return ItemStack.EMPTY;
    }

    private boolean isMouseOverItem(double mouseX, double mouseY, int itemX, int itemY) {
        return mouseX >= itemX
                && mouseX < itemX + 16
                && mouseY >= itemY
                && mouseY < itemY + 16;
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

    private void renderDebugLayout(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!DEBUG_LAYOUT) {
            return;
        }
        int artMouseX = mouseX - artLeft;
        int artMouseY = mouseY - artTop;
        int contentMouseX = mouseX - leftPos;
        int contentMouseY = mouseY - topPos;
        int tradeAreaHeight = VISIBLE_TRADE_ROWS * TRADE_ROW_HEIGHT + (VISIBLE_TRADE_ROWS - 1) * TRADE_ROW_GAP;

        // Full Art
        drawDebugBox(graphics, artLeft, artTop, ART_WIDTH, ART_HEIGHT, 0xFFFF00FF);
        // GUI bounds
        drawDebugBox(graphics, leftPos, topPos, imageWidth, imageHeight, 0xFFFF0000);
        // Trade area
        drawDebugBox(graphics, leftPos, topPos + TRADE_START_Y, imageWidth, tradeAreaHeight, 0xFF00FF00);
        // Trade Rows
        for (int row = 0; row < VISIBLE_TRADE_ROWS; row++) {
            int rowY = topPos + TRADE_START_Y + row * TRADE_ROW_STRIDE;

            drawDebugBox(graphics, leftPos, rowY, imageWidth, TRADE_ROW_HEIGHT, 0xFF00FFFF);
        };
        // Scrollbar
        if (getTrades().size() > VISIBLE_TRADE_ROWS) {
            drawDebugBox(graphics, leftPos + SCROLLBAR_X, topPos + SCROLLBAR_Y, SCROLLBAR_WIDTH, SCROLLBAR_HEIGHT, 0xFFFFFF00);
        }

        graphics.drawString(
                font, "Art: " + artMouseX + ", " + artMouseY,
                4,
                4,
                0xFFFFFFFF,
                true);

        graphics.drawString(
                font, "Content: " + contentMouseX + ", " + contentMouseY,
                4,
                14,
                0xFFFFFFFF,
                true);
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
        super.render(graphics, mouseX, mouseY, partialTick);
        updateBuyButtonHoverSound(mouseX, mouseY);
        renderTradeTooltips(graphics, mouseX, mouseY);
        renderBuyButtonTooltips(graphics, mouseX, mouseY);
        renderDebugLayout(graphics, mouseX, mouseY);
    }
}
