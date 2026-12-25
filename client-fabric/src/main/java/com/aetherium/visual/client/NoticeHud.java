package com.aetherium.visual.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;

import java.util.ArrayDeque;
import java.util.Deque;

/** Avisos en la parte superior, de uno en uno. */
final class NoticeHud {
    private static final long DURATION = 5000L;

    private record Notice(String title, String text, String image) {}

    private static final Deque<Notice> queue = new ArrayDeque<>();
    private static long started;

    private NoticeHud() {}

    static void add(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            if (queue.size() >= 10) return;
            queue.add(new Notice(o.get("title").getAsString(), o.get("text").getAsString(),
                    o.has("image") ? o.get("image").getAsString() : ""));
        } catch (RuntimeException exception) {
            System.err.println("[AETHERIUM Visual] Aviso no válido: " + exception.getMessage());
        }
    }

    static void clear() {
        queue.clear();
        started = 0L;
    }

    static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        Notice notice = queue.peek();
        if (notice == null || client.options.hudHidden) return;
        long now = System.currentTimeMillis();
        if (started == 0L) started = now;
        if (now - started > DURATION) {
            queue.poll();
            started = 0L;
            return;
        }
        RemoteAssets.Asset image = notice.image().isBlank() ? null : RemoteAssets.find(notice.image());
        int imageWidth = image == null ? 0 : 48;
        int width = Math.min(context.getScaledWindowWidth() - 20, 220 + imageWidth);
        var lines = client.textRenderer.wrapLines(net.minecraft.text.Text.literal(notice.text()),
                width - imageWidth - 16);
        int height = Math.max(image == null ? 0 : 44, 20 + Math.min(lines.size(), 3) * 10) + 4;
        int x = (context.getScaledWindowWidth() - width) / 2;
        int y = 8;
        context.fill(x, y, x + width, y + height, 0xE6101426);
        context.fill(x, y, x + width, y + 2, VisualAppearance.accent());
        if (image != null) {
            context.drawTexture(RenderLayer::getGuiTextured, image.texture(), x + 4, y + 6, 0.0F, 0.0F,
                    44, 36, image.width(), image.height(), image.width(), image.height());
        }
        int textX = x + imageWidth + 8;
        context.drawTextWithShadow(client.textRenderer, notice.title(), textX, y + 7, VisualAppearance.accent());
        for (int i = 0; i < Math.min(lines.size(), 3); i++) {
            context.drawTextWithShadow(client.textRenderer, lines.get(i), textX, y + 19 + i * 10, 0xFFE7E2F2);
        }
    }
}
