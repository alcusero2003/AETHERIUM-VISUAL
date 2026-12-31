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
        context.waitTicks(300);
        context.runOnClient(client -> {
            for (String id : new String[] {"imagen:gato", "fondo:evento", "flecha:calabaza"}) {
                var a = RemoteAssets.find(id);
                check(a != null && a.frames() > 1, id + (a == null ? " no llegó" : " cuadros=" + a.frames()
                        + " columnas=" + a.columns() + " demora=" + a.delay() + " tamaño=" + a.width() + "x" + a.height()));
            }
            VisualAppearance.remoteCursor = "flecha:calabaza";
            client.gui.setScreen(new ServerScreen(null, "ejemplo"));
        });
        context.getInput().setCursorPos(1100, 850);
        for (int shot = 1; shot <= 3; shot++) {
            context.waitTicks(25);
            context.takeScreenshot(shot + "-gif");
        }
        context.runOnClient(client -> client.gui.setScreen(new VisualLibraryScreen(null)));
        context.waitTicks(10);
        context.takeScreenshot("4-biblioteca-fondos");
        context.setScreen(TitleScreen::new);
        context.waitTicks(10);
    }
}
