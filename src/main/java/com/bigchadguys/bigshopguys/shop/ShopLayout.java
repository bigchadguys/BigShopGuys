package com.bigchadguys.bigshopguys.shop;

/**
 * Adjustment sheet for the centered-T shop interface.
 *
 * <p>All measurements are Minecraft GUI units, BEFORE the player's GUI Scale.
 * Increasing X moves right; increasing Y moves down. Rebuild/restart after edits.
 * For a native-size Aseprite mockup, one image pixel represents one GUI unit.
 *
 * <p>Coordinate levels:
 * <ol>
 *   <li>The art canvas is centered on the screen.</li>
 *   <li>The content origin is CONTENT_OFFSET_X/Y inside that canvas.</li>
 *   <li>Shop, Catalog, Search, Purchase and Inventory positions use that origin.</li>
 *   <li>Tile and purchase-card contents use their own parent's local coordinates.</li>
 * </ol>
 * Moving a section moves its rendering AND hitboxes. Negative X values are
 * intentional: the wider shop extends left of the centered inventory origin.
 *
 * <p>This class has no client-only dependencies: ShopMenu also uses it for real
 * inventory slots. Both client and server must run the same rebuilt mod.
 * Texture files are not repositioned/repainted automatically when their contents change.
 */
public final class ShopLayout {
    private ShopLayout() {}

    public static final class Canvas {
        private Canvas() {}

        // The decorative art's displayed size. Match the native PNG for 1:1 pixels.
        public static final int ART_WIDTH = 320;
        public static final int ART_HEIGHT = 256;

        // Container coordinate space; this is NOT the width of the upper shop.
        public static final int CONTENT_WIDTH = 176;
        public static final int CONTENT_HEIGHT = 242;
        // Move the WHOLE functional UI relative to the centered artwork here.
        public static final int CONTENT_OFFSET_X = (ART_WIDTH - CONTENT_WIDTH) / 2;
        public static final int CONTENT_OFFSET_Y = 8;

        public static int artLeft(int screenWidth) { return (screenWidth - ART_WIDTH) / 2; }
        public static int artTop(int screenHeight) { return (screenHeight - ART_HEIGHT) / 2; }
    }

    public static final class Shop {
        private Shop() {}

        // Upper arm of the T. X centers it on the narrower content space.
        public static final int WIDTH = 304;
        public static final int HEIGHT = 144;
        public static final int X = (Canvas.CONTENT_WIDTH - WIDTH) / 2;
        public static final int Y = 0;

        // Title offsets INSIDE this panel.
        public static final int TITLE_X = 8;
        public static final int TITLE_Y = 8;

        public static Bounds bounds() { return new Bounds(X, Y, WIDTH, HEIGHT); }
    }

    public static final class Tile {
        private Tile() {}

        // Frame size and EMPTY space between frames are independent settings.
        public static final int WIDTH = 30;
        public static final int HEIGHT = 30;
        public static final int GAP_X = 2;
        public static final int GAP_Y = 2;
        public static final int STEP_X = WIDTH + GAP_X;
        public static final int STEP_Y = HEIGHT + GAP_Y;

        // Local positions inside ONE tile. The product is centered horizontally.
        public static final int PRODUCT_SIZE = 16;
        public static final int PRODUCT_X = (WIDTH - PRODUCT_SIZE) / 2;
        public static final int PRODUCT_Y = 3;
        public static final int COST_ICON_SIZE = 8;
        public static final int COST_X = 3;
        public static final int COST_Y = 21;
        public static final int COST_TEXT_GAP = 1;
        public static final int COST_TEXT_X = COST_X + COST_ICON_SIZE + COST_TEXT_GAP;
        public static final int MULTI_COST_X = 10;
    }

    public static final class Catalog {
        private Catalog() {}

        // Move the entire catalog here. X/Y follow the upper shop panel.
        public static final int X = Shop.X + 6;
        public static final int Y = Shop.Y + 42;
        public static final int COLUMNS = 6;
        public static final int ROWS = 3;
        public static final int VISIBLE_TILES = COLUMNS * ROWS;
        // These extents include the last cell's trailing gap, as in the prototype.
        public static final int WIDTH = COLUMNS * Tile.STEP_X;
        public static final int HEIGHT = ROWS * Tile.STEP_Y;

        public static final int EMPTY_TEXT_X = 4;
        public static final int EMPTY_TEXT_Y = 8;
        public static final int EMPTY_TEXT_WIDTH = 180;
        public static final int WHEEL_PADDING_RIGHT = 2;

        // Visible slot is 0..VISIBLE_TILES-1, independent of the scroll position.
        public static Bounds tileBounds(int visibleSlot) {
            return new Bounds(X + visibleSlot % COLUMNS * Tile.STEP_X,
                    Y + visibleSlot / COLUMNS * Tile.STEP_Y, Tile.WIDTH, Tile.HEIGHT);
        }

        public static Bounds bounds() { return new Bounds(X, Y, WIDTH, HEIGHT); }
        public static Bounds wheelBounds() {
            return new Bounds(X, Y, WIDTH + Scrollbar.WIDTH + WHEEL_PADDING_RIGHT, HEIGHT);
        }
    }

    public static final class Search {
        private Search() {}

        public static final int X = Catalog.X;
        public static final int Y = Shop.Y + 22;
        public static final int WIDTH = Catalog.WIDTH;
        public static final int HEIGHT = 18;
    }

    public static final class Purchase {
        private Purchase() {}

        // Move/resize the WHOLE card here. All children below are LOCAL offsets.
        public static final int X = Shop.X + 210;
        public static final int Y = Shop.Y + 20;
        public static final int WIDTH = 88;
        public static final int HEIGHT = Shop.HEIGHT - 20;

        public static final int TITLE_X = 6;
        public static final int TITLE_Y = 6;
        public static final int TITLE_WIDTH = WIDTH - 12;
        public static final int TITLE_MAX_LINES = 2;
        public static final int TITLE_HOVER_HEIGHT = 36;

        public static final int PRODUCT_SIZE = 32;
        public static final int PRODUCT_X = (WIDTH - PRODUCT_SIZE) / 2;
        public static final int PRODUCT_Y = 26;
        public static final int QUANTITY_Y = PRODUCT_Y + PRODUCT_SIZE + 4;

        // Up to six cost previews; hovering this area lists ALL payment ingredients.
        public static final int COST_COLUMNS = 3;
        public static final int COST_ROWS = 2;
        public static final int VISIBLE_COSTS = COST_COLUMNS * COST_ROWS;
        public static final int COST_X = 4;
        public static final int COST_Y = 86;
        public static final int COST_STEP_X = 27;
        public static final int COST_STEP_Y = 10;
        public static final int COST_ICON_SIZE = 8;
        public static final int COST_TEXT_GAP = 1;
        public static final int COST_LABEL_X = 6;
        public static final int COST_LABEL_Y = COST_Y - 12;

        // This Y is the ACTUAL button top, shared by rendering/clicks/hover.
        public static final int BUY_WIDTH = 48;
        public static final int BUY_HEIGHT = 16;
        public static final int BUY_X = (WIDTH - BUY_WIDTH) / 2;
        public static final int BUY_Y = HEIGHT - BUY_HEIGHT - 2;
        public static final int BUY_TEXT_Y = 4;

        public static Bounds bounds() { return new Bounds(X, Y, WIDTH, HEIGHT); }
        public static Bounds productBounds() {
            return new Bounds(X + PRODUCT_X, Y + PRODUCT_Y, PRODUCT_SIZE, PRODUCT_SIZE);
        }
        public static Bounds titleBounds() { return new Bounds(X, Y, WIDTH, TITLE_HOVER_HEIGHT); }
        public static Bounds buyBounds() { return new Bounds(X + BUY_X, Y + BUY_Y, BUY_WIDTH, BUY_HEIGHT); }
        public static Bounds costHoverBounds() {
            return new Bounds(X, Y + COST_LABEL_Y, WIDTH, BUY_Y - COST_LABEL_Y);
        }
        public static int costX(int index) { return X + COST_X + index % COST_COLUMNS * COST_STEP_X; }
        public static int costY(int index) { return Y + COST_Y + index / COST_COLUMNS * COST_STEP_Y; }
    }

    public static final class Scrollbar {
        private Scrollbar() {}

        // Follows the catalog automatically. Visibility depends on filtered count.
        public static final int X = Catalog.X + Catalog.WIDTH;
        public static final int Y = Catalog.Y;
        public static final int WIDTH = 8;
        public static final int HEIGHT = Catalog.HEIGHT - Tile.GAP_Y;
        public static final int THUMB_HEIGHT = 16;
    }

    public static final class Inventory {
        private Inventory() {}

        // Lower arm of the T. Move X/Y to move texture, label AND all 36 slots.
        public static final int X = 0;
        public static final int Y = 146;
        public static final int WIDTH = 176;
        public static final int HEIGHT = 96;
        public static final int TITLE_X = 8;
        public static final int TITLE_Y = 4;

        // Native inventory grid: keep these sizes unless deliberately redesigning it.
        public static final int COLUMNS = 9;
        public static final int ROWS = 3;
        public static final int ITEM_SIZE = 16;
        public static final int SLOT_STEP = 18;
        public static final int SLOTS_X = 8;
        public static final int SLOTS_Y = 14;
        public static final int HOTBAR_Y = SLOTS_Y + ROWS * SLOT_STEP + 4;

        // SOURCE coordinates in essentials.png, not the panel's destination!
        // Keep these tied to the PNG even when changing Inventory.X/Y above.
        public static final int TEXTURE_WIDTH = 176;
        public static final int TEXTURE_HEIGHT = 242;
        public static final int TEXTURE_CROP_X = 0;
        public static final int TEXTURE_CROP_Y = 146;

        public static Bounds bounds() { return new Bounds(X, Y, WIDTH, HEIGHT); }
        public static int slotX(int column) { return X + SLOTS_X + column * SLOT_STEP; }
        public static int slotY(int row) { return Y + SLOTS_Y + row * SLOT_STEP; }
        public static int hotbarY() { return Y + HOTBAR_Y; }
    }

    // Switch on for art/shop/inventory/catalog/purchase bounding boxes.
    public static final boolean DEBUG_LAYOUT = false;

    /** GUI rectangle with exclusive right/bottom edges, matching Minecraft hitboxes. */
    public record Bounds(int x, int y, int width, int height) {
        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }
}
