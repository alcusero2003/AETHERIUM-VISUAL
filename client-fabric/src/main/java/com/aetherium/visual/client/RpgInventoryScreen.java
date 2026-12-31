package com.aetherium.visual.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Inventario estilo RPG. Usa las mismas ranuras del inventario de Minecraft (solo cambia dónde se
 * dibujan) y agrega anillo, capa y 5 gemas, que guarda el servidor.
 */
public final class RpgInventoryScreen extends AbstractContainerScreen<InventoryMenu> {
    private static final int MARGIN = 6;
    private static final int TOP = 22;
    private static final int SLOT_FILL = 0xFF231A3A;
    private static final int SLOT_EDGE = 0xFF6D5A9C;
    private static final String[] EXTRA_NAMES = {"Anillo", "Capa, élitros o alas", "Gema", "Gema", "Gema", "Gema", "Gema"};
    private static final String[] GHOSTS = {"gold_nugget", "elytra", "amethyst_shard", "amethyst_shard",
            "amethyst_shard", "amethyst_shard", "amethyst_shard"};

    /** Posiciones en pantalla, calculadas según el tamaño de la ventana. */
    private final int[][] slotAt = new int[46][2];
    private final int[][] extraAt = new int[ExtraSlots.COUNT][2];
    private int leftWidth;
    private int rightX;
    private int rightWidth;
    private int bottom;
    private int modelX;
    private int modelWidth;
    private int modelTop;
    private int modelBottom;
    private int gemsLabelY;
    private int craftLabelY;
    private int arrowX;
    private int bagLabelY;
    private int barLabelY;
    private int bagX;
    private boolean capturingKey;
    private String keyMessage = "";
    private SkinButton keyButton;

    RpgInventoryScreen(Player player) {
        super(player.inventoryMenu, player.getInventory(), Component.literal("Inventario"), 318, 176);
    }

    /** En creativo se abre el inventario de Minecraft, que tiene el catálogo de objetos. */
    static void open(Minecraft client) {
        if (client.player == null) return;
        client.gui.setScreen(client.player.hasInfiniteMaterials()
                ? new InventoryScreen(client.player) : new RpgInventoryScreen(client.player));
    }

    private static void set(int[] at, int x, int y) {
        at[0] = x;
        at[1] = y;
    }

    /** Dos paneles que ocupan toda la pantalla: equipo a la izquierda, mochila a la derecha. */
    private void layout() {
        leftWidth = Math.max(128, Math.min((width - 18) * 44 / 100, width - 18 - 176));
        rightX = MARGIN * 2 + leftWidth;
        rightWidth = width - rightX - MARGIN;
        bottom = height - 28;

        int armorX = MARGIN + 8;
        int sideX = MARGIN + leftWidth - 24;
        modelTop = TOP + 16;
        gemsLabelY = bottom - 36;
        modelBottom = gemsLabelY - 5;
        modelX = armorX + 21;
        modelWidth = sideX - 4 - modelX;
        int armorPitch = Math.max(20, Math.min(36, (modelBottom - modelTop) / 4));
        int armorTop = modelTop + (modelBottom - modelTop - (armorPitch * 3 + 16)) / 2;
        for (int i = 0; i < 4; i++) set(slotAt[5 + i], armorX, armorTop + i * armorPitch);
        set(slotAt[45], sideX, armorTop);
        set(extraAt[1], sideX, armorTop + armorPitch);
        set(extraAt[0], sideX, armorTop + armorPitch * 2);
        int gemPitch = Math.max(20, Math.min(30, (leftWidth - 12) / 5));
        int gemX = MARGIN + (leftWidth - (gemPitch * 4 + 16)) / 2;
        for (int i = 0; i < 5; i++) set(extraAt[2 + i], gemX + i * gemPitch, gemsLabelY + 12);

        int panel = bottom - TOP;
        int pitch = Math.max(18, Math.min(24, Math.min((rightWidth - 12) / 9, (panel - 44) / 6)));
        int gridWidth = pitch * 8 + 16;
        bagX = rightX + (rightWidth - gridWidth) / 2;
        craftLabelY = TOP + Math.max(4, (panel - (pitch * 6 + 36)) / 2);
        int craftY = craftLabelY + 11;
        int craftX = rightX + rightWidth / 2 - (pitch * 2 + 40) / 2;
        for (int i = 0; i < 4; i++) set(slotAt[1 + i], craftX + i % 2 * pitch, craftY + i / 2 * pitch);
        arrowX = craftX + pitch * 2 + 5;
        set(slotAt[0], craftX + pitch * 2 + 20, craftY + pitch / 2);
        bagLabelY = craftY + pitch * 2 + 3;
        int bagY = bagLabelY + 11;
        for (int i = 0; i < 27; i++) set(slotAt[9 + i], bagX + i % 9 * pitch, bagY + i / 9 * pitch);
        barLabelY = bagY + pitch * 3 + 2;
        for (int i = 0; i < 9; i++) set(slotAt[36 + i], bagX + i * pitch, barLabelY + 11);
    }

    @Override
    protected void updateSlotWidgets() {
        leftPos = 0;
        topPos = 0;
        layout();
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : menu.slots) {
            int[] at = slotAt[slot.index];
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, at[0] - slot.x, at[1] - slot.y,
                    SlotWidget.defaultTooltip(minecraft)));
        }
        setSlotWidgets(widgets);
    }

    @Override
    public void updateScreenPositions() {
        updateSlotWidgets();
    }

    @Override
    protected void init() {
        super.init();
        capturingKey = false;
        int y = height - 24;
        addRenderableWidget(SkinButton.builder(Component.literal("Menú"), button -> {
            onClose();
            minecraft.gui.setScreen(new MainMenuScreen());
        }).bounds(MARGIN, y, 70, 20).build());
        int keyWidth = Math.min(170, width - 2 * (MARGIN + 76));
        keyButton = SkinButton.builder(keyLabel(), button -> {
            capturingKey = true;
            keyMessage = "Pulsa la tecla nueva (Esc cancela). La E no se puede usar.";
            button.setMessage(Component.literal("Pulsa una tecla..."));
        }).bounds((width - keyWidth) / 2, y, keyWidth, 20).build();
        addRenderableWidget(keyButton);
        addRenderableWidget(SkinButton.builder(Component.literal("Volver"), button -> onClose())
                .bounds(width - MARGIN - 70, y, 70, 20).build());
        ExtraSlots.click(-1);
    }

    private static Component keyLabel() {
        return Component.literal("Tecla: ").append(InventoryKey.mapping().getTranslatedKeyMessage());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (capturingKey) {
            if (event.key() != InputConstants.KEY_ESCAPE) {
                String problem = InventoryKey.change(minecraft, event);
                if (problem != null) {
                    keyMessage = problem;
                    return true;
                }
            }
            capturingKey = false;
            keyMessage = "";
            keyButton.setMessage(keyLabel());
            return true;
        }
        if (InventoryKey.mapping().matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    /** Solo los bordes de la pantalla cuentan como "fuera", para tirar un objeto. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY) {
        return mouseX < MARGIN || mouseX >= width - MARGIN || mouseY < TOP;
    }

    @Override
    protected void containerTick() {
        if (minecraft.player != null && minecraft.player.hasInfiniteMaterials()) {
            minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
        }
    }

    private int extraAt(double mouseX, double mouseY) {
        for (int i = 0; i < ExtraSlots.COUNT; i++) {
            double x = mouseX - extraAt[i][0];
            double y = mouseY - extraAt[i][1];
            if (x >= -1 && x < 17 && y >= -1 && y < 17) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int extra = extraAt(event.x(), event.y());
        if (extra >= 0) {
            ExtraSlots.click(extra);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return extraAt(event.x(), event.y()) >= 0 || super.mouseReleased(event);
    }

    private void box(GuiGraphicsExtractor context, int[] at, int edge) {
        context.fill(at[0] - 1, at[1] - 1, at[0] + 17, at[1] + 17, SLOT_FILL);
        context.outline(at[0] - 1, at[1] - 1, 18, 18, edge);
    }

    private void panel(GuiGraphicsExtractor context, int x, int w, int accent) {
        context.fill(x, TOP, x + w, bottom, 0xD9120D20);
        context.outline(x, TOP, w, bottom - TOP, accent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        int accent = VisualAppearance.accent();
        VisualAppearance.drawBackground(context, width, height);
        context.fill(0, 0, width, height, 0x99090B15);
        BorderStyle.draw(context, 0, 0, width, height);
        panel(context, MARGIN, leftWidth, accent);
        panel(context, rightX, rightWidth, accent);

        context.fill(modelX, modelTop, modelX + modelWidth, modelBottom, 0xCC1C1532);
        context.outline(modelX, modelTop, modelWidth, modelBottom - modelTop, accent);
        if (minecraft.player != null) {
            float size = Math.min((modelBottom - modelTop) * 0.42F, modelWidth * 0.6F);
            EntityPortraitWidget.extractEntityInInventoryFollowsMouse(context, modelX + 1, modelTop + 1,
                    modelX + modelWidth - 1, modelBottom - 1, size, 0.0625F, minecraft.player);
        }

        for (Slot slot : menu.slots) box(context, slotAt[slot.index], SLOT_EDGE);
        context.outline(slotAt[0][0] - 2, slotAt[0][1] - 2, 20, 20, accent);
        context.text(font, "→", arrowX, slotAt[0][1] + 4, accent);

        boolean available = ExtraSlots.available();
        for (int i = 0; i < ExtraSlots.COUNT; i++) {
            int x = extraAt[i][0];
            int y = extraAt[i][1];
            box(context, extraAt[i], accent);
            ItemStack stack = available ? ExtraSlots.get(i) : ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                context.item(stack, x, y);
                context.itemDecorations(font, stack, x, y);
            } else {
                Identifier ghost = Identifier.fromNamespaceAndPath("minecraft", GHOSTS[i]);
                context.item(new ItemStack(BuiltInRegistries.ITEM.getValue(ghost)), x, y);
                context.fill(x, y, x + 16, y + 16, 0xC0231A3A);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor context) {
        int accent = VisualAppearance.accent();
        context.centeredText(font, "INVENTARIO", width / 2, 8, accent);
        context.centeredText(font, "EQUIPO", MARGIN + leftWidth / 2, TOP + 5, accent);
        context.centeredText(font, "GEMAS", MARGIN + leftWidth / 2, gemsLabelY, accent);
        context.centeredText(font, "FABRICACIÓN", rightX + rightWidth / 2, craftLabelY, accent);
        context.text(font, "MOCHILA", bagX, bagLabelY, accent);
        context.text(font, "Barra rápida", bagX, barLabelY, 0xFFAAA4C0);
        effects(context);
    }

    /** Los efectos activos, arriba a la izquierda (la pantalla no deja sitio al costado). */
    private void effects(GuiGraphicsExtractor context) {
        if (minecraft.player == null) return;
        StringBuilder text = new StringBuilder();
        for (var effect : minecraft.player.getActiveEffects()) {
            if (!text.isEmpty()) text.append(", ");
            text.append(effect.getEffect().value().getDisplayName().getString());
            if (effect.getAmplifier() > 0) text.append(' ').append(effect.getAmplifier() + 1);
        }
        context.text(font, font.plainSubstrByWidth(text.toString(), width / 2 - 46), MARGIN + 2, 8, 0xFF9FD8FF);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        super.extractRenderState(context);
        if (!keyMessage.isEmpty()) {
            int textWidth = font.width(keyMessage);
            context.fill(width / 2 - textWidth / 2 - 4, height - 40, width / 2 + textWidth / 2 + 4, height - 28,
                    0xF0120D20);
            context.centeredText(font, keyMessage, width / 2, height - 38, 0xFFFFE7B0);
        }
        int extra = extraAt(context.mouseX(), context.mouseY());
        if (extra < 0 || !menu.getCarried().isEmpty()) return;
        ItemStack stack = ExtraSlots.get(extra);
        if (!ExtraSlots.available()) {
            context.setTooltipForNextFrame(font, Component.literal(EXTRA_NAMES[extra]
                    + ": el servidor no la tiene activada"), context.mouseX(), context.mouseY());
        } else if (stack.isEmpty()) {
            context.setTooltipForNextFrame(font, Component.literal(EXTRA_NAMES[extra]),
                    context.mouseX(), context.mouseY());
        } else {
            context.setTooltipForNextFrame(font, stack, context.mouseX(), context.mouseY());
        }
    }
}
