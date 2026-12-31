package com.aetherium.visual.client;

import com.aetherium.visual.client.network.ActionPayload;
import com.aetherium.visual.client.network.GamePayloads;
import com.aetherium.visual.client.network.PlayerProfilePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;
import java.text.NumberFormat;
import java.util.Locale;

public final class MainMenuScreen extends Screen {
    private static final int GOLD = 0xFFE7C978;
    private static final int PALE = 0xFFF0ECFA;
    private static final int MUTED = 0xFFB9B4CA;

    private static final int GRID_TOP = 58;
    private static final int GRID_BOTTOM_GAP = 34;
    private static final int CARD_HEIGHT = 74;
    private static final int GAP = 6;

    private record Entry(String id, String label, String actionType, String target) {}

    private static final List<Entry> ENTRIES = List.of(
            new Entry("profile", "Perfil", "open_screen", "player.profile"),
            new Entry("inventory", "Inventario", "open_screen", "player.inventory"),
            new Entry("races", "Razas", "open_screen", "player.races"),
            new Entry("classes", "Clases", "open_screen", "player.classes"),
            new Entry("skills", "Habilidades", "open_screen", "player.skills"),
            new Entry("missions", "Misiones", "open_screen", "player.missions"),
            new Entry("clans", "Clanes", "open_screen", "player.clans"),
            new Entry("ranks", "Rangos", "open_screen", "player.ranks"),
            new Entry("forge", "Forja", "open_screen", "module.forge"),
            new Entry("bestiary", "Bestiario", "open_screen", "player.bestiary"),
            new Entry("mounts", "Monturas", "open_screen", "player.mounts"),
            new Entry("commerce", "Comercio", "open_screen", "module.economy.commerce"),
            new Entry("npc", "NPC", "open_screen", "module.npc"),
            new Entry("settings", "Ajustes", "open_screen", "player.settings"),
            new Entry("worlds", "Mundos", "open_screen", "module.worlds"),
            new Entry("divinities", "Divinidades", "open_screen", "module.divinities")
    );

    private static final String[] TABS = {"Todo", "Personaje", "Mundo", "Social", "Otros"};

    /** Se recuerda la pestaña al volver al menú. */
    private static int tab = 0;

    private final List<MenuCard> cards = new ArrayList<>();
    private int scrollOffset;
    private int maxScroll;
    private int columns;
    private int cardWidth;
    private int gridLeft;
    private int gridRight;
    private int gridBottom;
    private int leftWidth;

    public MainMenuScreen() {
        super(Component.literal("AETHERIUM"));
    }

    /** Botones enviados por el servidor; si no hay, las 17 secciones base. */
    private static List<Entry> entries() {
        List<Entry> result = new ArrayList<>(baseEntries());
        // Las interfaces del servidor con "menu: true" se suman al final.
        for (ServerScreens.Definition screen : ServerScreens.inMenu()) {
            result.add(new Entry("custom:" + screen.id(), screen.title(), "open_screen", "custom:" + screen.id()));
        }
        return result;
    }

    private static List<Entry> baseEntries() {
        List<DynamicUiConfig.MenuButton> remote = DynamicUiConfig.mainMenu();
        if (remote.isEmpty()) return ENTRIES;
        List<Entry> result = new ArrayList<>();
        boolean commerceAdded = false;
        for (DynamicUiConfig.MenuButton button : remote) {
            String rawId = button.id().startsWith("button.") ? button.id().substring(7) : button.id();
            String id = canonical(rawId);
            if (id.equals("commerce")) {
                if (!commerceAdded) {
                    result.add(new Entry("commerce", "Comercio", "open_screen", "module.economy.commerce"));
                    commerceAdded = true;
                }
                continue;
            }
            result.add(new Entry(id, button.label(), button.actionType(), button.target()));
        }
        // Comercio agrupa la tienda y la subasta aunque un manifiesto antiguo las envíe por separado.
        if (!commerceAdded) result.add(new Entry("commerce", "Comercio", "open_screen", "module.economy.commerce"));
        // Ajustes abre la Biblioteca Visual: nunca debe quedar inaccesible.
        if (result.stream().noneMatch(entry -> entry.id().equals("settings"))) {
            result.add(new Entry("settings", "Ajustes", "open_screen", "player.settings"));
        }
        return result;
    }

    /** Algunos manifiestos usan otros nombres para las mismas secciones. */
    private static String canonical(String id) {
        return switch (id) {
            case "trade", "shop", "auction" -> "commerce";
            case "world" -> "worlds";
            case "deities" -> "divinities";
            case "factions" -> "clans";
            default -> id;
        };
    }

    private static int category(String id) {
        return switch (canonical(id)) {
            case "profile", "inventory", "races", "classes", "skills", "ranks", "forge", "mounts" -> 1;
            case "missions", "bestiary", "worlds", "divinities", "npc" -> 2;
            case "clans", "commerce" -> 3;
            default -> 4;
        };
    }

    private static String description(String id) {
        return switch (canonical(id)) {
            case "profile" -> "Tu aventurero";
            case "inventory" -> "Objetos y equipo";
            case "races" -> "Linajes";
            case "classes" -> "Roles de combate";
            case "skills" -> "Técnicas y magia";
            case "missions" -> "Encargos";
            case "clans" -> "Clanes y gremios";
            case "ranks" -> "Aventurero";
            case "forge" -> "Mejora tu equipo";
            case "bestiary" -> "Criaturas";
            case "mounts" -> "Compañeros";
            case "commerce" -> "Tiendas y mercados";
            case "npc" -> "Habitantes";
            case "settings" -> "Apariencia";
            case "worlds" -> "Explorar";
            case "divinities" -> "Dioses y pactos";
            default -> "";
        };
    }

    /** null si la sección no tiene icono propio (botones nuevos del servidor). */
    private static Identifier icon(String id) {
        String name = canonical(id);
        String texture = name.equals("commerce") ? "shop" : name;
        return description(name).isEmpty() ? null
                : Identifier.fromNamespaceAndPath("aetherium", "textures/gui/icons/" + texture + ".png");
    }

    private static ServerScreens.Definition custom(String id) {
        return id.startsWith("custom:") ? ServerScreens.get(id.substring(7)) : null;
    }

    /** Reconstruye los botones cuando llega un manifiesto con el menú abierto. */
    void refresh() {
        rebuildWidgets();
    }

    @Override
    protected void init() {
        cards.clear();
        leftWidth = Math.max(200, Math.min(width * 34 / 100, 420));
        gridLeft = leftWidth + 8;
        gridRight = width - 14;
        gridBottom = height - GRID_BOTTOM_GAP;

        // Cada pestaña ocupa según su texto, así "Personaje" no queda cortada.
        int tabGap = 3;
        int textTotal = 0;
        for (String name : TABS) textTotal += font.width(name);
        int room = gridRight - gridLeft - tabGap * (TABS.length - 1);
        int padding = (room - textTotal) / TABS.length;
        int tabX = gridLeft;
        for (int i = 0; i < TABS.length; i++) {
            final int index = i;
            int tabWidth = padding >= 0 ? font.width(TABS[i]) + padding : room / TABS.length;
            if (i == TABS.length - 1) tabWidth = gridRight - tabX;
            Button button = Button.builder(Component.literal(TABS[i]), b -> {
                tab = index;
                scrollOffset = 0;
                rebuildWidgets();
            }).bounds(tabX, 34, tabWidth, 18).build();
            button.active = i != tab;
            addRenderableWidget(button);
            tabX += tabWidth + tabGap;
        }

        List<Entry> visible = entries().stream()
                .filter(entry -> tab == 0 || category(entry.id()) == tab).toList();
        columns = Math.max(2, (gridRight - gridLeft + GAP) / (90 + GAP));
        cardWidth = (gridRight - gridLeft - GAP * (columns - 1)) / columns;
        int rows = (visible.size() + columns - 1) / columns;
        int contentHeight = rows * (CARD_HEIGHT + GAP) - GAP;
        maxScroll = Math.max(0, contentHeight - (gridBottom - GRID_TOP));
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        for (int i = 0; i < visible.size(); i++) {
            MenuCard card = new MenuCard(visible.get(i), i);
            cards.add(card);
            addRenderableWidget(card);
        }
        updateCardPositions();

        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(width - 108, height - 27, 94, 20).build());
    }

    private void updateCardPositions() {
        for (MenuCard card : cards) {
            int x = gridLeft + (card.index % columns) * (cardWidth + GAP);
            int y = GRID_TOP + (card.index / columns) * (CARD_HEIGHT + GAP) - scrollOffset;
            card.setX(x);
            card.setY(y);
            card.setVisible(y + CARD_HEIGHT > GRID_TOP && y < gridBottom);
        }
    }

    private void open(Entry entry) {
        String id = canonical(entry.id());
        if (entry.target().startsWith("custom:")) {
            minecraft.gui.setScreen(new ServerScreen(this, entry.target().substring(7)));
        } else if (entry.actionType().equals("send_module_action")) {
            if (ClientPlayNetworking.canSend(ActionPayload.ID)) {
                ClientPlayNetworking.send(new ActionPayload(entry.target()));
            }
            onClose();
        } else if (id.equals("inventory")) {
            RpgInventoryScreen.open(minecraft);
        } else if (id.equals("ranks") || entry.target().equals("player.ranks")) {
            minecraft.gui.setScreen(new RankScreen(this));
        } else if (id.equals("commerce")) {
            minecraft.gui.setScreen(new CommerceScreen(this));
        } else if (id.equals("settings")) {
            minecraft.gui.setScreen(new VisualLibraryScreen(this));
        } else if ((id.equals("races") || id.equals("classes"))
                && ClientPlayNetworking.canSend(GamePayloads.CharacterSelect.ID)) {
            GameClient.requestCharacter();
            minecraft.gui.setScreen(new CharacterScreen(this, id.equals("races")));
        } else if (id.equals("skills") && ClientPlayNetworking.canSend(GamePayloads.SkillUse.ID)) {
            GameClient.refreshSkills();
            minecraft.gui.setScreen(new SkillsScreen(this));
        } else if (id.equals("shop") && ClientPlayNetworking.canSend(GamePayloads.ShopRequest.ID)) {
            ClientPlayNetworking.send(new GamePayloads.ShopRequest(""));
            minecraft.gui.setScreen(new ShopScreen(this));
        } else {
            minecraft.gui.setScreen(new MenuSectionScreen(this, id, entry.label(), icon(entry.id())));
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= gridLeft && maxScroll > 0) {
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(verticalAmount) * 40));
            updateCardPositions();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        VisualAppearance.drawBackground(context, width, height);
        // Un solo velo uniforme, sin bordes ni divisiones que corten la imagen.
        context.fill(0, 0, width, height, 0x66090B15);
        BorderStyle.draw(context, 0, 0, width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int centerX = (gridLeft + gridRight) / 2;
        context.centeredText(font, "༺ A E T H E R I U M ༻", centerX, 8, 0xFFE8D8FF);
        context.centeredText(font, "EL MUNDO DECIDIRÁ QUÉ HACER CONTIGO", centerX, 21, GOLD);

        // Las tarjetas se recortan al área visible; pestañas y Cerrar no.
        context.enableScissor(gridLeft, GRID_TOP, gridRight, gridBottom);
        for (MenuCard card : cards) card.extractRenderState(context);
        context.disableScissor();
        for (var child : children()) {
            if (child instanceof Button button) button.extractRenderState(context);
        }

        drawProfile(context);

        if (maxScroll > 0) {
            int trackX = gridRight + 4;
            int trackHeight = gridBottom - GRID_TOP;
            int thumbHeight = Math.max(32, trackHeight * trackHeight / (trackHeight + maxScroll));
            int thumbY = GRID_TOP + (trackHeight - thumbHeight) * scrollOffset / maxScroll;
            context.fill(trackX, GRID_TOP, trackX + 3, gridBottom, 0x665D5875);
            context.fill(trackX, thumbY, trackX + 3, thumbY + thumbHeight, GOLD);
        }
    }

    private void drawProfile(GuiGraphicsExtractor context) {
        context.centeredText(font, "PERFIL DEL AVENTURERO", leftWidth / 2, 10, GOLD);

        int modelSize = Math.max(112, Math.min(height / 3, leftWidth - 72));
        int centerX = leftWidth / 2;
        int modelBottom = Math.max(modelSize + 26, height * 46 / 100);
        int modelTop = modelBottom - modelSize;
        int centerY = modelTop + modelSize / 2;
        drawPlatform(context, centerX, modelBottom - 6, Math.min(leftWidth / 2 - 24, modelSize / 2));
        PortraitDecoration.draw(context, centerX, centerY, centerY - modelSize * 9 / 20, modelSize / 2);
        if (minecraft != null && minecraft.player != null) {
            EntityPortraitWidget.extractEntityInInventoryFollowsMouse(context, centerX - modelSize / 2, modelTop,
                    centerX + modelSize / 2, modelBottom, modelSize / 2.0F,
                    0.0625F, minecraft.player);
        }

        // Rango, raza, clase y saldo llegan del servidor; el cliente solo los representa.
        PlayerProfilePayload profile = DynamicUiConfig.profile();
        String rankValue = !DynamicUiConfig.playerRank().isBlank() ? DynamicUiConfig.playerRank()
                : profile == null ? "" : profile.rank();
        int rank = Ranks.indexOf(rankValue);
        if (rank >= 0) {
            Identifier badge = Identifier.fromNamespaceAndPath("aetherium",
                    "textures/gui/ranks/" + Ranks.id(rank).toLowerCase() + ".png");
            context.blit(GuiPipeline.TEXTURED, badge, leftWidth - 48, 24,
                    0.0F, 0.0F, 40, 40, 256, 256, 256, 256);
        }

        String name = minecraft != null && minecraft.player != null
                ? minecraft.player.getName().getString() : "Aventurero";
        context.centeredText(font, name, centerX, modelBottom + 8, PALE);

        // Los campos no asignados o no disponibles se mantienen como "—".
        String race = profile == null || profile.race().isBlank() ? "—" : profile.race();
        String playerClass = profile == null || profile.playerClass().isBlank() ? "—" : profile.playerClass();
        String guild = profile == null ? "—"
                : !profile.guild().isBlank() ? profile.guild()
                : profile.faction().isBlank() ? "—" : profile.faction();
        String money = profile == null || !profile.economyAvailable() ? "—"
                : NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-AR")).format(profile.balanceAc()) + " AC";
        String title = profile == null || profile.titles().isEmpty() || profile.titles().get(0).isBlank()
                ? "—" : profile.titles().get(0);
        String pact = profile == null ? "—"
                : (profile.pactType() + " " + profile.pactName()).trim();
        if (pact.isBlank()) pact = "—";
        String[][] info = {
                {"Raza", race}, {"Clase", playerClass}, {"Rango", rank < 0 ? "—" : Ranks.name(rank)},
                {"Clan", guild}, {"Dinero", money}, {"Título", title}, {"Pacto", pact}
        };
        int top = modelBottom + 22;
        int step = Math.max(10, Math.min(16, (height - top - 10) / info.length));
        context.fill(10, top - 4, leftWidth - 10, top + step * info.length, 0x99101426);
        for (int i = 0; i < info.length; i++) {
            int y = top + i * step;
            context.text(font, info[i][0], 18, y, MUTED);
            context.text(font, info[i][1],
                    leftWidth - 18 - font.width(info[i][1]), y, PALE);
        }
    }

    /** Plataforma luminosa con partículas doradas bajo el personaje. */
    private void drawPlatform(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        double time = System.currentTimeMillis() / 1000.0;
        int rgb = VisualAppearance.accent() & 0x00FFFFFF;
        int pulse = (int) (10 * Math.sin(time * 2.0));

        // Elipses superpuestas: cada capa más pequeña y más opaca.
        for (int layer = 0; layer < 4; layer++) {
            int layerWidth = radius - layer * radius / 5;
            int layerHeight = Math.max(2, radius / 6 - layer * radius / 30);
            int color = ((24 + layer * 20 + pulse) << 24) | rgb;
            for (int dy = -layerHeight; dy <= layerHeight; dy++) {
                double ratio = dy / (double) (layerHeight + 1);
                int half = (int) (layerWidth * Math.sqrt(1.0 - ratio * ratio));
                context.fill(centerX - half, centerY + dy, centerX + half, centerY + dy + 1, color);
            }
        }

        // Partículas que orbitan la plataforma y suben suavemente.
        for (int i = 0; i < 14; i++) {
            double angle = time * 0.5 + i * (Math.PI * 2.0 / 14);
            double rise = (time * 0.35 + i * 0.37) % 1.0;
            int x = centerX + (int) (Math.cos(angle) * radius * (i % 3 == 0 ? 0.8 : 1.1));
            int y = centerY + (int) (Math.sin(angle) * radius / 5.0) - (int) (rise * radius / 2.0);
            int alpha = (int) (230 * (1.0 - rise)) + 25;
            int size = i % 4 == 0 ? 3 : 2;
            context.fill(x, y, x + size, y + size, (alpha << 24) | 0xF2CF7A);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Tarjeta translúcida con icono; al pasar el ratón se ilumina y el icono crece. */
    private final class MenuCard extends AbstractButton {
        private final Entry entry;
        private final int index;

        MenuCard(Entry entry, int index) {
            super(0, 0, cardWidth, CARD_HEIGHT, Component.literal(entry.label()));
            this.entry = entry;
            this.index = index;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            open(entry);
        }

        @Override
        public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
            double mouseY = event.y();
            // La parte recortada de una tarjeta no debe aceptar clics.
            if (mouseY < GRID_TOP || mouseY >= gridBottom) return false;
            return super.mouseClicked(event, doubleClick);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor context) {
            int mouseX = context.mouseX();
            int mouseY = context.mouseY();
            float delta = context.partialTicks();
            int x = getX();
            int y = getY();
            boolean focused = (isHovered() || isFocused()) && mouseY >= GRID_TOP && mouseY < gridBottom;
            context.fill(x, y, x + width, y + height, focused ? 0xD92E2858 : 0xA6141830);
            context.fill(x, y + height - 2, x + width, y + height, VisualAppearance.accent());
            if (focused) context.outline(x, y, width, height, VisualAppearance.accent());

            Identifier texture = icon(entry.id());
            int size = focused ? 46 : 42;
            if (texture != null) {
                context.blit(GuiPipeline.TEXTURED, texture,
                        x + (width - size) / 2, y + 25 - size / 2, 0.0F, 0.0F,
                        size, size, 128, 128, 128, 128);
            } else {
                ServerScreens.Definition custom = custom(entry.id());
                if (custom != null && RemoteAssets.find(custom.icon()) != null) {
                    ServerScreen.drawFitted(context, custom.icon(), x + (width - size) / 2, y + 25 - size / 2, size, size);
                } else {
                    context.centeredText(font, "✦", x + width / 2, y + 21, GOLD);
                }
            }
            drawFitted(context, entry.label(), x + width / 2, y + 49, 1.0F, focused ? GOLD : PALE);
            String note = custom(entry.id()) != null ? custom(entry.id()).description() : description(entry.id());
            drawFitted(context, note, x + width / 2, y + 62, 0.75F, MUTED);
        }

        /** Texto centrado que se reduce si no cabe en la tarjeta. */
        private void drawFitted(GuiGraphicsExtractor context, String text, int centerX, int y, float scale, int color) {
            if (text.isEmpty()) return;
            float fitted = Math.min(scale, (width - 6) / (float) Math.max(1, font.width(text)));
            context.pose().pushMatrix();
            context.pose().translate(centerX, y);
            context.pose().scale(fitted, fitted);
            context.centeredText(font, text, 0, 0, color);
            context.pose().popMatrix();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {
            defaultButtonNarrationText(builder);
        }
    }
}
