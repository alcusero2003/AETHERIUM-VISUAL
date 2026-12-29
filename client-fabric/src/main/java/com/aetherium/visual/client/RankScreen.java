package com.aetherium.visual.client;

import net.minecraft.client.gui.GuiPipeline;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** Iconos de rango pulsables; al elegir uno se muestran sus ventajas. */
public final class RankScreen extends Screen {
    private final Screen parent;
    private int selected;
    private int scroll;
    private int maxScroll;
    private int panelLeft;
    private int panelWidth;
    private int panelTop;
    private int panelHeight;
    private int detailTop;

    public RankScreen(Screen parent) {
        super(Component.literal("Rangos"));
        this.parent = parent;
        this.selected = Math.max(0, Ranks.indexOf(DynamicUiConfig.playerRank()));
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 24, 640);
        panelLeft = (width - panelWidth) / 2;
        panelHeight = Math.min(height - 16, 420);
        panelTop = (height - panelHeight) / 2;

        int cell = Math.min((panelWidth - 24 - 5 * 6) / 6, Math.max(32, (panelHeight - 160) / 2));
        int gridLeft = width / 2 - (cell * 6 + 30) / 2;
        for (int i = 0; i < Ranks.COUNT; i++) {
            addRenderableWidget(new RankButton(gridLeft + (i % 6) * (cell + 6),
                    panelTop + 24 + (i / 6) * (cell + 6), cell, i));
        }
        detailTop = panelTop + 24 + 2 * (cell + 6) + 4;
        addRenderableWidget(Button.builder(Component.literal("Volver al menú"), b -> minecraft.gui.setScreen(parent))
                .bounds(panelLeft + panelWidth - 132, panelTop + panelHeight - 26, 120, 20).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(verticalAmount)));
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        VisualAppearance.drawBackground(context, width, height);
        context.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xD9101426);
        context.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 2, VisualAppearance.accent());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        super.extractRenderState(context);
        context.centeredText(font, "RANGOS DE AVENTURERO",
                width / 2, panelTop + 10, 0xFFE9D9FF);

        int bottom = panelTop + panelHeight - 30;
        int iconSize = Math.max(32, Math.min(96, bottom - detailTop));
        drawIcon(context, selected, panelLeft + 12, detailTop, iconSize);

        int textLeft = panelLeft + 24 + iconSize;
        int textWidth = panelLeft + panelWidth - 12 - textLeft;
        context.text(font, "Rango " + Ranks.name(selected),
                textLeft, detailTop + 2, VisualAppearance.accent());
        boolean mine = selected == Ranks.indexOf(DynamicUiConfig.playerRank());
        if (mine) {
            context.text(font, "✔ Tu rango actual",
                    textLeft, detailTop + 13, 0xFF8FE08F);
        }

        List<FormattedCharSequence> lines = new ArrayList<>();
        List<String> benefits = DynamicUiConfig.benefits(Ranks.id(selected));
        if (benefits.isEmpty()) {
            lines.addAll(font.split(Component.literal("Ventajas por definir en el servidor."), textWidth));
        } else {
            for (String benefit : benefits) {
                lines.addAll(font.split(Component.literal("• " + benefit), textWidth));
            }
        }
        int top = detailTop + 27;
        int visible = Math.max(1, (bottom - top) / 10);
        maxScroll = Math.max(0, lines.size() - visible);
        scroll = Math.min(scroll, maxScroll);
        for (int i = scroll; i < Math.min(lines.size(), scroll + visible); i++) {
            context.text(font, lines.get(i), textLeft, top + (i - scroll) * 10, 0xFFF0ECFA);
        }
        if (maxScroll > 0) {
            context.text(font, "Rueda: ver más",
                    panelLeft + 12, panelTop + panelHeight - 20, 0xFF88899B);
        }
    }

    private void drawIcon(GuiGraphicsExtractor context, int rank, int x, int y, int size) {
        Identifier texture = Identifier.fromNamespaceAndPath("aetherium",
                "textures/gui/ranks/" + Ranks.id(rank).toLowerCase() + ".png");
        context.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, texture,
                x, y, 0.0F, 0.0F, size, size, 256, 256, 256, 256);
    }

    @Override public boolean isPauseScreen() { return false; }

    private final class RankButton extends AbstractButton {
        private final int rank;

        RankButton(int x, int y, int size, int rank) {
            super(x, y, size, size, Component.literal("Rango " + Ranks.name(rank)));
            this.rank = rank;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            selected = rank;
            scroll = 0;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor context) {
            int mouseX = context.mouseX();
            int mouseY = context.mouseY();
            float delta = context.partialTicks();
            if (rank == selected) context.fill(getX(), getY(), getX() + width, getY() + height, 0x55FFFFFF);
            drawIcon(context, rank, getX(), getY(), width);
            if ((isHovered() || isFocused()) || rank == selected) {
                context.outline(getX(), getY(), width, height, VisualAppearance.accent());
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {
            defaultButtonNarrationText(builder);
        }
    }
}
