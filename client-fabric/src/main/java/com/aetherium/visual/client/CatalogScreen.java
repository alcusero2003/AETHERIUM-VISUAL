package com.aetherium.visual.client;

import com.aetherium.visual.client.network.EconomyPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tienda general: el catálogo completo de AetheriumEconomy, con categorías y buscador. */
public final class CatalogScreen extends DataScreen {
    private static final int[] AMOUNTS = {1, 8, 16, 64};
    private static final String[] IDS = {"TODO", "BLOQUES", "DECORACION", "MINERALES", "COMIDA",
            "ARMADURA", "HERRAMIENTAS", "COMBATE", "REDSTONE", "TRANSPORTE", "OTROS"};
    private static final String[] LABELS = {"Todo", "Bloques", "Decor.", "Minerales", "Comida",
            "Armadura", "Herram.", "Combate", "Redstone", "Transp.", "Otros"};
    private static final int CARD_H = 40;

    private String category = "TODO";
    private String search = "";
    private int amount;
    private int page;
    private int seenVersion = -1;
    private List<Entry> visible = List.of();
    private EditBox searchField;

    private record Entry(EconomyPayloads.Offer offer, ItemStack stack, String name) {}

    CatalogScreen(Screen parent) {
        super(parent, "shop", "Tienda general");
    }

    @Override
    protected String artwork() {
        return "shop";
    }

    private static ItemStack stack(String material) {
        Identifier id = Identifier.tryParse(material.toLowerCase(Locale.ROOT));
        if (id == null) return ItemStack.EMPTY;
        var item = BuiltInRegistries.ITEM.getValue(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static boolean any(String name, String... parts) {
        for (String part : parts) if (name.contains(part)) return true;
        return false;
    }

    private static boolean mineral(String n) {
        return n.endsWith("_ORE") || n.endsWith("_INGOT") || n.endsWith("_NUGGET") || n.startsWith("RAW_")
                || n.equals("DIAMOND") || n.equals("EMERALD") || n.equals("COAL") || n.equals("CHARCOAL")
                || n.equals("LAPIS_LAZULI") || n.equals("QUARTZ") || n.equals("REDSTONE")
                || n.equals("AMETHYST_SHARD") || n.equals("ANCIENT_DEBRIS") || n.equals("NETHERITE_SCRAP")
                || n.matches("(COAL|IRON|GOLD|DIAMOND|EMERALD|LAPIS|REDSTONE|NETHERITE|QUARTZ|COPPER|RAW_.+|AMETHYST)_BLOCK");
    }

    private static boolean armor(String n) {
        return n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE") || n.endsWith("_LEGGINGS")
                || n.endsWith("_BOOTS") || n.endsWith("_ARMOR") || n.equals("ELYTRA") || n.equals("SHIELD");
    }

    private static boolean tool(String n) {
        return n.endsWith("_PICKAXE") || n.endsWith("_AXE") || n.endsWith("_SHOVEL") || n.endsWith("_HOE")
                || any(n, "SHEARS", "FISHING_ROD", "FLINT_AND_STEEL", "COMPASS", "SPYGLASS", "BUCKET")
                || n.equals("BRUSH") || n.equals("CLOCK") || n.equals("LEAD");
    }

    private static boolean combat(String n) {
        return n.endsWith("_SWORD") || n.endsWith("_SPEAR") || n.equals("BOW") || n.equals("CROSSBOW")
                || n.equals("TRIDENT") || n.equals("MACE") || n.endsWith("ARROW") || n.equals("SHIELD")
                || n.equals("TOTEM_OF_UNDYING");
    }

    private static boolean redstone(String n) {
        return any(n, "REDSTONE", "REPEATER", "COMPARATOR", "OBSERVER", "PISTON", "HOPPER", "DISPENSER",
                "DROPPER", "DAYLIGHT", "TRIPWIRE", "SCULK_SENSOR", "PRESSURE_PLATE", "CRAFTER", "COPPER_BULB")
                || n.equals("LEVER") || n.equals("TARGET") || n.equals("TNT") || n.endsWith("_BUTTON");
    }

    private static boolean transport(String n) {
        return n.endsWith("BOAT") || n.endsWith("RAFT") || n.endsWith("MINECART") || n.endsWith("RAIL")
                || n.equals("SADDLE") || n.equals("ELYTRA") || n.endsWith("_HARNESS");
    }

    private static boolean decoration(String n) {
        return any(n, "FLOWER", "TULIP", "ORCHID", "ALLIUM", "AZALEA", "BANNER", "CARPET", "CANDLE",
                "PAINTING", "_POT", "_HEAD", "SKULL", "LANTERN", "TORCH", "_BED", "GLASS", "_SIGN",
                "CORAL", "LEAVES", "SAPLING", "VINE", "ITEM_FRAME", "ARMOR_STAND", "CHAIN", "_DYE",
                "GLAZED", "POPPY", "DANDELION", "DAISY", "FERN", "PETALS", "PUMPKIN_LANTERN", "JACK_O");
    }

    static boolean matches(String category, String material, ItemStack stack) {
        boolean block = stack.getItem() instanceof BlockItem;
        return switch (category) {
            case "MINERALES" -> mineral(material);
            case "COMIDA" -> stack.has(DataComponents.FOOD) || material.equals("CAKE");
            case "ARMADURA" -> armor(material);
            case "HERRAMIENTAS" -> tool(material);
            case "COMBATE" -> combat(material);
            case "REDSTONE" -> redstone(material);
            case "TRANSPORTE" -> transport(material);
            case "DECORACION" -> decoration(material);
            case "BLOQUES" -> block && !decoration(material) && !redstone(material) && !transport(material)
                    && !stack.has(DataComponents.FOOD);
            case "OTROS" -> {
                for (String id : IDS) {
                    if (!id.equals("TODO") && !id.equals("OTROS") && matches(id, material, stack)) yield false;
                }
                yield true;
            }
            default -> true;
        };
    }

    private void filter() {
        String wanted = search.strip().toLowerCase(Locale.ROOT);
        List<Entry> result = new ArrayList<>();
        for (EconomyPayloads.Offer offer : EconomyClient.catalog.values()) {
            ItemStack stack = stack(offer.material());
            if (stack.isEmpty() || !matches(category, offer.material(), stack)) continue;
            String name = stack.getHoverName().getString();
            if (!wanted.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(wanted)
                    && !offer.material().toLowerCase(Locale.ROOT).replace('_', ' ').contains(wanted)) continue;
            result.add(new Entry(offer, stack, name));
        }
        visible = result;
        seenVersion = EconomyClient.catalogVersion;
    }

    private int tabColumns() {
        return Math.min(IDS.length, Math.max(4, (width - 20) / 58));
    }

    private int tabRows() {
        return (IDS.length + tabColumns() - 1) / tabColumns();
    }

    private int searchTop() {
        return 24 + tabRows() * 18;
    }

    private int gridTop() {
        return searchTop() + 22;
    }

    private int columns() {
        return Math.max(1, (width - 16) / 152);
    }

    private int cardWidth() {
        return (width - 16 - (columns() - 1) * 4) / columns();
    }

    private int rows() {
        return Math.max(1, (height - gridTop() - 44) / (CARD_H + 3));
    }

    private int perPage() {
        return columns() * rows();
    }

    private int pages() {
        return Math.max(1, (visible.size() + perPage() - 1) / perPage());
    }

    @Override
    protected void init() {
        filter();
        page = Math.max(0, Math.min(page, pages() - 1));
        int tabs = tabColumns();
        int tabW = (width - 20 - (tabs - 1) * 2) / tabs;
        for (int i = 0; i < IDS.length; i++) {
            String id = IDS[i];
            SkinButton tab = SkinButton.builder(Component.literal(LABELS[i]), b -> {
                category = id;
                page = 0;
                rebuildWidgets();
            }).bounds(10 + (i % tabs) * (tabW + 2), 22 + (i / tabs) * 18, tabW, 16).build();
            tab.active = !category.equals(id);
            addRenderableWidget(tab);
        }

        searchField = new EditBox(font, 10, searchTop(), Math.min(150, width / 3), 18, Component.literal("Buscar"));
        searchField.setMaxLength(40);
        searchField.setValue(search);
        searchField.setHint(Component.literal("Buscar..."));
        searchField.setResponder(value -> {
            if (value.equals(search)) return;
            search = value;
            page = 0;
            rebuildWidgets();
            setFocused(searchField);
        });
        addRenderableWidget(searchField);

        int x = 14 + Math.min(150, width / 3);
        int buttonW = Math.max(46, Math.min(70, (width - x - 10) / 4 - 3));
        String[] names = {"Carrito", "Favoritos", "Historial"};
        String[] commands = {"tienda carrito", "tienda favoritos", "tienda historial"};
        for (int i = 0; i < names.length; i++) {
            String command = commands[i];
            addRenderableWidget(SkinButton.builder(Component.literal(names[i]), b -> EconomyClient.command(command))
                    .bounds(x + i * (buttonW + 3), searchTop(), buttonW, 18).build());
        }
        addRenderableWidget(SkinButton.builder(Component.literal("Reclamar"), b -> {
            Sounds.play("ui.buy");
            EconomyClient.command("tienda reclamar");
        }).bounds(x + 3 * (buttonW + 3), searchTop(), buttonW, 18).build());

        int w = cardWidth();
        int start = page * perPage();
        for (int i = start; i < Math.min(visible.size(), start + perPage()); i++) {
            Entry entry = visible.get(i);
            int n = i - start;
            int cardX = 8 + (n % columns()) * (w + 4);
            int cardY = gridTop() + (n / columns()) * (CARD_H + 3);
            int quantity = quantity(entry);
            SkinButton buy = SkinButton.builder(Component.literal("Comprar " + quantity), b -> buy(entry, quantity))
                    .bounds(cardX + w - 72, cardY + 21, 68, 16).build();
            buy.active = entry.offer().price() > 0 && entry.offer().stock() >= quantity;
            addRenderableWidget(buy);
        }

        SkinButton previous = SkinButton.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); })
                .bounds(10, height - 28, 24, 20).build();
        previous.active = page > 0;
        addRenderableWidget(previous);
        SkinButton next = SkinButton.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); })
                .bounds(38, height - 28, 24, 20).build();
        next.active = page + 1 < pages();
        addRenderableWidget(next);
        addRenderableWidget(SkinButton.builder(Component.literal("x" + AMOUNTS[amount]), b -> {
            amount = (amount + 1) % AMOUNTS.length;
            rebuildWidgets();
        }).bounds(66, height - 28, 40, 20).build());
        // Tiendas adicionales configuradas en CONTROL.
        if (GameData.shop != null && GameData.shop.shops().size() > 1) {
            addRenderableWidget(SkinButton.builder(Component.literal("Otras tiendas"),
                    b -> minecraft.gui.setScreen(new ShopScreen(this)))
                    .bounds(10, 3, 86, 16).build());
        }
        addFooter();
    }

    private int quantity(Entry entry) {
        return Math.min(AMOUNTS[amount], Math.max(1, entry.stack().getMaxStackSize()));
    }

    private void buy(Entry entry, int quantity) {
        EconomyClient.clearNotice();
        if (quantity <= 16) {
            if (ClientPlayNetworking.canSend(EconomyPayloads.Buy.ID))
                ClientPlayNetworking.send(new EconomyPayloads.Buy(entry.offer().material(), quantity));
        } else {
            // El canal de Economy admite hasta 16; para más se usa el comando, que llega a la pila completa.
            Sounds.play("ui.buy");
            EconomyClient.command("tienda comprar " + EconomyPayloads.SHOP_ID + " "
                    + entry.offer().material() + " " + quantity);
        }
    }

    @Override
    public void tick() {
        // El catálogo llega en lotes: se redibuja cuando entra uno nuevo.
        if (seenVersion != EconomyClient.catalogVersion) rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int target = Math.max(0, Math.min(pages() - 1, page - (int) Math.signum(vertical)));
        if (target == page) return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
        page = target;
        rebuildWidgets();
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        super.extractBackground(context);
        int w = cardWidth();
        int start = page * perPage();
        for (int i = start; i < Math.min(visible.size(), start + perPage()); i++) {
            int n = i - start;
            int x = 8 + (n % columns()) * (w + 4);
            int y = gridTop() + (n / columns()) * (CARD_H + 3);
            context.fill(x, y, x + w, y + CARD_H, 0xDD2A1538);
            context.outline(x, y, w, CARD_H, 0xFF6D3B8F);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        super.extractRenderState(context);
        if (EconomyClient.balance >= 0) {
            String text = EconomyClient.balance + " AC";
            context.text(font, text, width - font.width(text) - 10, 10, 0xFFF4C14B);
        }
        if (EconomyClient.catalog.isEmpty()) {
            // La primera vez tras instalarlo, Economy tarda en crear el catálogo: no se da por perdido.
            context.text(font, EconomyClient.hasCatalog() ? "Cargando catálogo..."
                    : "Este servidor no tiene esta función activada.", 10, gridTop() + 6, 0xFFAAA4C0);
            if (EconomyClient.hasCatalog()) {
                context.text(font, "La primera vez puede tardar un poco.", 10, gridTop() + 18, 0xFFAAA4C0);
            }
            return;
        }
        if (visible.isEmpty()) {
            context.text(font, "No hay artículos con ese filtro.", 10, gridTop() + 6, 0xFFFFB070);
        }
        int w = cardWidth();
        int start = page * perPage();
        for (int i = start; i < Math.min(visible.size(), start + perPage()); i++) {
            Entry entry = visible.get(i);
            int n = i - start;
            int x = 8 + (n % columns()) * (w + 4);
            int y = gridTop() + (n / columns()) * (CARD_H + 3);
            context.item(entry.stack(), x + 4, y + 4);
            context.text(font, font.plainSubstrByWidth(entry.name(), w - 28), x + 24, y + 5, 0xFFF4ECFF);
            context.text(font, font.plainSubstrByWidth(entry.offer().price() + " AC", w - 100),
                    x + 24, y + 25, 0xFFF4C14B);
            if (context.mouseX() >= x && context.mouseX() < x + w && context.mouseY() >= y && context.mouseY() < y + 20) {
                context.setTooltipForNextFrame(font, Component.literal(entry.name()), context.mouseX(), context.mouseY());
            }
        }
        String notice = EconomyClient.notice();
        if (!notice.isEmpty()) {
            context.centeredText(font, font.plainSubstrByWidth(notice, width - 16),
                    width / 2, height - 40, EconomyClient.noticeColor());
        } else {
            context.centeredText(font, visible.size() + " artículos · página " + (page + 1) + " / " + pages(),
                    width / 2, height - 40, 0xFFE7C978);
        }
    }
}
