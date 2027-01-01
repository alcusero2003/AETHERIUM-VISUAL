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

    private static void type(ClientGameTestContext context, String text) {
        context.getInput().typeChars(text);
        context.waitTicks(3);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(10);
        connect(context);
        context.waitTicks(100);
        console(context, "op Player0");
        talk(context, "11111111-1111-1111-1111-111111111111");
        context.waitTicks(60);
        snap(context, "p01-saludo");
        // Sin permisos de administrador: así se ve lo que ve un jugador normal.
        tap(context, "Adiós");
        console(context, "deop Player0");
        talkAgain(context);
        context.waitTicks(60);
        snap(context, "p02-jugador-normal");
        type(context, "Hola Tomas, ¿qué opinas de los dragones e ir de pesca?");
        press(context, InputConstants.KEY_RETURN);
        snap(context, "p03-pensando");
        context.waitTicks(80);
        snap(context, "p04-respuesta");
        type(context, "¿y te acuerdas de lo que te dije?");
        tap(context, "Enviar");
        context.waitTicks(80);
        snap(context, "p05-segunda-respuesta");
        context.runOnClient(client -> client.player.connection.sendCommand("balance"));
        context.waitTicks(40);
        tap(context, "Contratar 500 AC");
        context.waitTicks(60);
        snap(context, "p06-contratado");
        type(context, "gracias por aceptar");
        press(context, InputConstants.KEY_RETURN);
        context.waitTicks(80);
        tap(context, "Seguir");
        console(context, "data merge entity @e[type=villager,limit=1] {NoAI:0b}");
        console(context, "execute at Player0 run tp @e[type=villager,limit=1] ~ ~ ~6");
        context.waitTicks(10);
        distance(context, "antes de Ven aqui");
        tap(context, "Ven aquí");
        context.waitTicks(120);
        distance(context, "despues de Ven aqui");
        tap(context, "Detente");
        snap(context, "p07-seguir");
        tap(context, "Militar");
        tap(context, "Alistar");
        tap(context, "Cambiar rol");
        tap(context, "Defender");
        snap(context, "p08-militar");
        tap(context, "Ruta");
        tap(context, "Marcar punto");
        snap(context, "p09-ruta");
        context.getInput().resizeWindow(640, 480);
        context.waitTicks(20);
        snap(context, "p10-chica");
        context.getInput().resizeWindow(1280, 720);
        context.waitTicks(20);
        snap(context, "p11-grande");
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(20);
        type(context, "provoca un error");
        press(context, InputConstants.KEY_RETURN);
        context.waitTicks(80);
        snap(context, "p12-ia-caida");
        tap(context, "Trato");
        tap(context, "Estado");
        tap(context, "Despedir");
        snap(context, "p13-confirmar-despido");
        tap(context, "Despedir");
        context.waitTicks(20);
        snap(context, "p14-despedido");
        tap(context, "Adiós");
        current(context, "tras Adios");
        context.runOnClient(client -> client.player.connection.sendCommand("balance"));
        context.waitTicks(40);
        context.takeScreenshot("p15-saldo-final");
        leave(context);
    }

    private static void talk(ClientGameTestContext context, String id) {
        context.runOnClient(client -> client.gui.setScreen(null));
        console(context, "execute at Player0 run tp Player0 ~ ~ ~ 0 0");
        context.runOnClient(client -> client.player.connection.sendCommand("aenpc spawn " + id));
        context.waitTicks(20);
        console(context, "execute as @e[type=villager] run data merge entity @s {NoAI:1b,Silent:1b}");
        console(context, "execute at Player0 run tp @e[type=villager,limit=1] ~ ~ ~2 180 0");
        context.waitTicks(20);
        talkAgain(context);
    }

    private static void talkAgain(ClientGameTestContext context) {
        context.getInput().setCursorPos(427, 240);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(40);
        current(context, "tras clic derecho");
    }

    /** Clic en un botón por su texto, con o sin la marca de pestaña activa. */
    private static void tap(ClientGameTestContext context, String label) {
        boolean marked = context.computeOnClient(client -> client.gui.screen() != null && client.gui.screen().children().stream()
                .anyMatch(child -> child instanceof AbstractWidget w && w.getMessage().getString().equals("» " + label)));
        clickButton(context, marked ? "» " + label : label);
        context.waitTicks(15);
    }

    private static void distance(ClientGameTestContext context, String what) {
        context.runOnClient(client -> {
            for (var entity : client.level.entitiesForRendering()) {
                if (entity instanceof net.minecraft.world.entity.npc.villager.Villager) {
                    System.out.println("@@CHECK " + what + ": " + entity.distanceTo(client.player));
                }
            }
        });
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
