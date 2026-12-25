package com.aetherium.visual.client;

import com.aetherium.visual.client.network.GamePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

/** Elección de raza o clase con el catálogo de CHARACTERS. */
public final class CharacterScreen extends DataScreen {
    private final boolean race;
    private String search = "";
    private int page;
    private GameData.Option selected;
    private boolean confirming;
    private TextFieldWidget field;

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
        field = new TextFieldWidget(textRenderer, 12, 26, listWidth, 16, Text.literal("Buscar"));
        field.setPlaceholder(Text.literal("Buscar..."));
        field.setText(search);
        field.setChangedListener(value -> {
            if (value.equals(search)) return;
            search = value;
            page = 0;
            clearAndInit();
            setFocused(field);
        });
        addDrawableChild(field);

        List<GameData.Option> options = matches();
        int perPage = Math.max(1, (height - 82) / 20);
        int pages = Math.max(1, (options.size() + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        for (int i = page * perPage; i < Math.min(options.size(), (page + 1) * perPage); i++) {
            GameData.Option option = options.get(i);
            addDrawableChild(ButtonWidget.builder(Text.literal(option.name()), b -> {
                selected = option;
                confirming = false;
                clearAndInit();
            }).dimensions(12, 46 + (i - page * perPage) * 20, listWidth, 18).build());
        }
        ButtonWidget previous = ButtonWidget.builder(Text.literal("<"), b -> { page--; clearAndInit(); })
                .dimensions(12, height - 28, 24, 20).build();
        previous.active = page > 0;
        ButtonWidget next = ButtonWidget.builder(Text.literal(">"), b -> { page++; clearAndInit(); })
                .dimensions(40, height - 28, 24, 20).build();
        next.active = page < pages - 1;
        addDrawableChild(previous);
        addDrawableChild(next);

        GameData.Character character = GameData.character;
        if (selected != null && character != null && character.canSelect()
                && !selected.id().equals(race ? character.raceId() : character.classId())) {
            addDrawableChild(ButtonWidget.builder(Text.literal(confirming ? "Confirmar" : "Elegir"), b -> {
                if (!confirming) {
                    confirming = true;
                } else if (ClientPlayNetworking.canSend(GamePayloads.CharacterSelect.ID)) {
                    ClientPlayNetworking.send(new GamePayloads.CharacterSelect(
                            (race ? "race:" : "class:") + selected.id()));
                    confirming = false;
                }
                clearAndInit();
            }).dimensions(listWidth + 26, height - 52, 96, 20).build());
        }
        addFooter();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = Math.max(130, width / 3) + 26;
        int wrap = width - x - 14;
        GameData.Character character = GameData.character;
        if (character == null) {
            paragraph(context, "Esperando datos del servidor...", x, 30, wrap, 0xFFAAA4C0);
            return;
        }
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
