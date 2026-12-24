package com.aetherium.visual.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;

/** Marco elegido, dibujado en el juego arriba a la izquierda con datos del jugador en vivo. */
public final class FrameHud {
    // Fracciones de la imagen de cada marco: centro X, centro Y y radio (sobre el ancho) del retrato,
    // inicio y fin X del texto, centro Y de la 1.ª y 7.ª fila.
    private static final float[][] LAYOUT = {
            {.26F, .59F, .15F, .50F, .73F, .503F, .823F}, {.31F, .58F, .18F, .58F, .87F, .461F, .843F},
            {.31F, .60F, .18F, .57F, .86F, .438F, .838F}, {.28F, .59F, .17F, .54F, .84F, .440F, .837F},
            {.29F, .54F, .15F, .55F, .83F, .440F, .815F}, {.29F, .59F, .16F, .53F, .80F, .510F, .866F},
            {.28F, .59F, .165F, .53F, .83F, .477F, .864F}, {.27F, .57F, .18F, .54F, .85F, .435F, .861F},
            {.29F, .45F, .19F, .60F, .90F, .315F, .799F}, {.28F, .43F, .19F, .59F, .89F, .288F, .771F},
            {.28F, .44F, .18F, .56F, .89F, .287F, .755F}, {.26F, .43F, .17F, .58F, .94F, .260F, .715F},
            {.21F, .49F, .10F, .40F, .79F, .222F, .806F}
    };

    private FrameHud() {}

    static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        int index = VisualAppearance.frame;
        RemoteAssets.Asset remote = RemoteAssets.find(VisualAppearance.remoteFrame);
        if ((index < 0 && remote == null) || player == null || client.options.hudHidden
                || client.getDebugHud().shouldShowDebugHud()
                || client.currentScreen instanceof MainMenuScreen
                || client.currentScreen instanceof MenuSectionScreen
                || client.currentScreen instanceof RankScreen
                || client.currentScreen instanceof VisualLibraryScreen) {
            return;
        }

        float[] layout = remote == null ? LAYOUT[index] : remote.layout() != null ? remote.layout() : LAYOUT[0];
        int sourceWidth = remote == null ? 900 : remote.width();
        int sourceHeight = remote == null ? VisualAppearance.frameTextureHeight(index) : remote.height();
        boolean wide = remote == null && index == 12; // marco alargado
        int width = wide ? Math.max(190, Math.min(300, context.getScaledWindowWidth() * 3 / 8))
                : Math.max(150, Math.min(240, context.getScaledWindowWidth() * 3 / 10));
        int height = width * sourceHeight / sourceWidth;
        int x = 4;
        int y = 4;
        context.drawTexture(RenderLayer::getGuiTextured, remote == null ? VisualAppearance.frameTexture(index) : remote.texture(),
                x, y, 0.0F, 0.0F, width, height, sourceWidth, sourceHeight, sourceWidth, sourceHeight);

        // Personaje de cuerpo entero, de frente, dentro del círculo (mide 1,8 bloques).
        int centerX = x + Math.round(width * layout[0]);
        int centerY = y + Math.round(height * layout[1]);
        int radius = Math.round(width * layout[2]);
        InventoryScreen.drawEntity(context, centerX - radius, centerY - radius,
                centerX + radius, centerY + radius, Math.round(radius * (wide ? 1.1F : 0.85F)),
                0.0625F, centerX, centerY, player);

        int rankIndex = Ranks.indexOf(DynamicUiConfig.playerRank());
        String rank = rankIndex < 0 ? "Rango —" : "Rango " + Ranks.name(rankIndex);
        String level = (rankIndex < 0 ? "" : rank + " · ") + "Nivel " + player.experienceLevel;
        String name = player.getName().getString();
        String armor = "Armadura " + player.getArmor();
        String online = client.getNetworkHandler() == null ? "" :
                client.getNetworkHandler().getPlayerList().size() + " en línea";
        String health = "Vida " + (int) Math.ceil(player.getHealth()) + "/" + (int) player.getMaxHealth();
        String food = "Comida " + player.getHungerManager().getFoodLevel() + "/20";
        String position = player.getBlockX() + " " + player.getBlockY() + " " + player.getBlockZ();
        // El orden sigue los iconos de cada marco; el 12 los tiene distintos.
        // El marco 13 tiene: persona, gema, estrella, escudo, moneda, corona y destello.
        String[] info = wide
                ? new String[]{name, health, "Nivel " + player.experienceLevel, armor, "Dinero —", rank, position}
                : remote == null && index == 11
                ? new String[]{level, armor, health, name, online, position, food}
                : new String[]{level, name, armor, online, health, food, position};

        float step = (layout[6] - layout[5]) * height / 6.0F;
        float baseScale = Math.min(1.0F, step / 10.0F);
        float textX = x + width * layout[3];
        float maxWidth = width * (layout[4] - layout[3]);
        for (int i = 0; i < info.length; i++) {
            float scale = Math.min(baseScale, maxWidth / Math.max(1, client.textRenderer.getWidth(info[i])));
            float textY = y + height * layout[5] + step * i - 4 * scale;
            context.getMatrices().push();
            context.getMatrices().translate(textX, textY, 0);
            context.getMatrices().scale(scale, scale, 1);
            context.drawTextWithShadow(client.textRenderer, info[i], 0, 0, 0xFFF0ECFA);
            context.getMatrices().pop();
        }
    }
}
