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

    @Override
    public void runTest(ClientGameTestContext context) {
        var emerald = net.minecraft.world.item.Items.EMERALD;
        var stone = net.minecraft.world.item.Items.STONE;
        var bread = net.minecraft.world.item.Items.BREAD;
        var sword = net.minecraft.world.item.Items.DIAMOND_SWORD;
        var apple = net.minecraft.world.item.Items.GOLDEN_APPLE;
        var dirt = net.minecraft.world.item.Items.DIRT;
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(10);
        connect(context);
        console(context, "clear Player0");
        console(context, "aetheriumcontrol seed");
        context.waitTicks(20);

        // 1. Tienda general desde el icono
        context.setScreen(() -> new CommerceScreen(null));
        context.waitTicks(20);
        clickIcon(context, 0);
        long started = System.currentTimeMillis();
        context.waitFor(client -> EconomyClient.catalog.size() > 1500, 2400);
        System.out.println("@@CHECK primera carga del catálogo (ms tras el icono): " + (System.currentTimeMillis() - started));
        context.waitTicks(10);
        check(on(context, CatalogScreen.class), "icono abre el catálogo");
        int size = context.computeOnClient(client -> EconomyClient.catalog.size());
        check(size > 900, "catálogo completo: " + size);
        context.runOnClient(client -> {
            for (String id : new String[] {"BLOQUES", "DECORACION", "MINERALES", "COMIDA", "ARMADURA", "HERRAMIENTAS",
                    "COMBATE", "REDSTONE", "TRANSPORTE", "OTROS"}) {
                int n = 0;
                for (String material : EconomyClient.catalog.keySet()) {
                    var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                            net.minecraft.resources.Identifier.tryParse(material.toLowerCase(java.util.Locale.ROOT)));
                    if (CatalogScreen.matches(id, material, new net.minecraft.world.item.ItemStack(item))) n++;
                }
                System.out.println("@@CHECK categoria " + id + " = " + n);
            }
        });
        shot(context, "a01-catalogo");
        clickButton(context, "Comida");
        shot(context, "a02-comida");
        search(context, "bread");
        clickButton(context, "Comprar 1");
        context.waitTicks(30);
        log(context, "compra x1");
        shot(context, "a03-comprado");
        clickButton(context, "Reclamar");
        context.waitTicks(40);
        check(count(context, bread) == 1, "reclamar entrega 1 pan: " + count(context, bread));
        log(context, "reclamo tienda");
        search(context, "");
        clickButton(context, "Todo");
        search(context, "stone");
        clickButton(context, "x1");
        clickButton(context, "x8");
        clickButton(context, "x16");
        clickButton(context, "Comprar 64");
        context.waitTicks(30);
        log(context, "compra x64 por comando");
        clickButton(context, "Reclamar");
        context.waitTicks(40);
        int bought = context.computeOnClient(client -> {
            int total = 0;
            for (var stack : client.player.getInventory().getNonEquipmentItems()) total += stack.getCount();
            return total;
        });
        check(bought == 65, "x64 entregado (total de objetos 65): " + bought);
        context.runOnClient(client -> client.gui.setScreen(null));
        context.waitTicks(10);
        context.runOnClient(client -> EconomyClient.clear());
        context.waitTicks(200);
        context.runOnClient(client -> client.player.connection.sendCommand("tienda"));
        context.waitTicks(100);
        check(on(context, CatalogScreen.class), "/tienda escrito abre la interfaz");

        // 2. Subastas
        context.runOnClient(client -> client.gui.setScreen(null));
        console(context, "clear Player0");
        console(context, "item replace entity Player0 hotbar.0 with diamond_sword");
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
        context.waitTicks(20);
        context.setScreen(() -> new CommerceScreen(null));
        context.waitTicks(20);
        clickIcon(context, 1);
        shot(context, "b01-subasta-activas");
        clickButton(context, "Pujar mínimo");
        context.waitTicks(40);
        log(context, "puja");
        shot(context, "b02-puja");
        clickButton(context, "Publicar objeto en mano");
        context.waitTicks(40);
        log(context, "publicar");
        check(count(context, sword) == 0, "la espada queda en custodia");
        clickButton(context, "Mis subastas");
        context.waitTicks(30);
        shot(context, "b03-mis-subastas");
        clickButton(context, "Cancelar");
        context.waitTicks(50);
        log(context, "cancelar");
        shot(context, "b04-cancelada");
        long claim = context.computeOnClient(client -> AuctionData.claimables.isEmpty() ? -1L : AuctionData.claimables.get(0).id());
        clickButton(context, "Reclamar #" + claim);
        context.waitTicks(50);
        log(context, "reclamar subasta");
        check(count(context, sword) == 1, "la espada vuelve: " + count(context, sword));

        // 3. Mercado de jugadores
        console(context, "clear Player0");
        console(context, "item replace entity Player0 hotbar.0 with dirt 5");
        context.waitTicks(20);
        context.setScreen(() -> new CommerceScreen(null));
        context.waitTicks(20);
        clickIcon(context, 2);
        check(on(context, PlayerMarketScreen.class), "icono abre el mercado");
        shot(context, "c01-mercado");
        clickButton(context, "Comprar");
        clickButton(context, "¿Confirmar?");
        context.waitTicks(50);
        log(context, "compra a jugador");
        shot(context, "c02-comprado");
        clickButton(context, "Reclamar (1)");
        context.waitTicks(50);
        check(count(context, emerald) == 3, "llegan 3 esmeraldas: " + count(context, emerald));
        clickButton(context, "Vender lo que tengo en la mano");
        context.waitTicks(50);
        log(context, "vender");
        check(count(context, dirt) == 0, "la tierra sale de la mano");
        clickButton(context, "Mis ofertas");
        context.waitTicks(30);
        shot(context, "c03-mis-ofertas");
        clickButton(context, "Cancelar");
        context.waitTicks(50);
        clickButton(context, "Reclamar (1)");
        context.waitTicks(50);
        log(context, "cancelar y reclamar");
        check(count(context, dirt) == 5, "la tierra vuelve: " + count(context, dirt));

        // 4. Ventana mínima
        context.getInput().resizeWindow(640, 480);
        context.waitTicks(20);
        console(context, "aetheriumcontrol seed");
        context.waitTicks(20);
        context.setScreen(() -> new CommerceScreen(null));
        context.waitTicks(10);
        clickIcon(context, 0);
        context.waitTicks(80);
        shot(context, "d01-catalogo-320");
        context.setScreen(() -> new AuctionScreen(null));
        context.waitTicks(40);
        shot(context, "d02-subasta-320");
        context.setScreen(() -> new PlayerMarketScreen(null));
        context.waitTicks(40);
        shot(context, "d03-mercado-320");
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
