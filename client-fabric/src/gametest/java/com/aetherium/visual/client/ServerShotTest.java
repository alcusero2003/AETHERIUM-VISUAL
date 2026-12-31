package com.aetherium.visual.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.resources.Identifier;

@SuppressWarnings("UnstableApiUsage")
public final class ServerShotTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) {
        System.out.println("@@CHECK " + (ok ? "OK " : "FALLO ") + what);
    }

    private static void click(ClientGameTestContext context, String label) {
        double[] at = context.computeOnClient(client -> {
            for (var child : client.gui.screen().children()) {
                if (child instanceof AbstractWidget w && w.getMessage().getString().startsWith(label)) {
                    double s = client.getWindow().getGuiScale();
                    return new double[] {(w.getX() + w.getWidth() / 2.0) * s, (w.getY() + w.getHeight() / 2.0) * s};
                }
            }
            return null;
        });
        check(at != null, "botón " + label);
        if (at == null) return;
        context.getInput().setCursorPos(at[0], at[1]);
        context.waitTicks(1);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
    }

    private static void wave(ClientGameTestContext context, String shot) {
        for (int i = 0; i < 24; i++) {
            context.getInput().setCursorPos(300 + i * 55, 500 + Math.sin(i / 3.0) * 160);
            context.waitTicks(1);
        }
        context.takeScreenshot(shot);
    }

    private static void show(ClientGameTestContext context, String shot,
                             java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> screen) {
        context.setScreen(screen);
        context.waitTicks(30);
        context.takeScreenshot(shot);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1920, 1017);
        context.waitTicks(10);
        int missing = context.computeOnClient(client -> {
            int count = 0;
            for (int i = 0; i < 54; i++) {
                if (client.getSoundManager().getSoundEvent(Identifier.fromNamespaceAndPath("aetherium",
                        String.format("cursor.c%02d", i))) == null) count++;
            }
            for (String name : new String[] {"server", "open_menu", "open_shop", "open_library", "page", "buy", "error"}) {
                if (client.getSoundManager().getSoundEvent(Identifier.fromNamespaceAndPath("aetherium", "ui." + name)) == null) count++;
            }
            for (var file : client.getResourceManager().listResources("sounds", id -> id.getNamespace().equals("aetherium")).keySet()) {
                System.out.println("@@SOUNDFILE " + file);
            }
            return count;
        });
        check(missing == 0, "eventos de sonido registrados (faltan " + missing + ")");

        context.runOnClient(client -> ConnectScreen.startConnecting(new TitleScreen(), client,
                ServerAddress.parseString("127.0.0.1:25565"),
                new ServerData("prueba", "127.0.0.1:25565", ServerData.Type.OTHER), false, null));
        try {
            context.waitFor(client -> client.player != null, 600);
        } catch (AssertionError error) {
            context.takeScreenshot("0-conexion");
            context.runOnClient(client -> System.out.println("@@CHECK pantalla al fallar: " + client.gui.screen()));
            throw error;
        }
        context.waitTicks(260);
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(10);
        context.runOnClient(client -> System.out.println("@@CHECK gui " + client.getWindow().getGuiScaledWidth()
                + "x" + client.getWindow().getGuiScaledHeight()));
        show(context, "a01-menu", () -> new MainMenuScreen());
        for (String tab : new String[] {"Temas", "Marcos", "Decoración", "Fondos", "Ratón"}) {
            context.setScreen(() -> new VisualLibraryScreen(null));
            context.waitTicks(5);
            click(context, tab);
            context.takeScreenshot("a02-biblioteca-" + (tab.startsWith("D") ? "deco" : tab.startsWith("R") ? "raton" : tab.toLowerCase()));
        }
        show(context, "a03-comercio", () -> new CommerceScreen(null));
        show(context, "a04-tienda", () -> new ShopScreen(null));
        show(context, "a05-subasta", () -> new AuctionScreen(null));
        show(context, "a06-mercado", () -> new MenuSectionScreen(null, "market", "Mercado de jugadores", null));
        show(context, "a07-rangos", () -> new RankScreen(null));
        show(context, "a08-habilidades", () -> new SkillsScreen(null));
        show(context, "a09-razas", () -> new CharacterScreen(null, true));
        show(context, "a10-clases", () -> new CharacterScreen(null, false));
        show(context, "a12-interfaz", () -> new ServerScreen(null, "ejemplo"));
        context.setScreen(TitleScreen::new);
        context.runOnClient(client -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                new com.aetherium.visual.client.network.GamePayloads.ShopRequest("aetherium:vanilla|0|TODO|")));
        show(context, "b1-tienda-con-respuesta", () -> new ShopScreen(null));
        context.runOnClient(client -> { GameData.shop = null; AuctionData.snapshot = null; });
        for (var pair : new String[] {"b2-tienda-sin-respuesta", "b3-subasta-sin-respuesta"}) {
            context.setScreen(() -> pair.startsWith("b2") ? new ShopScreen(null) : new AuctionScreen(null));
            context.waitTicks(5);
            try { Thread.sleep(7500); } catch (InterruptedException e) { throw new IllegalStateException(e); }
            context.waitTicks(5);
            context.takeScreenshot(pair);
        }
        context.getInput().resizeWindow(1920, 1017);
        context.waitTicks(10);
        show(context, "b4-menu-grande", () -> new MainMenuScreen());
        context.runOnClient(client -> client.reloadResourcePacks());
        context.waitTicks(200);
        show(context, "a13-comercio-tras-recarga", () -> new CommerceScreen(null));
        context.runOnClient(client -> {
            try {
                java.nio.file.Files.writeString(java.nio.file.Path.of("/tmp/srv/consola"), "kick Player0\n");
            } catch (java.io.IOException exception) {
                throw new java.io.UncheckedIOException(exception);
            }
        });
        context.waitTicks(30);
        context.setScreen(TitleScreen::new);
        context.waitTicks(10);
    }
}
