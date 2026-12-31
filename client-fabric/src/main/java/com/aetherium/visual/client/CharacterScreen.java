package com.aetherium.visual.client;

import com.aetherium.visual.client.network.GamePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.Locale;

/** Elección de raza o clase con el catálogo de CHARACTERS. */
public final class CharacterScreen extends DataScreen {
    private final boolean race;
    private String search = "";
    private int page;
    private GameData.Option selected;
    private boolean confirming;
    private EditBox field;

    CharacterScreen(Screen parent, boolean race) {
        super(parent, race ? "races" : "classes", race ? "Razas" : "Clases");
        this.race = race;
    }

    private List<GameData.Option> matches() {
        String wanted = search.toLowerCase(Locale.ROOT);
        return (race ? GameData.races : GameData.classes).stream()
                .filter(option -> option.name().toLowerCase(Locale.ROOT).contains(wanted)).toList();
    }

    @Override
    protected void init() {
        int listWidth = Math.max(130, width / 3);
        field = new EditBox(font, 12, 26, listWidth, 16, Component.literal("Buscar"));
        field.setHint(Component.literal("Buscar..."));
        field.setValue(search);
        field.setResponder(value -> {
            if (value.equals(search)) return;
            search = value;
            page = 0;
            rebuildWidgets();
            setFocused(field);
        });
        addRenderableWidget(field);

        List<GameData.Option> options = matches();
        int perPage = Math.max(1, (height - 82) / 20);
        int pages = Math.max(1, (options.size() + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        for (int i = page * perPage; i < Math.min(options.size(), (page + 1) * perPage); i++) {
            GameData.Option option = options.get(i);
            addRenderableWidget(Button.builder(Component.literal(option.name()), b -> {
                selected = option;
                confirming = false;
                rebuildWidgets();
            }).bounds(12, 46 + (i - page * perPage) * 20, listWidth, 18).build());
        }
        Button previous = Button.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); })
                .bounds(12, height - 28, 24, 20).build();
        previous.active = page > 0;
        Button next = Button.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); })
                .bounds(40, height - 28, 24, 20).build();
        next.active = page < pages - 1;
        addRenderableWidget(previous);
        addRenderableWidget(next);

        GameData.Character character = GameData.character;
        if (selected != null && character != null && character.canSelect()
                && !selected.id().equals(race ? character.raceId() : character.classId())) {
            addRenderableWidget(Button.builder(Component.literal(confirming ? "Confirmar" : "Elegir"), b -> {
                if (!confirming) {
                    confirming = true;
                } else if (ClientPlayNetworking.canSend(GamePayloads.CharacterSelect.ID)) {
                    ClientPlayNetworking.send(new GamePayloads.CharacterSelect(
                            (race ? "race:" : "class:") + selected.id()));
                    confirming = false;
                }
                rebuildWidgets();
            }).bounds(listWidth + 26, height - 52, 96, 20).build());
        }
        addFooter();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        super.extractRenderState(context);
        int x = Math.max(130, width / 3) + 26;
        int wrap = width - x - 14;
        GameData.Character character = GameData.character;
        if (character == null) {
            paragraph(context, waitingText("Esperando datos del servidor...",
                    ClientPlayNetworking.canSend(GamePayloads.CharacterRequest.ID)), x, 30, wrap, 0xFFAAA4C0);
            return;
        }
        stopWaiting();
        String current = race ? character.raceName() : character.className();
        int y = paragraph(context, "Actual: " + current, x, 30, wrap, VisualAppearance.accent()) + 8;
        if (selected == null) {
            paragraph(context, "Elige una opción de la lista para ver sus detalles.", x, y, wrap, 0xFFAAA4C0);
            return;
        }
        y = paragraph(context, selected.name(), x, y, wrap, 0xFFFFFFFF) + 4;
        y = paragraph(context, selected.description(), x, y, wrap, 0xFFE7E2F2) + 6;
        y = paragraph(context, (race ? "Bonificación: " : "Categoría: ") + selected.detail(), x, y, wrap, 0xFF9BE8A8);
        y = paragraph(context, "Pasiva: " + selected.passive(), x, y, wrap, 0xFF9BE8A8) + 6;
        if (confirming) {
            paragraph(context, race ? "Pulsa Confirmar para cambiar de raza."
                    : "Cambiar de clase borra tus ranuras de habilidades y especialización.", x, y, wrap, 0xFFFFB070);
        }
    }
}
