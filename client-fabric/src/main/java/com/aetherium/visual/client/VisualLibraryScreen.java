package com.aetherium.visual.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class VisualLibraryScreen extends Screen {
    private static final int GAP = 8;

    private final Screen parent;
    private String category = "Fondos";
    private int scrollRow;
    private int maxScrollRow;
    private int panelLeft;
    private int panelWidth;
    private int panelTop;
    private int panelHeight;
    private int viewportTop;
    private int viewportBottom;

    private static final String[] THEMES = {"Imperial", "Celestial", "Arcano", "Naturaleza", "Infernal"};
    private static final String[] DECORATIONS = {"Ornamento astral", "Corona", "Constelación", "Laurel", "Sin decoración"};

    public VisualLibraryScreen(Screen parent) {
        super(Component.literal("Biblioteca Visual"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 24, 760);
        panelLeft = (width - panelWidth) / 2;
        panelHeight = Math.min(height - 16, 440);
        panelTop = (height - panelHeight) / 2;
        viewportTop = panelTop + 64;
        viewportBottom = panelTop + panelHeight - 34;

        String[] categories = {"Temas", "Marcos", "Decoración", "Fondos"};
        int tabWidth = Math.min(120, (panelWidth - 31) / 4);
        int tabsLeft = width / 2 - (tabWidth * 4 + 15) / 2;
        for (int i = 0; i < categories.length; i++) {
            String value = categories[i];
            Button tab = Button.builder(Component.literal(value), b -> {
                category = value;
                scrollRow = 0;
                rebuildWidgets();
            }).bounds(tabsLeft + i * (tabWidth + 5), panelTop + 36, tabWidth, 20).build();
            tab.active = !value.equals(category);
            addRenderableWidget(tab);
        }

        if (hasImageChoices()) addImageGrid();
        else addTextGrid();

        addRenderableWidget(Button.builder(Component.literal("Volver al menú"), b -> minecraft.gui.setScreen(parent))
                .bounds(panelLeft + panelWidth - 132, panelTop + panelHeight - 28, 120, 20).build());
    }

    /** Cuadrícula donde cada botón es la propia imagen que aplica. */
    private void addImageGrid() {
        boolean frames = category.equals("Marcos");
        int innerWidth = panelWidth - 24;
        int columns = Math.max(2, (innerWidth + GAP) / 124);
        int cellWidth = (innerWidth - (columns - 1) * GAP) / columns;
        int cellHeight = frames ? cellWidth * 2 / 3 : cellWidth * 9 / 16;
        // Las casillas de "Marcos" incluyen la opción "Sin marco" (índice -1).
        int builtIn = frames ? VisualAppearance.frameCount() + 1 : VisualAppearance.backgroundCount();
        List<RemoteAssets.Asset> remote = RemoteAssets.list(frames ? "marco" : "fondo");
        int count = builtIn + remote.size();
        int visibleRows = Math.max(1, (viewportBottom - viewportTop + GAP) / (cellHeight + GAP));
        maxScrollRow = Math.max(0, (count + columns - 1) / columns - visibleRows);
        scrollRow = Math.max(0, Math.min(scrollRow, maxScrollRow));

        for (int i = scrollRow * columns; i < Math.min(count, (scrollRow + visibleRows) * columns); i++) {
            int x = panelLeft + 12 + (i % columns) * (cellWidth + GAP);
            int y = viewportTop + (i / columns - scrollRow) * (cellHeight + GAP);
            addRenderableWidget(new ImageChoice(x, y, cellWidth, cellHeight, frames ? i - 1 : i, frames,
                    i < builtIn ? null : remote.get(i - builtIn)));
        }
    }

    private void addTextGrid() {
        maxScrollRow = 0;
        String[] values = category.equals("Temas") ? THEMES : DECORATIONS;
        int cardWidth = (panelWidth - 36) / 2;
        for (int i = 0; i < values.length; i++) {
            final int index = i;
            addRenderableWidget(Button.builder(Component.literal("✧  " + values[i]), b -> {
                if (category.equals("Temas")) VisualAppearance.theme = index;
                else VisualAppearance.portraitDecoration = index;
                VisualSettings.save();
                rebuildWidgets();
            }).bounds(panelLeft + 12 + (i % 2) * (cardWidth + 12), viewportTop + (i / 2) * 32,
                    cardWidth, 26).build());
        }
    }

    private boolean hasImageChoices() {
        return category.equals("Marcos") || category.equals("Fondos");
    }

    private String selected() {
        RemoteAssets.Asset remote = RemoteAssets.find(category.equals("Marcos")
                ? VisualAppearance.remoteFrame : VisualAppearance.remoteBackground);
        if (hasImageChoices() && remote != null) return remote.name();
        return switch (category) {
            case "Marcos" -> VisualAppearance.frameName();
            case "Decoración" -> VisualAppearance.decorationName();
            case "Fondos" -> VisualAppearance.backgroundName(VisualAppearance.background);
            default -> VisualAppearance.themeName();
        };
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int next = Math.max(0, Math.min(maxScrollRow, scrollRow - (int) Math.signum(verticalAmount)));
        if (next != scrollRow) {
            scrollRow = next;
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        // El fondo elegido se ve detrás del panel como vista previa inmediata.
        VisualAppearance.drawBackground(context, width, height);
        context.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xB3101426);
        context.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 2, VisualAppearance.accent());
        context.fill(panelLeft, panelTop + panelHeight - 2, panelLeft + panelWidth, panelTop + panelHeight, 0xFF5D5274);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        super.extractRenderState(context);
        context.centeredText(font, "BIBLIOTECA VISUAL",
                width / 2, panelTop + 10, 0xFFE9D9FF);
        context.centeredText(font, category.equals("Marcos") ? "El marco se ve en el juego, arriba a la izquierda" : "Haz clic en una opción para aplicarla",
                width / 2, panelTop + 23, 0xFFB8B5C9);
        String footer = "Seleccionado: " + selected() + (maxScrollRow > 0 ? "  ·  rueda: ver más" : "");
        context.text(font, footer,
                panelLeft + 12, panelTop + panelHeight - 22, 0xFFE0C27A);
    }

    @Override public boolean isPauseScreen() { return false; }

    private final class ImageChoice extends AbstractButton {
        private final int index;
        private final boolean frame;
        private final RemoteAssets.Asset remote;

        ImageChoice(int x, int y, int width, int height, int index, boolean frame, RemoteAssets.Asset remote) {
            super(x, y, width, height, Component.literal(remote != null ? remote.name()
                    : !frame ? VisualAppearance.backgroundName(index)
                    : index < 0 ? "Sin marco" : String.format("Marco %02d", index + 1)));
            this.index = index;
            this.frame = frame;
            this.remote = remote;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            String id = remote == null ? "" : remote.id();
            if (frame) {
                VisualAppearance.remoteFrame = id;
                VisualAppearance.frame = remote == null ? index : -1;
            } else {
                VisualAppearance.remoteBackground = id;
                if (remote == null) VisualAppearance.background = index;
            }
            VisualSettings.save();
        }

        private boolean isCurrent() {
            String chosen = frame ? VisualAppearance.remoteFrame : VisualAppearance.remoteBackground;
            if (remote != null) return remote.id().equals(chosen);
            return RemoteAssets.find(chosen) == null
                    && index == (frame ? VisualAppearance.frame : VisualAppearance.background);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor context) {
            int mouseX = context.mouseX();
            int mouseY = context.mouseY();
            float delta = context.partialTicks();
            int x = getX();
            int y = getY();
            context.fill(x, y, x + width, y + height, 0xCC0B0D18);
            if (remote != null) {
                drawFitted(context, remote.texture(), remote.width(), remote.height());
            } else if (!frame) {
                context.blit(GuiPipeline.TEXTURED, VisualAppearance.backgroundThumbnail(index),
                        x, y, 0.0F, 0.0F, width, height, 192, 108, 192, 108);
            } else if (index >= 0) {
                drawFitted(context, VisualAppearance.frameTexture(index), 900,
                        VisualAppearance.frameTextureHeight(index));
            } else {
                context.centeredText(font, "Sin marco",
                        x + width / 2, y + height / 2 - 4, 0xFFF0ECFA);
            }
            boolean current = isCurrent();
            if (current || (isHovered() || isFocused())) {
                context.outline(x, y, width, height, current ? VisualAppearance.accent() : 0xFFFFFFFF);
                if (current) context.outline(x + 1, y + 1, width - 2, height - 2, VisualAppearance.accent());
            }
        }

        /** Dibuja la imagen entera dentro del botón, sin deformarla. */
        private void drawFitted(GuiGraphicsExtractor context, Identifier texture, int textureWidth, int textureHeight) {
            float scale = Math.min(width / (float) textureWidth, height / (float) textureHeight);
            int drawWidth = Math.round(textureWidth * scale);
            int drawHeight = Math.round(textureHeight * scale);
            context.blit(GuiPipeline.TEXTURED, texture,
                    getX() + (width - drawWidth) / 2, getY() + (height - drawHeight) / 2, 0.0F, 0.0F,
                    drawWidth, drawHeight, textureWidth, textureHeight, textureWidth, textureHeight);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {
            defaultButtonNarrationText(builder);
        }
    }
}
