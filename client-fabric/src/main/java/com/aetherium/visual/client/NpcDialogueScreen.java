package com.aetherium.visual.client;

import com.aetherium.visual.client.network.NpcPayloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/** Conversación libre con un NPC: su imagen a la izquierda, el chat para escribirle a la derecha y los botones de acción debajo. */
final class NpcDialogueScreen extends Screen {
    private static final int MARGIN = 8;
    private static final int GAP = 6;
    private static final int LINE = 10;
    private static final int MAX_MESSAGES = 60;
    private static final int MAX_TEXT = 200;

    /** Un aviso del juego no lleva nombre. */
    private record Message(String speaker, String text, boolean mine) {}
    private static final String[] TABS = {"Trato", "Seguir", "Ruta", "Militar"};
    /** Milisegundos por letra al "escribir" la respuesta. */
    private static final int TYPE_SPEED = 15;

    private record Row(FormattedCharSequence text, int color) {}

    private final List<Message> messages = new ArrayList<>();
    private NpcPayloads.Dialogue data;
    private EditBox input;
    private SkinButton sendButton;
    private String draft = "";
    private boolean thinking;
    private int scroll;
    private int portraitWidth;
    private int chatX;
    private int chatWidth;
    private int chatBottom;
    private int tab;
    private int actionScroll;
    private int columns;
    private int visibleRows;
    private int gridTop;
    private int markX;
    private int markWidth;
    private long typingSince = net.minecraft.util.Util.getMillis();

    NpcDialogueScreen(NpcPayloads.Dialogue data) {
        super(Component.literal(data.name()));
        this.data = data;
        thinking = data.thinking();
        if (!data.line().isEmpty()) messages.add(new Message(data.name(), data.line(), false));
        if (!data.ai()) messages.add(new Message("", "La IA de los NPC está desactivada en este servidor. Los botones sí funcionan.", false));
    }

    int entityId() {
        return data.entityId();
    }

    void reply(NpcPayloads.Dialogue next) {
        boolean changed = !next.buttons().equals(data.buttons());
        data = next;
        thinking = next.thinking();
        if (next.mode() == NpcPayloads.NOTICE) {
            add(new Message("", next.line(), false));
        } else {
            add(new Message(next.name(), next.line(), false));
            typingSince = net.minecraft.util.Util.getMillis();
        }
        if (changed) rebuildWidgets();
    }

    private void add(Message message) {
        messages.add(message);
        if (messages.size() > MAX_MESSAGES) messages.removeFirst();
        scroll = 0;
    }

    @Override
    protected void init() {
        portraitWidth = Math.max(96, Math.min((int) (width * 0.40F), width - 200));
        chatX = MARGIN + portraitWidth + GAP;
        chatWidth = width - chatX - MARGIN;

        List<Integer> tabs = tabs();
        if (!tabs.contains(tab)) tab = tabs.isEmpty() ? 0 : tabs.getFirst();
        List<NpcPayloads.Button> actions = actions();

        visibleRows = height >= 300 ? 3 : 2;
        int arrowWidth = 18;
        int gridWidth = chatWidth - arrowWidth - GAP;
        columns = gridWidth >= 300 ? 3 : 2;
        gridTop = height - MARGIN - visibleRows * 20 - (visibleRows - 1) * 4;
        int tabTop = gridTop - 24;
        int inputTop = tabTop - 24;
        chatBottom = inputTop - GAP;

        // Caja para escribir, "Enviar" y "Adiós".
        int sendWidth = 52;
        int byeWidth = 44;
        int inputWidth = chatWidth - sendWidth - byeWidth - 8;
        input = new EditBox(font, chatX, inputTop + 1, inputWidth, 18, Component.literal("Mensaje"));
        input.setMaxLength(MAX_TEXT);
        input.setHint(Component.literal("Escribe lo que quieras..."));
        input.setValue(draft);
        input.setResponder(value -> draft = value);
        addRenderableWidget(input);
        sendButton = SkinButton.builder(Component.literal("Enviar"), button -> submit())
                .bounds(chatX + inputWidth + 4, inputTop, sendWidth, 20).build();
        addRenderableWidget(sendButton);
        addRenderableWidget(SkinButton.builder(Component.literal("Adiós"), button -> onClose())
                .bounds(chatX + chatWidth - byeWidth, inputTop, byeWidth, 20).build());
        setFocused(input);

        // Pestañas de acciones.
        int slots = Math.max(1, tabs.size());
        int tabWidth = (chatWidth - 4 * (slots - 1)) / slots;
        for (int i = 0; i < tabs.size(); i++) {
            int x = chatX + i * (tabWidth + 4);
            int target = tabs.get(i);
            if (target == tab) {
                markX = x + 6;
                markWidth = tabWidth - 12;
            }
            addRenderableWidget(SkinButton.builder(Component.literal(TABS[target]), button -> {
                tab = target;
                actionScroll = 0;
                rebuildWidgets();
            }).bounds(x, tabTop, tabWidth, 20).build());
        }

        actionScroll = Math.max(0, Math.min(actionScroll, maxScroll()));
        int buttonWidth = (gridWidth - GAP * (columns - 1)) / columns;
        for (int i = actionScroll * columns; i < Math.min(actions.size(), (actionScroll + visibleRows) * columns); i++) {
            NpcPayloads.Button action = actions.get(i);
            int cell = i - actionScroll * columns;
            addRenderableWidget(SkinButton.builder(Component.literal(action.label()), button -> {
                add(new Message("Tú", action.label(), true));
                NpcDialogueClient.send(action.id());
            }).bounds(chatX + (cell % columns) * (buttonWidth + GAP), gridTop + (cell / columns) * 24,
                    buttonWidth, 20).build());
        }

        // Flechas para desplazarse, solo si no entran todas.
        if (maxScroll() > 0) {
            int x = chatX + chatWidth - arrowWidth;
            SkinButton up = SkinButton.builder(Component.literal("▲"), button -> scrollActions(-1))
                    .bounds(x, gridTop, arrowWidth, 20).build();
            SkinButton down = SkinButton.builder(Component.literal("▼"), button -> scrollActions(1))
                    .bounds(x, gridTop + (visibleRows - 1) * 24, arrowWidth, 20).build();
            up.active = actionScroll > 0;
            down.active = actionScroll < maxScroll();
            addRenderableWidget(up);
            addRenderableWidget(down);
        }
    }

    private void submit() {
        String text = draft.trim();
        if (text.isEmpty() || thinking) return;
        if (!NpcDialogueClient.say(text)) return;
        add(new Message("Tú", text, true));
        thinking = data.ai();
        input.setValue("");
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (input.isFocused() && (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER)) {
            submit();
            return true;
        }
        return super.keyPressed(event);
    }

    /** Tras pulsar un botón se puede seguir escribiendo sin volver a la caja. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean handled = super.mouseClicked(event, doubleClick);
        setFocused(input);
        return handled;
    }

    private List<Integer> tabs() {
        return data.buttons().stream().map(NpcPayloads.Button::tab)
                .filter(t -> t >= 0 && t < TABS.length).distinct().sorted().toList();
    }

    private List<NpcPayloads.Button> actions() {
        return data.buttons().stream().filter(button -> button.tab() == tab).toList();
    }

    private int maxScroll() {
        return Math.max(0, (actions().size() + columns - 1) / columns - visibleRows);
    }

    private void scrollActions(int rows) {
        int next = Math.max(0, Math.min(actionScroll + rows, maxScroll()));
        if (next == actionScroll) return;
        actionScroll = next;
        rebuildWidgets();
    }

    @Override
    public void onClose() {
        NpcDialogueClient.send("bye");
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= chatX && mouseY < chatBottom) {
            scroll = Math.max(0, scroll + (int) Math.signum(verticalAmount) * 2);
            return true;
        }
        if (mouseX >= chatX && mouseY >= chatBottom) {
            scrollActions(-(int) Math.signum(verticalAmount));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        sendButton.active = !thinking && !draft.isBlank();
        VisualAppearance.drawBackground(context, width, height);
        context.fill(0, 0, width, height, 0x66090B15);
        BorderStyle.draw(context, 0, 0, width, height);
        panel(context, MARGIN, MARGIN, portraitWidth, height - MARGIN * 2);
        panel(context, chatX, MARGIN, chatWidth, chatBottom - MARGIN);
        // Raya bajo la pestaña abierta.
        context.fill(markX, gridTop - 3, markX + markWidth, gridTop - 1, 0xFFFFE7B0);
        portrait(context);
        chat(context);
    }

    private static void panel(GuiGraphicsExtractor context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, 0xC8101426);
        int accent = VisualAppearance.accent();
        context.fill(x, y, x + w, y + 1, accent);
        context.fill(x, y + h - 1, x + w, y + h, accent);
        context.fill(x, y + 1, x + 1, y + h - 1, accent);
        context.fill(x + w - 1, y + 1, x + w, y + h - 1, accent);
    }

    /** La imagen que el servidor tenga para este NPC; mientras no haya, el propio personaje. */
    private void portrait(GuiGraphicsExtractor context) {
        int x = MARGIN + 4;
        int y = MARGIN + 4;
        int w = portraitWidth - 8;
        int h = height - MARGIN * 2 - 8 - 48;
        RemoteAssets.Asset image = RemoteAssets.list("npc").stream()
                .filter(asset -> asset.name().equalsIgnoreCase(data.image())).findFirst().orElse(null);
        if (image != null) {
            float scale = Math.min(w / (float) image.width(), h / (float) image.height());
            int drawW = Math.max(1, Math.round(image.width() * scale));
            int drawH = Math.max(1, Math.round(image.height() * scale));
            RemoteAssets.draw(context, image, x + (w - drawW) / 2, y + (h - drawH) / 2, drawW, drawH);
        } else if (minecraft.level != null && minecraft.level.getEntity(data.entityId()) instanceof LivingEntity npc) {
            // Deja sitio arriba para el nombre que flota sobre el personaje.
            int size = (int) Math.min(w / 1.6F, h / 3.1F);
            EntityPortraitWidget.extractEntityInInventoryFollowsMouse(context, x, y, x + w, y + h, size, 0.0625F, npc);
        }
        int center = MARGIN + portraitWidth / 2;
        int plate = height - MARGIN - 50;
        context.centeredText(font, data.name(), center, plate, 0xFFFFE7B0);
        context.centeredText(font, data.title(), center, plate + 11, 0xFFB9B3D0);
        // Barra de amistad.
        int barX = MARGIN + 10;
        int barWidth = portraitWidth - 20;
        context.fill(barX, plate + 23, barX + barWidth, plate + 29, 0xFF2A2440);
        context.fill(barX, plate + 23, barX + barWidth * Math.min(100, data.friendship()) / 100, plate + 29, 0xFFE0619A);
        context.centeredText(font, data.friendshipName() + " " + data.friendship() + "/100", center, plate + 33, 0xFFF2B8D2);
    }

    private void chat(GuiGraphicsExtractor context) {
        int textWidth = chatWidth - 16;
        List<Row> rows = new ArrayList<>();
        int typed = (int) ((net.minecraft.util.Util.getMillis() - typingSince) / TYPE_SPEED);
        int lastReply = -1;
        for (int i = 0; i < messages.size(); i++)
            if (!messages.get(i).mine() && !messages.get(i).speaker().isEmpty()) lastReply = i;
        for (int index = 0; index < messages.size(); index++) {
            Message message = messages.get(index);
            String body = index == lastReply && typed < message.text().length()
                    ? message.text().substring(0, typed) : message.text();
            if (!rows.isEmpty()) rows.add(new Row(FormattedCharSequence.EMPTY, 0));
            boolean notice = message.speaker().isEmpty();
            if (!notice) rows.add(new Row(Component.literal(message.speaker()).getVisualOrderText(),
                    message.mine() ? 0xFF8FD6FF : VisualAppearance.accent()));
            for (FormattedCharSequence part : font.split(Component.literal(body), textWidth)) {
                rows.add(new Row(part, notice ? 0xFFB9B3D0 : message.mine() ? 0xFFCDE9FF : 0xFFFFFFFF));
            }
        }
        if (thinking) {
            if (!rows.isEmpty()) rows.add(new Row(FormattedCharSequence.EMPTY, 0));
            String dots = ".".repeat(1 + (int) (net.minecraft.util.Util.getMillis() / 350 % 3));
            rows.add(new Row(Component.literal(data.name() + " está pensando" + dots).getVisualOrderText(), 0xFFB9B3D0));
        }
        int visible = Math.max(1, (chatBottom - MARGIN - 12) / LINE);
        scroll = Math.min(scroll, Math.max(0, rows.size() - visible));
        int first = Math.max(0, rows.size() - visible - scroll);
        int y = MARGIN + 6;
        for (int i = first; i < Math.min(rows.size(), first + visible); i++, y += LINE) {
            context.text(font, rows.get(i).text(), chatX + 8, y, rows.get(i).color());
        }
        // Indicador de por dónde va la conversación.
        if (rows.size() > visible) {
            int track = chatBottom - MARGIN - 8;
            int thumb = Math.max(10, track * visible / rows.size());
            int top = MARGIN + 4 + (track - thumb) * first / (rows.size() - visible);
            context.fill(chatX + chatWidth - 5, top, chatX + chatWidth - 3, top + thumb, VisualAppearance.accent());
        }
    }
}
