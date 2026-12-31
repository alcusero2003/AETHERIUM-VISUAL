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

    /** Coordenadas dentro del panel de 318x176, posición del objeto. */
    private static void clickPanel(ClientGameTestContext context, int px, int py) {
        double[] at = context.computeOnClient(client -> {
            double s = client.getWindow().getGuiScale();
            int left = (client.getWindow().getGuiScaledWidth() - 318) / 2;
            int top = (client.getWindow().getGuiScaledHeight() - 176) / 2;
            return new double[] {(left + px + 8) * s, (top + py + 8) * s};
        });
        context.getInput().setCursorPos(at[0], at[1]);
        context.waitTicks(3);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(12);
    }

    private static void hotbar(ClientGameTestContext context, int slot) {
        clickPanel(context, 146 + slot * 18, 152);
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

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(10);
        connect(context);
        console(context, "clear Player0");
        for (String give : new String[] {"diamond_helmet", "iron_chestplate", "elytra", "diamond 5",
                "gold_nugget[custom_name=\"Anillo de oro\"]", "dirt 3", "oak_log", "iron_leggings", "iron_boots"}) {
            console(context, "give Player0 " + give);
        }
        console(context, "effect give Player0 speed 600 0 true");
        context.waitTicks(20);
        openInventory(context);
        context.takeScreenshot("c01-inicio");

        hotbar(context, 0);
        expect(carried(context), "diamond_helmet", "tomar el casco");
        clickPanel(context, 10, 26);
        expect(item(context, 5), "diamond_helmet", "casco equipado");

        context.getInput().holdShift();
        hotbar(context, 1);
        hotbar(context, 7);
        hotbar(context, 8);
        context.getInput().releaseShift();
        context.waitTicks(5);
        expect(item(context, 6), "iron_chestplate", "pechera con shift");
        expect(item(context, 7), "iron_leggings", "pantalón con shift");
        expect(item(context, 8), "iron_boots", "botas con shift");

        hotbar(context, 2);
        clickPanel(context, 118, 46);
        expect(extra(context, 1), "elytra", "élitros en ranura de capa");
        expect(carried(context), "-", "cursor vacío tras poner élitros");

        hotbar(context, 3);
        clickPanel(context, 22, 122);
        expect(extra(context, 2), "diamond x1", "una sola gema");
        expect(carried(context), "diamond x4", "el resto queda en el cursor");
        hotbar(context, 3);

        hotbar(context, 4);
        clickPanel(context, 118, 66);
        expect(extra(context, 0), "Anillo de oro", "anillo por nombre");

        hotbar(context, 5);
        clickPanel(context, 42, 122);
        expect(extra(context, 3), "-", "tierra rechazada como gema");
        expect(carried(context), "dirt x3", "la tierra sigue en el cursor");
        clickPanel(context, 118, 26);
        expect(item(context, 45), "dirt x3", "mano izquierda");

        hotbar(context, 6);
        clickPanel(context, 172, 26);
        expect(item(context, 0), "oak_planks", "fabricación 2x2");
        clickPanel(context, 236, 35);
        expect(carried(context), "oak_planks x4", "tomar el resultado");
        clickPanel(context, 146, 86);
        expect(item(context, 9), "oak_planks x4", "guardar en la mochila");

        clickPanel(context, 118, 200);
        clickPanel(context, 118, 66);
        context.takeScreenshot("c02-equipado");
        expect(carried(context), "gold_nugget", "sacar el anillo");
        expect(extra(context, 0), "-", "ranura de anillo vacía");
        clickPanel(context, 118, 66);
        expect(extra(context, 0), "Anillo de oro", "anillo devuelto");

        context.getInput().pressKey(InputConstants.KEY_E);
        context.waitTicks(10);
        check(context.computeOnClient(client -> client.gui.screen() == null), "E cierra el inventario");
        leave(context);
        connect(context);
        openInventory(context);
        expect(item(context, 5), "diamond_helmet", "casco tras reconectar");
        expect(extra(context, 0), "Anillo de oro", "anillo tras reconectar");
        expect(extra(context, 1), "elytra", "élitros tras reconectar");
        expect(extra(context, 2), "diamond x1", "gema tras reconectar");
        int diamonds = context.computeOnClient(client -> {
            int count = 0;
            for (var slot : client.player.inventoryMenu.slots) {
                if (slot.getItem().getItem().toString().endsWith(":diamond")) count += slot.getItem().getCount();
            }
            return count;
        });
        check(diamonds == 4, "sin duplicados: 4 diamantes en la mochila (hay " + diamonds + ")");

        console(context, "kill Player0");
        context.waitTicks(30);
        context.runOnClient(client -> client.player.respawn());
        context.waitTicks(60);
        openInventory(context);
        expect(extra(context, 0), "Anillo de oro", "anillo tras morir");
        expect(item(context, 5), "-", "la armadura normal se cae al morir");

        context.getInput().resizeWindow(1920, 1017);
        context.waitTicks(20);
        context.takeScreenshot("c03-grande");
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(20);
        clickButton(context, "Clásico");
        context.takeScreenshot("c04-clasico");
        openInventory(context);
        clickButton(context, "Menú");
        context.takeScreenshot("c05-menu");
        console(context, "clear Player0");
        console(context, "give Player0 iron_chestplate");
        console(context, "give Player0 iron_leggings");
        context.waitTicks(20);
        openInventory(context);
        context.getInput().holdKey(InputConstants.KEY_LSHIFT);
        context.waitTicks(3);
        hotbar(context, 0);
        context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
        context.waitTicks(5);
        System.out.println("@@CHECK rpg holdKey: pechera=" + item(context, 6) + " cursor=" + carried(context));
        context.getInput().holdShift();
        context.waitTicks(3);
        hotbar(context, 1);
        context.getInput().releaseShift();
        context.waitTicks(5);
        System.out.println("@@CHECK rpg holdShift: pantalon=" + item(context, 7) + " cursor=" + carried(context));
        context.runOnClient(client -> {
            var screen = client.gui.screen();
            int left = (client.getWindow().getGuiScaledWidth() - 318) / 2;
            int top = (client.getWindow().getGuiScaledHeight() - 176) / 2;
            client.player.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        });
        console(context, "clear Player0");
        console(context, "give Player0 iron_boots");
        context.waitTicks(30);
        openInventory(context);
        context.runOnClient(client -> {
            int left = (client.getWindow().getGuiScaledWidth() - 318) / 2;
            int top = (client.getWindow().getGuiScaledHeight() - 176) / 2;
            var event = new net.minecraft.client.input.MouseButtonEvent(left + 154, top + 160,
                    new net.minecraft.client.input.MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOD_SHIFT));
            System.out.println("@@CHECK evento con shift: " + event.hasShiftDown());
            client.gui.screen().mouseMoved(left + 154, top + 160);
        });
        double[] boots = context.computeOnClient(client -> {
            double g = client.getWindow().getGuiScale();
            return new double[] {((client.getWindow().getGuiScaledWidth() - 318) / 2 + 154) * g,
                    ((client.getWindow().getGuiScaledHeight() - 176) / 2 + 160) * g};
        });
        context.getInput().setCursorPos(boots[0], boots[1]);
        context.waitTicks(5);
        context.runOnClient(client -> {
            int left = (client.getWindow().getGuiScaledWidth() - 318) / 2;
            int top = (client.getWindow().getGuiScaledHeight() - 176) / 2;
            var event = new net.minecraft.client.input.MouseButtonEvent(left + 154, top + 160,
                    new net.minecraft.client.input.MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOD_SHIFT));
            client.gui.screen().mouseClicked(event, false);
            client.gui.screen().mouseReleased(event);
        });
        context.waitTicks(15);
        expect(item(context, 8), "iron_boots", "shift+clic equipa las botas (evento directo)");
        console(context, "gamemode creative Player0");
        context.waitTicks(20);
        openInventory(context);
        context.takeScreenshot("c06-creativo");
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
