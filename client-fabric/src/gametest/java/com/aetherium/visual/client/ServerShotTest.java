package com.aetherium.visual.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

@SuppressWarnings("UnstableApiUsage")
public final class ServerShotTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) {
        System.out.println("@@CHECK " + (ok ? "OK " : "FALLO ") + what);
    }

    private static void console(ClientGameTestContext context, String command) {
        context.runOnClient(client -> {
            try {
                java.nio.file.Files.writeString(java.nio.file.Path.of("/tmp/srv/consola"), command + "\n");
            } catch (java.io.IOException exception) {
                throw new java.io.UncheckedIOException(exception);
            }
        });
        context.waitTicks(8);
    }

    private static String item(ClientGameTestContext context, int slot) {
        return context.computeOnClient(client -> {
            var stack = client.player.inventoryMenu.getSlot(slot).getItem();
            return stack.isEmpty() ? "-" : stack.getItem() + " x" + stack.getCount();
        });
    }

    private static String extra(ClientGameTestContext context, int slot) {
        return context.computeOnClient(client -> {
            var stack = ExtraSlots.get(slot);
            return stack.isEmpty() ? "-" : stack.getItem() + " x" + stack.getCount() + " " + stack.getHoverName().getString();
        });
    }

    private static String carried(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            var stack = client.player.inventoryMenu.getCarried();
            return stack.isEmpty() ? "-" : stack.getItem() + " x" + stack.getCount();
        });
    }

    private static void expect(String got, String wanted, String what) {
        check(got.contains(wanted), what + " (es: " + got + ")");
    }

    private static void connect(ClientGameTestContext context) {
        context.runOnClient(client -> ConnectScreen.startConnecting(new TitleScreen(), client,
                ServerAddress.parseString("127.0.0.1:25565"),
                new ServerData("prueba", "127.0.0.1:25565", ServerData.Type.OTHER), false, null));
        context.waitFor(client -> client.player != null, 600);
        context.waitTicks(100);
    }

    private static void openInventory(ClientGameTestContext context) {
        context.runOnClient(client -> client.gui.setScreen(null));
        context.waitTicks(3);
        context.getInput().pressKey(InputConstants.KEY_I);
        context.waitTicks(20);
        context.runOnClient(client -> System.out.println("@@CHECK pantalla: " + client.gui.screen()));
    }

    private static void leave(ClientGameTestContext context) {
        console(context, "kick Player0");
        context.waitTicks(30);
        context.setScreen(TitleScreen::new);
        context.waitTicks(10);
    }

    private static void press(ClientGameTestContext context, int key) {
        context.getInput().pressKey(key);
        context.waitTicks(10);
    }

    /** Clic en una ranura: field = slotAt o extraAt de la pantalla abierta. */
    private static void click(ClientGameTestContext context, String field, int index) {
        double[] at = context.computeOnClient(client -> {
            try {
                var f = RpgInventoryScreen.class.getDeclaredField(field);
                f.setAccessible(true);
                int[] p = ((int[][]) f.get(client.gui.screen()))[index];
                double g = client.getWindow().getGuiScale();
                return new double[] {(p[0] + 8) * g, (p[1] + 8) * g};
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        });
        context.getInput().setCursorPos(at[0], at[1]);
        context.waitTicks(3);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(12);
    }

    private static boolean rpg(ClientGameTestContext context) {
        return context.computeOnClient(client -> client.gui.screen() instanceof RpgInventoryScreen);
    }

    private static String key(ClientGameTestContext context) {
        return context.computeOnClient(client -> InventoryKey.mapping().saveString());
    }

    private static void show(ClientGameTestContext context, String shot,
                             java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> screen) {
        context.setScreen(screen);
        context.waitTicks(20);
        context.takeScreenshot(shot);
    }

    private static int count(ClientGameTestContext context, net.minecraft.world.item.Item item) {
        return context.computeOnClient(client -> client.player.getInventory().countItem(item));
    }

    private static void log(ClientGameTestContext context, String what) {
        context.runOnClient(client -> System.out.println("@@CHECK " + what + " | aviso=" + EconomyClient.notice()
                + " | saldo=" + EconomyClient.balance + " | subasta="
                + (AuctionData.result == null ? "-" : AuctionData.result.operation() + " " + AuctionData.result.success() + " " + AuctionData.result.message())));
    }

    private static void clickIcon(ClientGameTestContext context, int index) {
        double[] at = context.computeOnClient(client -> {
            int n = 0;
            for (var child : client.gui.screen().children()) {
                if (child instanceof AbstractWidget w && w.getMessage().getString().isEmpty() && n++ == index) {
                    double s = client.getWindow().getGuiScale();
                    return new double[] {(w.getX() + w.getWidth() / 2.0) * s, (w.getY() + w.getHeight() / 2.0) * s};
                }
            }
            return null;
        });
        check(at != null, "emblema " + index);
        if (at == null) return;
        context.getInput().setCursorPos(at[0], at[1]);
        context.waitTicks(2);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(40);
    }

    private static boolean on(ClientGameTestContext context, Class<?> type) {
        return context.computeOnClient(client -> type.isInstance(client.gui.screen()));
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.getInput().setCursorPos(2, 2);
        context.waitTicks(5);
        context.takeScreenshot(name);
    }

    private static void search(ClientGameTestContext context, String text) {
        context.runOnClient(client -> {
            for (var child : client.gui.screen().children()) {
                if (child instanceof net.minecraft.client.gui.components.EditBox box) {
                    box.setValue(text);
                    return;
                }
            }
        });
        context.waitTicks(10);
    }

    private static void pause(ClientGameTestContext context) {
        context.runOnClient(client -> client.gui.setScreen(null));
        context.waitTicks(3);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(20);
    }

    private static void current(ClientGameTestContext context, String what) {
        context.runOnClient(client -> System.out.println("@@CHECK " + what + ": "
                + (client.gui.screen() == null ? "juego" : client.gui.screen().getClass().getSimpleName())));
    }

    private static void list(ClientGameTestContext context) {
        context.runOnClient(client -> {
            for (var child : client.gui.screen().children()) {
                if (child instanceof AbstractWidget w) System.out.println("@@CHECK widget " + w.getClass().getSimpleName()
                        + " \"" + w.getMessage().getString() + "\"");
            }
        });
    }

    private static void snap(ClientGameTestContext context, String name) {
        context.getInput().setCursorPos(2, 2);
        context.waitTicks(8);
        context.takeScreenshot(name);
        current(context, name);
    }

    private static void visit(ClientGameTestContext context, String label, String name) {
        clickButton(context, label);
        context.waitTicks(20);
        snap(context, name);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(10);
        connect(context);
        context.waitTicks(100);
        pause(context);
        snap(context, "f01-pausa");
        context.runOnClient(client -> {
            client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
            client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(1.0);
        });
        visit(context, "Options...", "f02-opciones");
        visit(context, "Music & Sounds...", "f03-barras-0-y-100");
        // Clic en los extremos y en el centro de la barra general.
        for (double where : new double[] {150, 0, -150}) {
            double[] bar = context.computeOnClient(client -> {
                double g = client.getWindow().getGuiScale();
                return new double[] {(client.getWindow().getGuiScaledWidth() / 2.0 + where) * g, 50 * g};
            });
            context.getInput().setCursorPos(bar[0], bar[1]);
            context.waitTicks(3);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(10);
            context.runOnClient(client -> System.out.println("@@CHECK clic en " + where + " -> volumen "
                    + client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).get()));
        }
        snap(context, "f04-barra-tras-clic");
        press(context, InputConstants.KEY_ESCAPE);
        // Cambio del fondo elegido en la Biblioteca Visual.
        context.runOnClient(client -> VisualAppearance.background = 4);
        snap(context, "f05-opciones-otro-fondo");
        visit(context, "Video Settings...", "f06-video");
        press(context, InputConstants.KEY_ESCAPE);
        visit(context, "Controls...", "f07-controles");
        context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(client.gui.screen(), client.options)));
        context.waitTicks(20);
        snap(context, "f08-teclas");
        press(context, InputConstants.KEY_ESCAPE);
        press(context, InputConstants.KEY_ESCAPE);
        context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.options.LanguageSelectScreen(client.gui.screen(), client.options, client.getLanguageManager())));
        context.waitTicks(20);
        snap(context, "f09-idioma");
        press(context, InputConstants.KEY_ESCAPE);
        press(context, InputConstants.KEY_ESCAPE);
        visit(context, "Statistics", "f10-estadisticas");
        press(context, InputConstants.KEY_ESCAPE);
        visit(context, "Advancements", "f11-progresos");
        press(context, InputConstants.KEY_ESCAPE);
        context.runOnClient(client -> client.gui.setScreen(null));
        context.waitTicks(10);
        context.getInput().holdKey(InputConstants.KEY_F3);
        press(context, InputConstants.KEY_ESCAPE);
        context.getInput().releaseKey(InputConstants.KEY_F3);
        snap(context, "f12-f3-esc");
        context.runOnClient(client -> client.gui.setScreen(null));
        context.waitTicks(10);
        openInventory(context);
        snap(context, "f13-inventario");
        context.runOnClient(client -> client.gui.setScreen(null));
        context.waitTicks(10);
        leave(context);
        context.setScreen(TitleScreen::new);
        context.waitTicks(20);
        clickButton(context, "Options...");
        context.waitTicks(20);
        snap(context, "f14-opciones-desde-titulo");
        context.setScreen(TitleScreen::new);
        context.waitTicks(10);
    }

    private static void clickButton(ClientGameTestContext context, String label) {
        double[] at = context.computeOnClient(client -> {
            for (var child : client.gui.screen().children()) {
                if (child instanceof AbstractWidget w && w.getMessage().getString().equals(label)) {
                    double s = client.getWindow().getGuiScale();
                    return new double[] {(w.getX() + w.getWidth() / 2.0) * s, (w.getY() + w.getHeight() / 2.0) * s};
                }
            }
            return null;
        });
        check(at != null, "botón " + label);
        if (at == null) return;
        context.getInput().setCursorPos(at[0], at[1]);
        context.waitTicks(2);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(10);
    }
}
