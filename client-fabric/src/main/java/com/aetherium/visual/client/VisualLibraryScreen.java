package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;

public final class VisualLibraryScreen extends Screen {
    private final Screen parent;
    private String category = "Temas";
    private int scrollOffset;
    private int viewportTop;
    private int viewportBottom;
    private int panelLeft;
    private int panelWidth;
    private int cardWidth;
    private int maxScroll;

    private static final String[] THEMES = {"Imperial", "Celestial", "Arcano", "Naturaleza", "Infernal"};
    private static final String[] DECORATIONS = {"Ornamento astral", "Corona", "Constelación", "Laurel", "Sin decoración"};

    public VisualLibraryScreen(Screen parent) {
        super(Text.literal("Biblioteca Visual"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearChildren();
        panelWidth = Math.min(width - 36, 760);
        panelLeft = (width - panelWidth) / 2;
        int top = Math.max(16, (height - 430) / 2);
        String[] categories = {"Temas", "Marcos", "Decoración", "Fondos"};
        int tabWidth = Math.min(108, (panelWidth - 36) / 4);
        for (int i = 0; i < categories.length; i++) {
            String value = categories[i];
            addDrawableChild(ButtonWidget.builder(Text.literal(value), b -> {
                category = value;
                scrollOffset = 0;
                clearAndInit();
            }).dimensions(panelLeft + 14 + i * (tabWidth + 5), top + 46, tabWidth, 22).build());
        }

        viewportTop = top + 92;
        viewportBottom = top + 326;
        cardWidth = (panelWidth - 48) / 2;
        String[] values = choices();
        int rows = (values.length + 1) / 2;
        int contentHeight = rows * 62;
        maxScroll = Math.max(0, contentHeight - (viewportBottom - viewportTop));
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        for (int i = 0; i < values.length; i++) {
            int row = i / 2;
            int column = i % 2;
            int x = panelLeft + 16 + column * (cardWidth + 12);
            int y = viewportTop + row * 62 - scrollOffset;
            if (y + 54 < viewportTop || y > viewportBottom) continue;
            final int index = i;
            if (hasImageChoices()) {
                addDrawableChild(ButtonWidget.builder(Text.literal(values[i]), b -> {
                    select(index);
                    clearAndInit();
                }).dimensions(x + 88, y, cardWidth - 88, 52).build());
            } else {
                addDrawableChild(ButtonWidget.builder(Text.literal("✧  " + values[i]), b -> {
                    select(index);
                    clearAndInit();
                }).dimensions(x, y, cardWidth, 36).build());
            }
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Volver al menú"), b -> client.setScreen(parent))
                .dimensions(panelLeft + panelWidth - 142, top + 386, 128, 24).build());
    }

    private boolean hasImageChoices() {
        return category.equals("Marcos") || category.equals("Fondos");
    }

    private String[] choices() {
        return switch (category) {
            case "Marcos" -> new String[]{
                    "Marco 01", "Marco 02", "Marco 03", "Marco 04", "Marco 05", "Marco 06",
                    "Marco 07", "Marco 08", "Marco 09", "Marco 10", "Marco 11", "Marco 12"
            };
            case "Decoración" -> DECORATIONS;
            case "Fondos" -> VisualAppearance.backgroundNames();
            default -> THEMES;
        };
    }

    private void select(int index) {
        switch (category) {
            case "Marcos" -> VisualAppearance.frame = index;
            case "Decoración" -> VisualAppearance.portraitDecoration = index;
            case "Fondos" -> VisualAppearance.background = index;
            default -> VisualAppearance.theme = index;
        }
    }

    private String selected() {
        return switch (category) {
            case "Marcos" -> VisualAppearance.frameName();
            case "Decoración" -> VisualAppearance.decorationName();
            case "Fondos" -> VisualAppearance.backgroundName(VisualAppearance.background);
            default -> VisualAppearance.themeName();
        };
    }

    private void drawImageChoices(DrawContext context) {
        if (!hasImageChoices()) return;
        String[] values = choices();
        for (int i = 0; i < values.length; i++) {
            int row = i / 2;
            int column = i % 2;
            int x = panelLeft + 16 + column * (cardWidth + 12);
            int y = viewportTop + row * 62 - scrollOffset;
            if (y + 54 < viewportTop || y > viewportBottom) continue;

            if (category.equals("Marcos")) {
                context.drawTexture(RenderLayer::getGuiTextured, VisualAppearance.frameTexture(i),
                        x, y, 0.0F, 0.0F, 82, 52, 900, VisualAppearance.frameTextureHeight(i));
                if (VisualAppearance.frame == i) drawSelectionBorder(context, x, y, 82, 52);
            } else {
                context.drawTexture(RenderLayer::getGuiTextured, VisualAppearance.backgroundThumbnail(i),
                        x, y, 0.0F, 0.0F, 82, 52, 192, 108);
                if (VisualAppearance.background == i) drawSelectionBorder(context, x, y, 82, 52);
            }
        }
    }

    private void drawSelectionBorder(DrawContext context, int x, int y, int w, int h) {
        int color = VisualAppearance.accent();
        context.fill(x, y, x + w, y + 2, color);
        context.fill(x, y + h - 2, x + w, y + h, color);
        context.fill(x, y, x + 2, y + h, color);
        context.fill(x + w - 2, y, x + w, y + h, color);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= panelLeft && mouseX <= panelLeft + panelWidth
                && mouseY >= viewportTop && mouseY <= viewportBottom && maxScroll > 0) {
            int next = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(verticalAmount) * 62));
            if (next != scrollOffset) {
                scrollOffset = next;
                clearAndInit();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int top = Math.max(16, (height - 430) / 2);
        context.fill(panelLeft, top, panelLeft + panelWidth, top + 420, 0xEE101426);
        context.fill(panelLeft, top, panelLeft + panelWidth, top + 2, VisualAppearance.accent());
        context.fill(panelLeft, top + 418, panelLeft + panelWidth, top + 420, 0xFF5D5274);
        context.drawCenteredTextWithShadow(textRenderer, "BIBLIOTECA VISUAL",
                width / 2, top + 16, 0xFFE9D9FF);
        context.drawCenteredTextWithShadow(textRenderer, "Temas, marcos originales y fondos recuperados",
                width / 2, top + 32, 0xFFB8B5C9);
        context.drawTextWithShadow(textRenderer, "Categoría: " + category,
                panelLeft + 18, top + 78, VisualAppearance.accent());
        drawImageChoices(context);
        context.drawTextWithShadow(textRenderer, "Seleccionado: " + selected(),
                panelLeft + 18, top + 350, 0xFFE0C27A);
        if (maxScroll > 0) {
            context.drawTextWithShadow(textRenderer, "Rueda del ratón para ver más",
                    panelLeft + 18, top + 390, 0xFF88899B);
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public boolean shouldPause() { return false; }
}
