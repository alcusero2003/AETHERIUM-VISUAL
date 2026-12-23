package com.aetherium.visual.paper;

import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumVisualPlugin extends JavaPlugin {
    @Override
    public void onEnable() {
        getLogger().info("AETHERIUM-Visual iniciado.");
    }

    @Override
    public void onDisable() {
        getLogger().info("AETHERIUM-Visual detenido.");
    }
}
