package com.aetherium.auth.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Pantalla a toda ventana. Las coordenadas son píxeles de las imágenes originales (1672x941)
 * y se escalan con la ventana, así cada zona queda sobre su dibujo.
 */
abstract class AuthScreen extends Screen {
    private static final float IMAGE_W = 1672.0F;
    private static final float IMAGE_H = 941.0F;

    private record Field(EditBox box, String placeholder) {}

    private final Identifier background;
    private final List<Field> fields = new ArrayList<>();

    AuthScreen(String image, String title) {
        super(Component.literal(title));
        this.background = Identifier.fromNamespaceAndPath("aetherium_auth", "textures/" + image + ".png");
    }

    protected int px(int imageX) { return Math.round(imageX * width / IMAGE_W); }
    protected int py(int imageY) { return Math.round(imageY * height / IMAGE_H); }

    protected void hotspot(int x0, int y0, int x1, int y1, String label, Runnable action) {
        addRenderableWidget(new Hotspot(px(x0), py(y0), px(x1) - px(x0), py(y1) - py(y0), label, action));
    }

    /** Campo sin borde dentro del recuadro de la imagen. masked=null para texto visible. */
    protected EditBox field(int x0, int x1, int centerY, String placeholder, int maxLength,
                            String previous, BooleanSupplier masked) {
        EditBox box = new EditBox(font, px(x0), py(centerY) - 4, px(x1) - px(x0), 10,
                Component.literal(placeholder));
        box.setBordered(false);
        box.setMaxLength(maxLength);
        box.setValue(previous);
        if (masked != null) {
            box.addFormatter((text, position) -> FormattedCharSequence.forward(
                    masked.getAsBoolean() ? "•".repeat(text.length()) : text, Style.EMPTY));
        }
        fields.add(new Field(box, placeholder));
        addRenderableWidget(box);
        return box;
    }

    @Override
    protected void clearWidgets() {
        super.clearWidgets();
        fields.clear();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        // La textura completa se estira hasta cubrir la ventana.
        graphics.blit(GuiPipeline.TEXTURED, background, 0, 0, 0.0F, 0.0F, width, height, width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        for (Field field : fields) {
            EditBox box = field.box();
            if (box.getValue().isEmpty() && !box.isFocused()) {
                graphics.text(font, font.plainSubstrByWidth(field.placeholder(), box.getWidth()),
                        box.getX(), box.getY(), 0xFF8F89A8, false);
            }
        }
        if (!AuthClient.message.isBlank()) {
            int textWidth = font.width(AuthClient.message);
            int x = (width - textWidth) / 2;
            int y = height - 14;
            graphics.fill(x - 6, y - 3, x + textWidth + 6, y + 11, 0xD0101020);
            graphics.text(font, AuthClient.message, x, y, 0xFFFFD27A, true);
        }
    }

    protected void send(int action, String name, String password) {
        if (ClientPlayNetworking.canSend(AuthPayloads.Action.TYPE)) {
            AuthClient.message = "Comprobando...";
            ClientPlayNetworking.send(new AuthPayloads.Action(action, name, password));
        } else {
            AuthClient.message = "El servidor no tiene AETHERIUM-Auth.";
        }
    }

    protected void open(Screen screen) {
        AuthClient.message = "";
        minecraft.gui.setScreen(screen);
    }

    /** Los avisos del juego no deben tapar las imágenes. */
    @Override
    public void tick() {
        super.tick();
        minecraft.gui.toastManager().clear();
    }

    /** Esc abre el menú de pausa para poder salir del servidor. */
    @Override
    public void onClose() {
        minecraft.gui.setScreen(new PauseScreen(true));
    }

    @Override public boolean isPauseScreen() { return false; }
}
