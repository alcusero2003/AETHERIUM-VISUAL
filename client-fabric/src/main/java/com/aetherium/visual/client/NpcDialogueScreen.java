package com.aetherium.visual.client;

import com.aetherium.visual.client.network.NpcPayloads;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/** Conversación con un NPC: su imagen a la izquierda, el chat a la derecha y las acciones debajo. */
final class NpcDialogueScreen extends Screen {
    private static final int MARGIN = 8;
    private static final int GAP = 6;
    private static final int LINE = 10;
    private static final int MAX_MESSAGES = 60;

    private record Message(String speaker, String text, boolean mine) {}
    private record Row(FormattedCharSequence text, int color) {}

    private final List<Message> messages = new ArrayList<>();
    private NpcPayloads.Dialogue data;
    private int scroll;
    private int portraitWidth;
    private int chatX;
    private int chatWidth;
    private int chatBottom;

    NpcDialogueScreen(NpcPayloads.Dialogue data) {
        super(Component.literal(data.name()));
        this.data = data;
        messages.add(new Message(data.name(), data.line(), false));
    }

    int entityId() {
        return data.entityId();
    }

    void reply(NpcPayloads.Dialogue next) {
        boolean changed = !next.buttons().equals(data.buttons());
        data = next;
        add(new Message(next.name(), next.line(), false));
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

        List<NpcPayloads.Button> actions = data.buttons();
        int total = actions.size() + 1; // más "Adiós"
        int columns = chatWidth >= 300 ? 3 : 2;
        int rows = (total + columns - 1) / columns;
        int buttonWidth = (chatWidth - GAP * (columns - 1)) / columns;
        int top = height - MARGIN - rows * 20 - (rows - 1) * 4;
        chatBottom = top - GAP;
        for (int i = 0; i < total; i++) {
            int x = chatX + (i % columns) * (buttonWidth + GAP);
            int y = top + (i / columns) * 24;
            if (i < actions.size()) {
                NpcPayloads.Button action = actions.get(i);
                addRenderableWidget(SkinButton.builder(Component.literal(action.label()), button -> {
                    add(new Message("Tú", action.label(), true));
                    NpcDialogueClient.send(action.id());
                }).bounds(x, y, buttonWidth, 20).build());
            } else {
                addRenderableWidget(SkinButton.builder(Component.literal("Adiós"), button -> onClose())
                        .bounds(x, y, buttonWidth, 20).build());
            }
        }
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
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        VisualAppearance.drawBackground(context, width, height);
        context.fill(0, 0, width, height, 0x66090B15);
        BorderStyle.draw(context, 0, 0, width, height);
        panel(context, MARGIN, MARGIN, portraitWidth, height - MARGIN * 2);
        panel(context, chatX, MARGIN, chatWidth, chatBottom - MARGIN);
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
        int h = height - MARGIN * 2 - 8 - 24;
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
        int plate = height - MARGIN - 26;
        context.centeredText(font, data.name(), MARGIN + portraitWidth / 2, plate, 0xFFFFE7B0);
        context.centeredText(font, data.title(), MARGIN + portraitWidth / 2, plate + 12, 0xFFB9B3D0);
    }

    private void chat(GuiGraphicsExtractor context) {
        int textWidth = chatWidth - 16;
        List<Row> rows = new ArrayList<>();
        for (Message message : messages) {
            if (!rows.isEmpty()) rows.add(new Row(FormattedCharSequence.EMPTY, 0));
            rows.add(new Row(Component.literal(message.speaker()).getVisualOrderText(),
                    message.mine() ? 0xFF8FD6FF : VisualAppearance.accent()));
            for (FormattedCharSequence part : font.split(Component.literal(message.text()), textWidth)) {
                rows.add(new Row(part, message.mine() ? 0xFFCDE9FF : 0xFFFFFFFF));
            }
        }
        int visible = Math.max(1, (chatBottom - MARGIN - 12) / LINE);
        scroll = Math.min(scroll, Math.max(0, rows.size() - visible));
        int first = Math.max(0, rows.size() - visible - scroll);
        int y = MARGIN + 6;
        for (int i = first; i < Math.min(rows.size(), first + visible); i++, y += LINE) {
            context.text(font, rows.get(i).text(), chatX + 8, y, rows.get(i).color());
        }
    }
}
