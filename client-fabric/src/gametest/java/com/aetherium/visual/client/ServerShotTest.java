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

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(10);
        connect(context);
        console(context, "clear Player0");
        for (String give : new String[] {"diamond_helmet", "elytra", "diamond 5",
                "gold_nugget[custom_name=\"Anillo de oro\"]", "dirt 3"}) {
            console(context, "give Player0 " + give);
        }
        console(context, "effect give Player0 speed 600 1 true");
        context.waitTicks(100);
        openInventory(context);
        check(rpg(context), "se abre con I");

        click(context, "slotAt", 36);
        click(context, "slotAt", 5);
        expect(item(context, 5), "diamond_helmet", "casco equipado");
        click(context, "slotAt", 37);
        click(context, "extraAt", 1);
        expect(extra(context, 1), "elytra", "élitros en capa");
        click(context, "slotAt", 39);
        click(context, "extraAt", 0);
        expect(extra(context, 0), "Anillo de oro", "anillo");
        click(context, "slotAt", 38);
        click(context, "extraAt", 2);
        expect(carried(context), "diamond x4", "gema: queda el resto en el cursor");
        click(context, "slotAt", 38);
        click(context, "slotAt", 40);
        click(context, "slotAt", 45);
        expect(item(context, 45), "dirt x3", "mano izquierda");

        click(context, "slotAt", 38);
        click(context, "slotAt", 9);
        expect(item(context, 9), "diamond x4", "mochila");
        click(context, "slotAt", 9);
        double[] gap = context.computeOnClient(client -> {
            double g = client.getWindow().getGuiScale();
            return new double[] {(client.getWindow().getGuiScaledWidth() - 14) * g, 40 * g};
        });
        context.getInput().setCursorPos(gap[0], gap[1]);
        context.waitTicks(3);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(10);
        expect(carried(context), "diamond x4", "clic en hueco del panel no tira el objeto");
        click(context, "slotAt", 38);
        context.getInput().setCursorPos(2, 2);
        context.waitTicks(10);
        context.takeScreenshot("d01-inventario-427");

        clickButton(context, "Tecla: I");
        press(context, InputConstants.KEY_E);
        context.takeScreenshot("d02-tecla-e-rechazada");
        check(key(context).equals("key.keyboard.i") && rpg(context), "E rechazada (" + key(context) + ")");
        press(context, InputConstants.KEY_W);
        check(key(context).equals("key.keyboard.i"), "W (ya usada) rechazada (" + key(context) + ")");
        press(context, InputConstants.KEY_K);
        check(key(context).equals("key.keyboard.k"), "K guardada (" + key(context) + ")");
        context.takeScreenshot("d03-tecla-k");
        press(context, InputConstants.KEY_K);
        check(context.computeOnClient(client -> client.gui.screen() == null), "K cierra el inventario");
        press(context, InputConstants.KEY_I);
        check(!rpg(context), "I ya no abre");
        press(context, InputConstants.KEY_K);
        check(rpg(context), "K abre");
        clickButton(context, "Tecla: K");
        press(context, InputConstants.KEY_ESCAPE);
        check(key(context).equals("key.keyboard.k") && rpg(context), "Esc cancela sin cerrar");
        clickButton(context, "Volver");
        check(context.computeOnClient(client -> client.gui.screen() == null), "Volver cierra");
        context.runOnClient(client -> {
            InventoryKey.mapping().setKey(InputConstants.getKey("key.keyboard.e"));
            net.minecraft.client.KeyMapping.resetMapping();
        });
        context.waitTicks(5);
        check(key(context).equals("key.keyboard.i"), "E puesta desde Controles se revierte (" + key(context) + ")");

        context.getInput().resizeWindow(1920, 1017);
        context.waitTicks(20);
        openInventory(context);
        context.takeScreenshot("d04-inventario-grande");
        context.getInput().resizeWindow(640, 480);
        context.waitTicks(20);
        context.takeScreenshot("d05-inventario-320");
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(20);
        context.getInput().setCursorPos(2, 2);
        show(context, "e01-menu", () -> new MainMenuScreen());
        show(context, "e02-tienda", () -> new ShopScreen(null));
        show(context, "e03-subasta", () -> new AuctionScreen(null));
        context.setScreen(() -> new VisualLibraryScreen(null));
        context.waitTicks(10);
        context.takeScreenshot("e04-biblioteca");
        clickButton(context, "Volver al menú");
        context.setScreen(() -> new VisualLibraryScreen(null));
        context.waitTicks(10);
        show(context, "e05-razas", () -> new CharacterScreen(null, true));
        show(context, "e06-rangos", () -> new RankScreen(null));
        show(context, "e07-mercado", () -> new MenuSectionScreen(null, "market", "Mercado de jugadores", null));
        show(context, "e08-comercio", () -> new CommerceScreen(null));
        leave(context);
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
