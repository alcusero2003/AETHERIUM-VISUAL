package com.aetherium.visual.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Rejilla 3x3 (como el teclado numérico) con las habilidades asignadas. */
final class SkillHud {
    private static final int CELL = 24;

    private SkillHud() {}

    static void render(GuiGraphics context) {
        Minecraft client = Minecraft.getInstance();
        GameData.Skills data = GameData.skills;
        if (data == null || client.player == null || client.options.hideGui || client.screen != null
                || client.getDebugOverlay().showDebugScreen()) return;
        boolean any = false;
        for (int slot = 1; slot <= 9; slot++) any |= data.inSlot(slot) != null;
        if (!any) return;

        int left = context.guiWidth() - CELL * 3 - 4;
        int top = context.guiHeight() - CELL * 3 - 4;
        for (int slot = 1; slot <= 9; slot++) {
            int x = left + ((slot - 1) % 3) * CELL;
            int y = top + (2 - (slot - 1) / 3) * CELL;
            context.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0xA0101426);
            context.renderOutline(x, y, CELL, CELL, 0x80000000 | (VisualAppearance.accent() & 0x00FFFFFF));
            context.drawString(client.font, String.valueOf(slot), x + 2, y + 2, 0xFF8F89A8);
            GameData.Skill skill = data.inSlot(slot);
            if (skill == null) continue;
            String label = client.font.plainSubstrByWidth(skill.name(), CELL - 3);
            context.drawString(client.font, label, x + 2, y + 13, 0xFFFFFFFF);
            long left_ms = GameData.cooldowns.getOrDefault(skill.id(), 0L) - System.currentTimeMillis();
            if (left_ms > 0) {
                context.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0xC0000000);
                context.drawCenteredString(client.font, String.valueOf((left_ms + 999) / 1000),
                        x + CELL / 2, y + 8, 0xFFFFB070);
            }
        }
    }
}
