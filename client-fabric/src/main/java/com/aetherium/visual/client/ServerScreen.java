package com.aetherium.visual.client;

import com.aetherium.visual.client.network.ActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Dibuja una interfaz creada en el servidor. */
final class ServerScreen extends Screen {
    private final Screen parent;
    private final String id;

    ServerScreen(Screen parent, String id) {
        super(Component.literal(ServerScreens.get(id) == null ? id : ServerScreens.get(id).title()));
        this.parent = parent;
        this.id = id;
    }

    private int px(float percent) {
        return Math.round(width * percent / 100);
    }

    private int py(float percent) {
        return Math.round(height * percent / 100);
    }

    @Override
    protected void init() {
        ServerScreens.Definition screen = ServerScreens.get(id);
        if (screen != null) {
            for (ServerScreens.Element element : screen.elements()) {
                if (element.type().equals("boton")) addRenderableWidget(new ActionButton(element));
            }
        }
        addRenderableWidget(Button.builder(Component.literal(parent == null ? "Cerrar" : "Volver"),
                b -> minecraft.gui.setScreen(parent)).bounds(width - 108, height - 28, 96, 20).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        ServerScreens.Definition screen = ServerScreens.get(id);
        String background = screen == null ? "" : screen.background();
        RemoteAssets.Asset remote = RemoteAssets.find(background);
        if (remote != null) {
            VisualAppearance.drawCover(context, remote.texture(), remote.width(), remote.height(), width, height);
        } else {
            int builtIn = -1;
            for (int i = 0; i < VisualAppearance.backgroundCount(); i++) {
                if (VisualAppearance.backgroundName(i).equalsIgnoreCase(background)) builtIn = i;
            }
            if (builtIn >= 0) {
                VisualAppearance.drawCover(context, VisualAppearance.backgroundTexture(builtIn),
                        VisualAppearance.backgroundWidth(builtIn), 540, width, height);
            } else {
                VisualAppearance.drawBackground(context, width, height);
                context.fill(0, 0, width, height, 0x99090B15);
            }
        }
        BorderStyle.draw(context, 0, 0, width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        ServerScreens.Definition screen = ServerScreens.get(id);
        if (screen != null) {
            for (ServerScreens.Element e : screen.elements()) {
                int x = px(e.x());
                int y = py(e.y());
                if (e.type().equals("cuadro")) {
                    context.fill(x, y, x + px(e.width()), y + py(e.height()), 0xB3101426);
                    context.outline(x, y, px(e.width()), py(e.height()),
                            e.color() == 0 ? VisualAppearance.accent() : e.color());
                } else if (e.type().equals("imagen")) {
                    drawFitted(context, e.image(), x, y, px(e.width()), py(e.height()));
                } else if (e.type().equals("texto")) {
                    int wrap = e.width() > 0 ? px(e.width()) : width - x - 8;
                    for (var line : font.split(Component.literal(e.text()), Math.max(20, wrap))) {
                        context.text(font, line, x, y, e.color() == 0 ? 0xFFF4ECFF : e.color());
                        y += 10;
                    }
                }
            }
        }
        super.extractRenderState(context);
        context.centeredText(font, title, width / 2, 10, VisualAppearance.accent());
    }

    /** Imagen del servidor entera dentro del recuadro, sin deformarla. */
    static void drawFitted(GuiGraphicsExtractor context, String assetId, int x, int y, int boxWidth, int boxHeight) {
        RemoteAssets.Asset image = RemoteAssets.find(assetId);
        if (image == null || boxWidth <= 0 || boxHeight <= 0) return;
        float scale = Math.min(boxWidth / (float) image.width(), boxHeight / (float) image.height());
        int w = Math.max(1, Math.round(image.width() * scale));
        int h = Math.max(1, Math.round(image.height() * scale));
        context.blit(GuiPipeline.TEXTURED, image.texture(), x + (boxWidth - w) / 2, y + (boxHeight - h) / 2,
                0.0F, 0.0F, w, h, image.width(), image.height(), image.width(), image.height());
    }

    @Override public boolean isPauseScreen() { return false; }

    private final class ActionButton extends AbstractButton {
        private final ServerScreens.Element element;

        ActionButton(ServerScreens.Element element) {
            super(ServerScreen.this.px(element.x()), ServerScreen.this.py(element.y()),
                    Math.max(20, ServerScreen.this.px(element.width())),
                    Math.max(14, ServerScreen.this.py(element.height())), Component.literal(element.text()));
            this.element = element;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            if (!element.open().isEmpty() && ServerScreens.get(element.open()) != null) {
                minecraft.gui.setScreen(new ServerScreen(ServerScreen.this, element.open()));
            } else if (!element.action().isEmpty() && ClientPlayNetworking.canSend(ActionPayload.ID)) {
                // El servidor solo ejecuta las acciones escritas en su config.yml.
                ClientPlayNetworking.send(new ActionPayload(element.action()));
                minecraft.gui.setScreen(null);
            }
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor context) {
            boolean hover = isHovered() || isFocused();
            boolean image = RemoteAssets.find(element.image()) != null;
            if (image && element.text().isEmpty()) {
                drawFitted(context, element.image(), getX(), getY() - (hover ? 1 : 0), width, height);
                return;
            }
            context.fill(getX(), getY(), getX() + width, getY() + height, hover ? 0xE6342E5C : 0xCC171B30);
            context.outline(getX(), getY(), width, height, hover ? 0xFFFFFFFF : VisualAppearance.accent());
            int icon = image ? height - 4 : 0;
            if (image) drawFitted(context, element.image(), getX() + 3, getY() + 2, icon, icon);
            context.centeredText(ServerScreen.this.font, getMessage(), getX() + (width + icon) / 2,
                    getY() + (height - 8) / 2, element.color() == 0 ? 0xFFF4ECFF : element.color());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {
            defaultButtonNarrationText(builder);
        }
    }
}
