package com.aetherium.visual.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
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
    private static final int W = 318;
    private static final int H = 176;
    private static final int SLOT_FILL = 0xFF231A3A;
    private static final int SLOT_EDGE = 0xFF6D5A9C;
    private static final String[] EXTRA_NAMES = {"Anillo", "Capa, élitros o alas", "Gema", "Gema", "Gema", "Gema", "Gema"};
    private static final String[] GHOSTS = {"gold_nugget", "elytra", "amethyst_shard", "amethyst_shard",
            "amethyst_shard", "amethyst_shard", "amethyst_shard"};

    private final EffectsInInventory effects;

    RpgInventoryScreen(Player player) {
        super(player.inventoryMenu, player.getInventory(), Component.literal("Inventario"), W, H);
        this.effects = new EffectsInInventory(this);
    }

    /** En creativo se abre el inventario de Minecraft, que tiene el catálogo de objetos. */
    static void open(Minecraft client) {
        if (client.player == null) return;
        client.gui.setScreen(client.player.hasInfiniteMaterials()
                ? new InventoryScreen(client.player) : new RpgInventoryScreen(client.player));
    }

    /** Posición del objeto dentro del panel según el número de ranura del inventario. */
    private static int[] position(int index) {
        if (index == 0) return new int[] {236, 35};
        if (index <= 4) return new int[] {172 + (index - 1) % 2 * 18, 26 + (index - 1) / 2 * 18};
        if (index <= 8) return new int[] {10, 26 + (index - 5) * 20};
        if (index <= 35) return new int[] {146 + (index - 9) % 9 * 18, 88 + (index - 9) / 9 * 18};
        if (index <= 44) return new int[] {146 + (index - 36) * 18, 150};
        return new int[] {118, 26};
    }

    private static int[] extraPosition(int slot) {
        if (slot == 0) return new int[] {118, 66};
        if (slot == 1) return new int[] {118, 46};
        return new int[] {22 + (slot - 2) * 20, 122};
    }

    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : menu.slots) {
            int[] at = position(slot.index);
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos + at[0] - slot.x,
                    topPos + at[1] - slot.y, SlotWidget.defaultTooltip(minecraft)));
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
        addRenderableWidget(Button.builder(Component.literal("Clásico"), button ->
                        minecraft.gui.setScreen(new InventoryScreen(minecraft.player)))
                .bounds(leftPos + 8, topPos + 148, 60, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Menú"), button -> {
            onClose();
            minecraft.gui.setScreen(new MainMenuScreen());
        }).bounds(leftPos + 72, topPos + 148, 60, 18).build());
        ExtraSlots.click(-1);
    }

    @Override
    protected void containerTick() {
        if (minecraft.player != null && minecraft.player.hasInfiniteMaterials()) {
            minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
        }
    }

    private int extraAt(double mouseX, double mouseY) {
        for (int i = 0; i < ExtraSlots.COUNT; i++) {
            int[] at = extraPosition(i);
            double x = mouseX - leftPos - at[0];
            double y = mouseY - topPos - at[1];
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

    private void box(GuiGraphicsExtractor context, int[] at) {
        int x = leftPos + at[0] - 1;
        int y = topPos + at[1] - 1;
        context.fill(x, y, x + 18, y + 18, SLOT_FILL);
        context.outline(x, y, 18, 18, SLOT_EDGE);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        super.extractBackground(context);
        int x = leftPos;
        int y = topPos;
        int accent = VisualAppearance.accent();
        context.fill(x, y, x + W, y + H, 0xF2120D20);
        context.outline(x, y, W, H, accent);
        context.outline(x + 2, y + 2, W - 4, H - 4, 0x66FFFFFF & accent);
        context.fill(x + 139, y + 8, x + 140, y + H - 8, SLOT_EDGE);

        context.fill(x + 30, y + 23, x + 113, y + 105, 0xFF1C1532);
        context.outline(x + 30, y + 23, 83, 82, accent);
        if (minecraft.player != null) {
            EntityPortraitWidget.extractEntityInInventoryFollowsMouse(context, x + 31, y + 24, x + 112, y + 104,
                    34.0F, 0.0625F, minecraft.player);
        }

        for (Slot slot : menu.slots) box(context, position(slot.index));
        context.outline(x + 234, y + 33, 20, 20, accent);
        context.text(font, "→", x + 215, y + 40, accent);

        boolean available = ExtraSlots.available();
        for (int i = 0; i < ExtraSlots.COUNT; i++) {
            int[] at = extraPosition(i);
            box(context, at);
            context.outline(x + at[0] - 1, y + at[1] - 1, 18, 18, accent);
            ItemStack stack = available ? ExtraSlots.get(i) : ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                context.item(stack, x + at[0], y + at[1]);
                context.itemDecorations(font, stack, x + at[0], y + at[1]);
            } else {
                Identifier ghost = Identifier.fromNamespaceAndPath("minecraft", GHOSTS[i]);
                context.item(new ItemStack(BuiltInRegistries.ITEM.getValue(ghost)), x + at[0], y + at[1]);
                context.fill(x + at[0], y + at[1], x + at[0] + 16, y + at[1] + 16, 0xC0231A3A);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor context) {
        int accent = VisualAppearance.accent();
        context.text(font, "EQUIPO", 9, 9, accent);
        context.text(font, "GEMAS", 56, 110, accent);
        context.text(font, "FABRICACIÓN", 146, 9, accent);
        context.text(font, "MOCHILA", 146, 75, accent);
        context.text(font, "Barra rápida", 146, 140, 0xFFAAA4C0);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        effects.extractRenderState(context);
        super.extractRenderState(context);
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
