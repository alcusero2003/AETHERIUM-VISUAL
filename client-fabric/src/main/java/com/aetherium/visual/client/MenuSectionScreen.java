package com.aetherium.visual.client;

import com.aetherium.visual.client.network.ActionPayload;
import com.aetherium.visual.client.network.PlayerProfilePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;

/** Una sección del menú con los botones que el servidor tiene conectados. */
public final class MenuSectionScreen extends Screen {
    private static final int PANEL_HEIGHT = 230;

    private final Screen parent;
    private final String id;
    private final String section;
    private final Identifier icon;

    /** icon puede ser null en los botones sin imagen propia. */
    public MenuSectionScreen(Screen parent, String id, String section, Identifier icon) {
        super(Component.literal(section));
        this.parent = parent;
        this.id = id;
        this.section = section;
        this.icon = icon;
    }

    @Override
    protected void init() {
        List<DynamicUiConfig.SectionButton> buttons = DynamicUiConfig.section(id);
        int top = (height - PANEL_HEIGHT) / 2;
        for (int i = 0; i < Math.min(buttons.size(), 6); i++) {
            DynamicUiConfig.SectionButton button = buttons.get(i);
            addRenderableWidget(Button.builder(Component.literal(button.name()), b -> {
                if (ClientPlayNetworking.canSend(ActionPayload.ID)) {
                    ClientPlayNetworking.send(new ActionPayload(button.action()));
                }
                // Se cierra para ver la respuesta del plugin en el chat.
                minecraft.gui.setScreen(null);
            }).bounds(width / 2 - 154 + (i % 2) * 158, top + 122 + (i / 2) * 24, 150, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Volver"), b -> minecraft.gui.setScreen(parent))
                .bounds(width / 2 - 48, top + PANEL_HEIGHT - 26, 96, 20).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        boolean market = id.equals("market");
        if (market) VisualAppearance.drawArt(context, "market", width, height);
        else VisualAppearance.drawBackground(context, width, height);
        int w = Math.min(width - 24, 340);
        int x = (width - w) / 2;
        int y = (height - PANEL_HEIGHT) / 2;
        context.fill(x, y, x + w, y + PANEL_HEIGHT, market ? 0x99101426 : 0xD9101426);
        BorderStyle.draw(context, x, y, w, PANEL_HEIGHT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        super.extractRenderState(context);
        int y = (height - PANEL_HEIGHT) / 2;
        if (icon != null) {
            context.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, icon, width / 2 - 28, y + 8,
                    0.0F, 0.0F, 56, 56, 128, 128, 128, 128);
        }
        context.centeredText(font, section.toUpperCase(), width / 2, y + 68,
                VisualAppearance.accent());

        List<String> lines = new ArrayList<>();
        PlayerProfilePayload profile = DynamicUiConfig.profile();
        if (id.equals("profile") && profile != null) {
            lines.add("Gremio: " + orDash(profile.guild()) + "   Facción: " + orDash(profile.faction()));
            lines.add("Pacto: " + orDash((profile.pactType() + " " + profile.pactName()).trim()));
            lines.add("Títulos: " + orDash(String.join(", ", profile.titles())));
        } else if (DynamicUiConfig.section(id).isEmpty()) {
            lines.add("Próximamente");
            lines.add("Este servidor todavía no tiene nada conectado aquí.");
        }
        for (int i = 0; i < lines.size(); i++) {
            context.centeredText(font, font.plainSubstrByWidth(lines.get(i), 320),
                    width / 2, y + 82 + i * 12, 0xFFE7E2F2);
        }
    }

    private static String orDash(String value) {
        return value.isBlank() ? "—" : value;
    }

    @Override public boolean isPauseScreen() { return false; }
}
