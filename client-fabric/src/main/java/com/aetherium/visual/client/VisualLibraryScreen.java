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

    /** Una fila de la lista: un rótulo de sección o hasta "columns" opciones. */
    private record Row(String title, int kind, int first, int count, int columns) {}
    private static final int THEME = 0;
    private static final int PATTERN = 1;
    private static final int DECORATION = 2;

    private static final String[] CATEGORIES = {"Temas", "Marcos", "Decoración", "Fondos", "Ratón"};
    private static final String[] TAB_ICONS = {"temas", "marcos", "decoracion", "fondos", "mouse"};
    private static final int TAB_WIDTH = 72;
    private static final int TAB_HEIGHT = 50;
    private int tabScroll;
    private int tabsVisible;

    private final java.util.List<Row> shownHeaders = new java.util.ArrayList<>();
    private final java.util.List<Integer> headerY = new java.util.ArrayList<>();
    private int thumbTop;
    private int thumbHeight;

    public VisualLibraryScreen(Screen parent) {
        super(Component.literal("Biblioteca Visual"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 24, 760);
        panelLeft = (width - panelWidth) / 2;
        panelHeight = Math.min(height - 12, 440);
        panelTop = (height - panelHeight) / 2;
        viewportTop = panelTop + 74;
        viewportBottom = panelTop + panelHeight - 34;
        // La pestaña del ratón lleva debajo de la cuadrícula la estela, el tamaño y el sonido.
        if (category.equals("Ratón")) viewportBottom -= 22;

        addTabs();

        shownHeaders.clear();
        headerY.clear();
        if (hasImageChoices()) addImageGrid();
        else if (category.equals("Ratón")) addCursorGrid();
        else addOptionList();
        if (maxScrollRow > 0) {
            int x = panelLeft + panelWidth - 24;
            addRenderableWidget(Button.builder(Component.literal("▲"), b -> scrollBy(-1))
                    .bounds(x, viewportTop, 14, 14).build());
            addRenderableWidget(Button.builder(Component.literal("▼"), b -> scrollBy(1))
                    .bounds(x, viewportBottom - 14, 14, 14).build());
        }

        if (!Season.name().isEmpty()) {
            addRenderableWidget(Button.builder(Component.literal("Temporada: " + (Season.enabled() ? "sí" : "no")), b -> {
                Season.toggle();
                rebuildWidgets();
            }).bounds(panelLeft + 8, panelTop + 3, 96, 16).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Volver al menú"), b -> minecraft.gui.setScreen(parent))
                .bounds(panelLeft + panelWidth - 132, panelTop + panelHeight - 28, 120, 20).build());
    }

    /** Botones con imagen; si no entran todos, la tira se desplaza de izquierda a derecha. */
    private void addTabs() {
        int room = panelWidth - 24;
        tabsVisible = Math.min(CATEGORIES.length, (room + 4) / (TAB_WIDTH + 4));
        boolean scrolls = tabsVisible < CATEGORIES.length;
        if (scrolls) tabsVisible = Math.max(1, (room - 36 + 4) / (TAB_WIDTH + 4));
        tabScroll = Math.max(0, Math.min(tabScroll, CATEGORIES.length - tabsVisible));
        int left = width / 2 - (tabsVisible * (TAB_WIDTH + 4) - 4) / 2;
        for (int i = 0; i < tabsVisible; i++) {
            addRenderableWidget(new TabChoice(left + i * (TAB_WIDTH + 4), panelTop + 21, tabScroll + i));
        }
        if (scrolls) {
            addRenderableWidget(Button.builder(Component.literal("◀"), b -> scrollTabs(-1))
                    .bounds(left - 18, panelTop + 37, 14, 18).build());
            addRenderableWidget(Button.builder(Component.literal("▶"), b -> scrollTabs(1))
                    .bounds(left + tabsVisible * (TAB_WIDTH + 4), panelTop + 37, 14, 18).build());
        }
    }

    private void scrollTabs(int step) {
        int next = Math.max(0, Math.min(CATEGORIES.length - tabsVisible, tabScroll + step));
        if (next != tabScroll) {
            tabScroll = next;
            rebuildWidgets();
        }
    }

    /** Todas las flechas, en una cuadrícula que se desliza de abajo hacia arriba. */
    private void addCursorGrid() {
        int cell = 40;
        int gap = 4;
        int innerWidth = panelWidth - 40;
        int columns = Math.max(1, (innerWidth + gap) / (cell + gap));
        List<RemoteAssets.Asset> remote = RemoteAssets.list("flecha");
        // La primera es la flecha normal; las del servidor van al final.
        int builtIn = CursorLayer.count() + 1;
        int total = builtIn + remote.size();
        int totalRows = (total + columns - 1) / columns;
        int visibleRows = Math.max(1, (viewportBottom - viewportTop + gap) / (cell + gap));
        maxScrollRow = Math.max(0, totalRows - visibleRows);
        scrollRow = Math.max(0, Math.min(scrollRow, maxScrollRow));
        measureThumb(visibleRows, totalRows);
        int left = panelLeft + 12 + (innerWidth - (columns * (cell + gap) - gap)) / 2;
        for (int i = scrollRow * columns; i < Math.min(builtIn, (scrollRow + visibleRows) * columns); i++) {
            addRenderableWidget(new CursorChoice(left + (i % columns) * (cell + gap),
                    viewportTop + (i / columns - scrollRow) * (cell + gap), cell, i - 1));
        }
        for (RemoteAssets.Asset asset : remote) {
            int i = total - remote.size() + remote.indexOf(asset);
            if (i < scrollRow * columns || i >= (scrollRow + visibleRows) * columns) continue;
            addRenderableWidget(new CursorChoice(left + (i % columns) * (cell + gap),
                    viewportTop + (i / columns - scrollRow) * (cell + gap), cell, asset));
        }

        int third = (panelWidth - 24 - 2 * GAP) / 3;
        int y = viewportBottom + 3;
        addRenderableWidget(Button.builder(Component.literal("Estela: " + Trail.name(Season.trail(VisualAppearance.trail))), b -> {
            int next = Season.trail(VisualAppearance.trail) + 1;
            VisualAppearance.trail = next >= Trail.count() ? -1 : next;
            Season.chosen(Season.TRAIL);
            VisualSettings.save();
            rebuildWidgets();
        }).bounds(panelLeft + 12, y, third, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Tamaño: " + CursorLayer.sizeName()), b -> {
            VisualAppearance.cursorSize = (VisualAppearance.cursorSize + 1) % CursorLayer.sizeCount();
            VisualSettings.save();
            rebuildWidgets();
        }).bounds(panelLeft + 12 + third + GAP, y, third, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Sonidos: " + Sounds.levelName()), b -> {
            VisualAppearance.sounds = (VisualAppearance.sounds + 1) % Sounds.count();
            VisualSettings.save();
            Sounds.play("ui.buy");
            rebuildWidgets();
        }).bounds(panelLeft + 12 + 2 * (third + GAP), y, third, 18).build());
    }

    /** Cuadrícula donde cada botón es la propia imagen que aplica. */
    private void addImageGrid() {
        boolean frames = category.equals("Marcos");
        int innerWidth = panelWidth - 40;
        int columns = Math.max(2, (innerWidth + GAP) / 124);
        int cellWidth = (innerWidth - (columns - 1) * GAP) / columns;
        int cellHeight = frames ? cellWidth * 2 / 3 : cellWidth * 9 / 16;
        // Las casillas de "Marcos" incluyen la opción "Sin marco" (índice -1).
        int builtIn = frames ? VisualAppearance.frameCount() + 1 : VisualAppearance.backgroundCount();
        List<RemoteAssets.Asset> remote = RemoteAssets.list(frames ? "marco" : "fondo");
        int count = builtIn + remote.size();
        int visibleRows = Math.max(1, (viewportBottom - viewportTop + GAP) / (cellHeight + GAP));
        int totalRows = (count + columns - 1) / columns;
        maxScrollRow = Math.max(0, totalRows - visibleRows);
        scrollRow = Math.max(0, Math.min(scrollRow, maxScrollRow));
        measureThumb(visibleRows, totalRows);

        for (int i = scrollRow * columns; i < Math.min(count, (scrollRow + visibleRows) * columns); i++) {
            int x = panelLeft + 12 + (i % columns) * (cellWidth + GAP);
            int y = viewportTop + (i / columns - scrollRow) * (cellHeight + GAP);
            addRenderableWidget(new ImageChoice(x, y, cellWidth, cellHeight, frames ? i - 1 : i, frames,
                    i < builtIn ? null : remote.get(i - builtIn)));
        }
    }

    /** Temas (colores y patrones de borde) y decoraciones, en una lista que se desplaza. */
    private void addOptionList() {
        int innerWidth = panelWidth - 40;
        java.util.List<Row> rows = new java.util.ArrayList<>();
        int rowHeight;
        if (category.equals("Temas")) {
            rowHeight = 22;
            addRows(rows, "COLORES", THEME, VisualAppearance.themeCount(), Math.max(2, Math.min(4, innerWidth / 130)));
            addRows(rows, "PATRÓN DEL BORDE", PATTERN, BorderStyle.count(), Math.max(2, Math.min(3, innerWidth / 180)));
        } else {
            rowHeight = 42;
            addRows(rows, null, DECORATION, VisualAppearance.decorationCount(),
                    Math.max(2, Math.min(3, innerWidth / 170)));
        }
        int gap = 4;
        int visibleRows = Math.max(1, (viewportBottom - viewportTop + gap) / (rowHeight + gap));
        maxScrollRow = Math.max(0, rows.size() - visibleRows);
        scrollRow = Math.max(0, Math.min(scrollRow, maxScrollRow));
        measureThumb(visibleRows, rows.size());

        for (int line = scrollRow; line < Math.min(rows.size(), scrollRow + visibleRows); line++) {
            Row row = rows.get(line);
            int y = viewportTop + (line - scrollRow) * (rowHeight + gap);
            if (row.title() != null) {
                shownHeaders.add(row);
                headerY.add(y + rowHeight / 2 - 4);
                continue;
            }
            int cardWidth = (innerWidth - (row.columns() - 1) * GAP) / row.columns();
            for (int i = 0; i < row.count(); i++) {
                addRenderableWidget(new OptionChoice(panelLeft + 12 + i * (cardWidth + GAP), y,
                        cardWidth, rowHeight, row.kind(), row.first() + i));
            }
        }
    }

    private static void addRows(java.util.List<Row> rows, String title, int kind, int total, int columns) {
        if (title != null) rows.add(new Row(title, kind, 0, 0, columns));
        for (int first = 0; first < total; first += columns) {
            rows.add(new Row(null, kind, first, Math.min(columns, total - first), columns));
        }
    }

    private void measureThumb(int visibleRows, int totalRows) {
        int track = viewportBottom - viewportTop - 32;
        thumbHeight = Math.max(12, track * Math.min(visibleRows, totalRows) / Math.max(1, totalRows));
        thumbTop = viewportTop + 16 + (maxScrollRow == 0 ? 0 : (track - thumbHeight) * scrollRow / maxScrollRow);
    }

    private boolean scrollBy(int rows) {
        int next = Math.max(0, Math.min(maxScrollRow, scrollRow + rows));
        if (next == scrollRow) return false;
        scrollRow = next;
        rebuildWidgets();
        return true;
    }

    private boolean hasImageChoices() {
        return category.equals("Marcos") || category.equals("Fondos");
    }

    private String selected() {
        RemoteAssets.Asset remote = RemoteAssets.find(category.equals("Marcos")
                ? VisualAppearance.remoteFrame : Season.remoteBackground(VisualAppearance.remoteBackground));
        if (hasImageChoices() && remote != null) return remote.name();
        return switch (category) {
            case "Marcos" -> VisualAppearance.frameName();
            case "Decoración" -> VisualAppearance.decorationName();
            case "Fondos" -> VisualAppearance.backgroundName(Season.background(VisualAppearance.background));
            case "Ratón" -> {
                RemoteAssets.Asset arrow = RemoteAssets.find(Season.remoteCursor(VisualAppearance.remoteCursor));
                yield arrow != null ? arrow.name() : CursorLayer.name(Season.cursor(VisualAppearance.cursor));
            }
            default -> VisualAppearance.themeName() + " · Borde " + BorderStyle.name(Season.pattern(VisualAppearance.borderPattern));
        };
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseY >= panelTop + 21 && mouseY < panelTop + 21 + TAB_HEIGHT && tabsVisible < CATEGORIES.length) {
            scrollTabs(-(int) Math.signum(verticalAmount != 0 ? verticalAmount : horizontalAmount));
            return true;
        }
        if (scrollBy(-(int) Math.signum(verticalAmount))) return true;
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        // El fondo elegido se ve detrás del panel como vista previa inmediata.
        VisualAppearance.drawBackground(context, width, height);
        context.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xB3101426);
        BorderStyle.draw(context, panelLeft, panelTop, panelWidth, panelHeight);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        super.extractRenderState(context);
        context.centeredText(font, "BIBLIOTECA VISUAL",
                width / 2, panelTop + 9, 0xFFE9D9FF);
        String footer = "Seleccionado: " + selected() + (category.equals("Marcos") ? "  ·  se ve en el juego" : "");
        context.text(font, footer,
                panelLeft + 12, panelTop + panelHeight - 22, 0xFFE0C27A);
        for (int i = 0; i < shownHeaders.size(); i++) {
            context.text(font, shownHeaders.get(i).title(), panelLeft + 14, headerY.get(i), VisualAppearance.accent());
        }
        if (maxScrollRow > 0) {
            int x = panelLeft + panelWidth - 19;
            context.fill(x, viewportTop + 16, x + 4, viewportBottom - 16, 0x665D5875);
            context.fill(x, thumbTop, x + 4, thumbTop + thumbHeight, VisualAppearance.accent());
        }
    }

    @Override public boolean isPauseScreen() { return false; }

    /** Color, patrón o decoración, cada uno con su muestra. */
    private final class OptionChoice extends AbstractButton {
        private final int kind;
        private final int index;

        OptionChoice(int x, int y, int width, int height, int kind, int index) {
            super(x, y, width, height, Component.literal(kind == THEME ? VisualAppearance.themeName(index)
                    : kind == PATTERN ? BorderStyle.name(index) : VisualAppearance.decorationName(index)));
            this.kind = kind;
            this.index = index;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            if (kind == THEME) VisualAppearance.theme = index;
            else if (kind == PATTERN) VisualAppearance.borderPattern = index;
            else VisualAppearance.portraitDecoration = index;
            Season.chosen(kind == THEME ? Season.THEME : kind == PATTERN ? Season.PATTERN : Season.DECORATION);
            VisualSettings.save();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor context) {
            int x = getX();
            int y = getY();
            boolean current = index == (kind == THEME ? Season.theme(VisualAppearance.theme)
                    : kind == PATTERN ? Season.pattern(VisualAppearance.borderPattern)
                    : Season.decoration(VisualAppearance.portraitDecoration));
            boolean hover = isHovered() || isFocused();
            context.fill(x, y, x + width, y + height, hover ? 0xE6342E5C : 0xCC171B30);
            context.outline(x, y, width, height,
                    current ? VisualAppearance.accent() : hover ? 0xFFFFFFFF : 0xFF4A4468);
            if (current) context.outline(x + 1, y + 1, width - 2, height - 2, VisualAppearance.accent());
            int textX = x + 8;
            if (kind == THEME) {
                context.fill(x + 6, y + 5, x + 18, y + height - 5, VisualAppearance.themeColor(index));
                textX = x + 24;
                context.text(font, getMessage(), textX, y + (height - 8) / 2, 0xFFF4ECFF);
            } else if (kind == PATTERN) {
                context.text(font, getMessage(), textX, y + 3, 0xFFF4ECFF);
                BorderStyle.preview(context, index, textX, y + 13, width - 16);
            } else {
                int centerX = x + 26;
                int centerY = y + height / 2;
                context.enableScissor(x + 2, y + 2, x + 52, y + height - 2);
                PortraitDecoration.draw(context, index, centerX, centerY, centerY - 5, 19);
                // Cabeza de referencia para ver dónde queda el adorno.
                context.fill(centerX - 5, centerY - 5, centerX + 5, centerY + 5, 0xFFB98A6B);
                context.fill(centerX - 5, centerY - 5, centerX + 5, centerY - 2, 0xFF4A2F22);
                context.disableScissor();
                var lines = font.split(getMessage(), width - 62);
                int textY = y + (height - lines.size() * 10) / 2 + 1;
                for (var line : lines) {
                    context.text(font, line, x + 56, textY, 0xFFF4ECFF);
                    textY += 10;
                }
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {
            defaultButtonNarrationText(builder);
        }
    }

    private void drawImage(GuiGraphicsExtractor context, Identifier texture, int x, int y, int size, int source) {
        context.blit(GuiPipeline.TEXTURED, texture, x, y, 0.0F, 0.0F, size, size, source, source, source, source);
    }

    private final class TabChoice extends AbstractButton {
        private final int index;

        TabChoice(int x, int y, int index) {
            super(x, y, TAB_WIDTH, TAB_HEIGHT, Component.literal(CATEGORIES[index]));
            this.index = index;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            category = CATEGORIES[index];
            scrollRow = 0;
            rebuildWidgets();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor context) {
            boolean current = CATEGORIES[index].equals(category);
            boolean hover = isHovered() || isFocused();
            int x = getX();
            int y = getY();
            if (current || hover) context.fill(x, y, x + width, y + height, current ? 0x88453A78 : 0x55342E5C);
            if (current) context.outline(x, y, width, height, VisualAppearance.accent());
            int size = hover ? 40 : 37;
            drawImage(context, Identifier.fromNamespaceAndPath("aetherium",
                    "textures/gui/tabs/" + TAB_ICONS[index] + ".png"),
                    x + (width - size) / 2, y + 19 - size / 2, size, 192);
            context.centeredText(font, getMessage(), x + width / 2, y + height - 10,
                    current ? VisualAppearance.accent() : 0xFFF4ECFF);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {
            defaultButtonNarrationText(builder);
        }
    }

    private final class CursorChoice extends AbstractButton {
        private final int index;
        private final RemoteAssets.Asset remote;

        CursorChoice(int x, int y, int size, int index) {
            super(x, y, size, size, Component.literal(CursorLayer.name(index)));
            this.index = index;
            this.remote = null;
        }

        CursorChoice(int x, int y, int size, RemoteAssets.Asset remote) {
            super(x, y, size, size, Component.literal(remote.name()));
            this.index = -1;
            this.remote = remote;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            VisualAppearance.remoteCursor = remote == null ? "" : remote.id();
            if (remote == null) VisualAppearance.cursor = index;
            Season.chosen(Season.CURSOR);
            VisualSettings.save();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor context) {
            int x = getX();
            int y = getY();
            RemoteAssets.Asset arrow = RemoteAssets.find(Season.remoteCursor(VisualAppearance.remoteCursor));
            boolean current = remote != null ? arrow != null && arrow.id().equals(remote.id())
                    : arrow == null && index == Season.cursor(VisualAppearance.cursor);
            boolean hover = isHovered() || isFocused();
            context.fill(x, y, x + width, y + height, hover ? 0xE6342E5C : 0xCC171B30);
            context.outline(x, y, width, height,
                    current ? VisualAppearance.accent() : hover ? 0xFFFFFFFF : 0xFF4A4468);
            if (current) context.outline(x + 1, y + 1, width - 2, height - 2, VisualAppearance.accent());
            if (remote != null) {
                float fit = (width - 8.0F) / Math.max(remote.width(), remote.height());
                int drawWidth = Math.max(1, Math.round(remote.width() * fit));
                int drawHeight = Math.max(1, Math.round(remote.height() * fit));
                RemoteAssets.draw(context, remote, x + (width - drawWidth) / 2, y + (height - drawHeight) / 2,
                        drawWidth, drawHeight);
            } else if (index < 0) {
                context.centeredText(font, "Normal", x + width / 2, y + height / 2 - 4, 0xFFF4ECFF);
            } else {
                int size = hover ? width - 4 : width - 8;
                drawImage(context, CursorLayer.texture(index), x + (width - size) / 2, y + (height - size) / 2, size, 64);
            }
            if (hover) context.setTooltipForNextFrame(font, getMessage(), context.mouseX(), context.mouseY());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {
            defaultButtonNarrationText(builder);
        }
    }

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
                Season.chosen(Season.BACKGROUND);
            }
            VisualSettings.save();
        }

        private boolean isCurrent() {
            String chosen = frame ? VisualAppearance.remoteFrame
                    : Season.remoteBackground(VisualAppearance.remoteBackground);
            if (remote != null) return remote.id().equals(chosen);
            return RemoteAssets.find(chosen) == null
                    && index == (frame ? VisualAppearance.frame : Season.background(VisualAppearance.background));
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
                float fit = Math.min(width / (float) remote.width(), height / (float) remote.height());
                int drawWidth = Math.round(remote.width() * fit);
                int drawHeight = Math.round(remote.height() * fit);
                RemoteAssets.draw(context, remote, x + (width - drawWidth) / 2, y + (height - drawHeight) / 2,
                        drawWidth, drawHeight);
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
