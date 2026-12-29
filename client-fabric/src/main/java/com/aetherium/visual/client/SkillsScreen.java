package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Habilidades de la clase y su asignación a las 9 ranuras. */
public final class SkillsScreen extends DataScreen {
    private int page;
    private String selected = "";

    SkillsScreen(Screen parent) {
        super(parent, "skills", "Habilidades");
    }

    private GameData.Skill selectedSkill() {
        if (GameData.skills == null) return null;
        for (GameData.Skill skill : GameData.skills.skills()) if (skill.id().equals(selected)) return skill;
        return null;
    }

    @Override
    protected void init() {
        GameData.Skills data = GameData.skills;
        if (data != null) {
            int listWidth = Math.max(140, width / 3);
            int perPage = Math.max(1, (height - 62) / 20);
            int pages = Math.max(1, (data.skills().size() + perPage - 1) / perPage);
            page = Math.min(page, pages - 1);
            for (int i = page * perPage; i < Math.min(data.skills().size(), (page + 1) * perPage); i++) {
                GameData.Skill skill = data.skills().get(i);
                String label = (data.level() < skill.unlockLevel() ? "[Nv " + skill.unlockLevel() + "] " : "")
                        + skill.name();
                addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                    selected = skill.id();
                    clearAndInit();
                }).dimensions(12, 26 + (i - page * perPage) * 20, listWidth, 18).build());
            }
            if (pages > 1) {
                addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
                    page = (page + 1) % pages;
                    clearAndInit();
                }).dimensions(12, height - 28, 24, 20).build());
            }
            GameData.Skill skill = selectedSkill();
            if (skill != null && data.level() >= skill.unlockLevel()) {
                for (int slot = 1; slot <= 9; slot++) {
                    final int target = slot;
                    addDrawableChild(ButtonWidget.builder(Text.literal(String.valueOf(slot)), b -> {
                        if (client.player != null) {
                            client.player.networkHandler.sendChatCommand(
                                    "habilidad asignar " + target + " " + skill.id());
                        }
                    }).dimensions(listWidth + 26 + (slot - 1) * 20, height - 52, 18, 18).build());
                }
            }
        }
        addFooter();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = Math.max(140, width / 3) + 26;
        int wrap = width - x - 14;
        GameData.Skills data = GameData.skills;
        if (data == null) {
            paragraph(context, "Sin datos de habilidades. Elige primero una clase.", x, 30, wrap, 0xFFAAA4C0);
            return;
        }
        int y = paragraph(context, data.className() + " · nivel " + data.level(), x, 30, wrap,
                VisualAppearance.accent()) + 8;
        GameData.Skill skill = selectedSkill();
        if (skill != null) {
            y = paragraph(context, skill.name(), x, y, wrap, 0xFFFFFFFF) + 4;
            y = paragraph(context, skill.description(), x, y, wrap, 0xFFE7E2F2) + 4;
            y = paragraph(context, "Energía " + skill.energy() + " · recarga " + skill.cooldown()
                    + " s · nivel " + skill.unlockLevel(), x, y, wrap, 0xFF9BE8A8) + 6;
        }
        for (int slot = 1; slot <= 9 && y < height - 68; slot++) {
            GameData.Skill assigned = data.inSlot(slot);
            if (assigned != null) y = paragraph(context, slot + ". " + assigned.name(), x, y, wrap, 0xFFAAA4C0);
        }
        if (skill != null && data.level() >= skill.unlockLevel()) {
            context.drawTextWithShadow(textRenderer, "Asignar a la ranura:", x, height - 64, 0xFFE7E2F2);
        }
    }
}
