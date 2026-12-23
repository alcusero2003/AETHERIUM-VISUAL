package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class VisualLibraryScreen extends Screen {
    private final Screen parent;
    private String category = "Temas";
    private static final String[] THEMES = {"Imperial", "Celestial", "Arcano", "Naturaleza", "Infernal"};
    private static final String[] FRAMES = {"Dorado", "Plata", "Cristal", "Runas"};
    private static final String[] DECORATIONS = {"Ornamento astral", "Corona", "Constelación", "Laurel", "Sin decoración"};
    private static final String[] BACKGROUNDS = {"Noche estrellada", "Salón imperial", "Nebulosa violeta", "Bosque antiguo"};

    public VisualLibraryScreen(Screen parent) {
        super(Text.literal("Biblioteca Visual"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearChildren();
        int panelWidth = Math.min(width - 36, 720);
        int left = (width - panelWidth) / 2;
        int top = Math.max(24, (height - 390) / 2);
        String[] categories = {"Temas", "Marcos", "Decoración", "Fondos"};
        for (int i = 0; i < categories.length; i++) {
            String value = categories[i];
            addDrawableChild(ButtonWidget.builder(Text.literal(value), b -> {
                category = value;
                clearAndInit();
            }).dimensions(left + 14 + i * 116, top + 46, 108, 22).build());
        }
        String[] choices = choices();
        int columns = 2;
        int cardWidth = Math.min(290, (panelWidth - 48) / 2);
        for (int i = 0; i < choices.length; i++) {
            final int index = i;
            int x = left + 18 + (i % columns) * (cardWidth + 12);
            int y = top + 92 + (i / columns) * 48;
            addDrawableChild(ButtonWidget.builder(Text.literal("✧  " + choices[i]), b -> {
                select(index);
                clearAndInit();
            }).dimensions(x, y, cardWidth, 36).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Volver al menú"), b -> client.setScreen(parent))
                .dimensions(left + panelWidth - 142, top + 340, 128, 24).build());
    }

    private String[] choices() {
        return switch (category) {
            case "Marcos" -> FRAMES;
            case "Decoración" -> DECORATIONS;
            case "Fondos" -> BACKGROUNDS;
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
            case "Fondos" -> BACKGROUNDS[Math.min(VisualAppearance.background, BACKGROUNDS.length - 1)];
            default -> VisualAppearance.themeName();
        };
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panelWidth = Math.min(width - 36, 720);
        int left = (width - panelWidth) / 2;
        int top = Math.max(24, (height - 390) / 2);
        context.fill(left, top, left + panelWidth, top + 374, 0xEE101426);
        context.fill(left, top, left + panelWidth, top + 2, VisualAppearance.accent());
        context.fill(left, top + 372, left + panelWidth, top + 374, 0xFF5D5274);
        context.drawCenteredTextWithShadow(textRenderer, "BIBLIOTECA VISUAL",
                width / 2, top + 16, 0xFFE9D9FF);
        context.drawCenteredTextWithShadow(textRenderer, "Personalizá el aspecto del menú y el retrato de tu perfil",
                width / 2, top + 32, 0xFFB8B5C9);
        context.drawTextWithShadow(textRenderer, "Categoría: " + category, left + 18, top + 78, VisualAppearance.accent());
        context.drawTextWithShadow(textRenderer, "Seleccionado: " + selected(), left + 18, top + 316, 0xFFE0C27A);
        context.drawTextWithShadow(textRenderer, "Los recursos gráficos originales se incorporarán al recuperar el paquete anterior.",
                left + 18, top + 358, 0xFF88899B);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public boolean shouldPause() { return false; }
}
