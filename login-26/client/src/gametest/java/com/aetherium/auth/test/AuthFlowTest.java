package com.aetherium.auth.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public class AuthFlowTest implements FabricClientGameTest {
    // En 26.x el teclado usa códigos SDL: se toma la constante del juego.
    private static final int ESC = InputConstants.KEY_ESCAPE;
    private ClientGameTestContext context;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        context.getInput().resizeWindow(1280, 720);

        connect();
        waitScreen("WelcomeScreen");
        // Tiempo para que llegue el fondo del servidor.
        context.waitTicks(200);
        shot("01-bienvenida");

        // Esc no saca de las pantallas; el botón Desconectarse vuelve a la lista de servidores.
        escKeeps("WelcomeScreen");
        click(633, 747);
        waitScreen("RegisterScreen");
        escKeeps("RegisterScreen");
        click(147, 860);
        waitScreen("WelcomeScreen");
        click(1044, 747);
        waitScreen("LoginScreen");
        escKeeps("LoginScreen");
        click(817, 826);
        waitScreen("WelcomeScreen");
        click(170, 860);
        waitScreen("JoinMultiplayerScreen");
        shot("14-desconectado");
        System.out.println("CARGA: Esc bloqueado y Desconectarse OK");
        connect();
        waitScreen("WelcomeScreen");

        click(633, 747);
        waitScreen("RegisterScreen");
        shot("02-registro-vacio");
        click(30 + 117, 860);
        waitScreen("WelcomeScreen");
        click(633, 747);
        waitScreen("RegisterScreen");
        type(900, 396, "Kevin_1");
        type(900, 505, "Abcdef1!");
        type(900, 613, "Abcdef1?");
        click(837, 834);
        context.waitTicks(20);
        shot("03-no-coinciden");
        requireScreen("RegisterScreen");

        click(30 + 117, 860);
        waitScreen("WelcomeScreen");
        click(633, 747);
        waitScreen("RegisterScreen");
        type(900, 396, "Kevin_1");
        type(900, 505, "Abcdef1!");
        type(900, 613, "Abcdef1!");
        click(1097, 505);
        context.waitTicks(10);
        shot("04-registro-lleno-ojo");
        click(837, 834);
        waitScreen("LoadingScreen");
        long start = System.nanoTime();
        shot("10-carga-inicio");
        escKeeps("LoadingScreen");
        context.waitTicks(200);
        shot("11-carga-medio");
        requireScreen("LoadingScreen");
        waitNoScreen();
        long seconds = (System.nanoTime() - start) / 1_000_000_000L;
        System.out.println("CARGA duró " + seconds + " s");
        if (seconds < 17 || seconds > 27) throw new AssertionError("La carga duró " + seconds + " s");
        context.waitTicks(40);
        shot("05-dentro");

        // En creativo para que el personaje no muera en el Nether durante la prueba.
        command("gamemode creative");
        context.waitTicks(10);

        // Un salto corto no carga; uno lejano y un cambio de mundo sí.
        command("tp @s ~3 ~ ~");
        context.waitTicks(40);
        requireScreen("");
        command("tp @s 500 -60 500");
        waitScreen("LoadingScreen");
        long travel = System.nanoTime();
        waitNoScreen();
        long travelSeconds = (System.nanoTime() - travel) / 1_000_000_000L;
        System.out.println("CARGA de viaje duró " + travelSeconds + " s");
        if (travelSeconds < 3 || travelSeconds > 10) throw new AssertionError("Viaje: " + travelSeconds + " s");
        command("execute in minecraft:the_nether run tp @s 0 100 0");
        waitScreen("LoadingScreen");
        context.waitTicks(20);
        requireScreen("LoadingScreen");
        shot("12-carga-otro-mundo");
        waitNoScreen();
        System.out.println("CARGA por teletransporte y cambio de mundo OK");

        disconnect();
        connect();
        waitScreen("WelcomeScreen");
        click(1044, 747);
        waitScreen("LoginScreen");
        shot("06-login-vacio");
        type(870, 468, "Kevin_1");
        type(870, 556, "Mala123!");
        click(836, 662);
        context.waitTicks(80);
        shot("07-contrasena-mala");
        requireScreen("LoginScreen");

        click(817, 826);
        waitScreen("WelcomeScreen");
        click(1044, 747);
        waitScreen("LoginScreen");
        type(870, 468, "Kevin_1");
        type(870, 556, "Abcdef1!");
        click(836, 662);
        waitNoScreen();

        // Otra proporción de ventana: las zonas deben seguir sobre los dibujos.
        disconnect();
        context.getInput().resizeWindow(1024, 768);
        connect();
        waitScreen("WelcomeScreen");
        shot("08-bienvenida-4x3");
        click(1044, 747);
        waitScreen("LoginScreen");
        type(870, 468, "Kevin_1");
        type(870, 556, "Abcdef1!");
        shot("09-login-4x3");
        click(836, 662);
        waitNoScreen();
        disconnect();
        // Cinco fallos: expulsa y bloquea esta IP para esa cuenta.
        connect();
        waitScreen("WelcomeScreen");
        click(1044, 747);
        waitScreen("LoginScreen");
        type(870, 468, "Kevin_1");
        type(870, 556, "Mala123!");
        for (int i = 0; i < 5; i++) {
            click(836, 662);
            context.waitTicks(80);
        }
        waitScreen("DisconnectedScreen");
        shot("13-bloqueado");
        context.setScreen(TitleScreen::new);
        connect();
        waitScreen("DisconnectedScreen");
        System.out.println("CARGA y bloqueo por IP OK");
        // Fabric exige terminar en el menú principal.
        context.setScreen(TitleScreen::new);
        context.waitTicks(10);
    }

    private void connect() {
        context.runOnClient(client -> ConnectScreen.startConnecting(new TitleScreen(), client,
                ServerAddress.parseString("127.0.0.1:25565"),
                new ServerData("prueba", "127.0.0.1:25565", ServerData.Type.OTHER), false, null));
    }

    private void escKeeps(String screen) {
        context.getInput().pressKey(ESC);
        context.waitTicks(10);
        requireScreen(screen);
    }

    private void command(String command) {
        context.runOnClient(client -> client.player.connection.sendCommand(command));
    }

    private void disconnect() {
        context.waitTicks(20);
        context.getInput().pressKey(ESC);
        waitScreen("PauseScreen");
        context.clickScreenButton("menu.disconnect");
        context.waitTicks(60);
    }

    /** Clic real del ratón en coordenadas de la imagen original (1672x941). */
    private void click(int imageX, int imageY) {
        double[] size = context.computeOnClient(client ->
                new double[] {client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight()});
        context.getInput().setCursorPos(imageX * size[0] / 1672.0, imageY * size[1] / 941.0);
        context.waitTicks(2);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
    }

    private void type(int imageX, int imageY, String text) {
        click(imageX, imageY);
        context.getInput().typeChars(text);
        context.waitTicks(3);
    }

    private static String screenName(net.minecraft.client.Minecraft client) {
        return client.gui.screen() == null ? "" : client.gui.screen().getClass().getSimpleName();
    }

    private void waitScreen(String name) {
        try {
            context.waitFor(client -> screenName(client).equals(name), 600);
        } catch (AssertionError timeout) {
            shot("fallo");
            throw new AssertionError("Se esperaba " + name + " y hay "
                    + context.computeOnClient(client -> screenName(client) + " / jugador=" + (client.player != null)
                    + " / " + (client.gui.screen() == null ? "" : client.gui.screen().getTitle().getString())));
        }
        context.waitTicks(10);
    }

    private void waitNoScreen() {
        context.waitFor(client -> client.player != null && client.gui.screen() == null, 2400);
    }

    private void requireScreen(String name) {
        String actual = context.computeOnClient(AuthFlowTest::screenName);
        if (!actual.equals(name)) throw new AssertionError("Se esperaba " + name + " y hay " + actual);
    }

    private void shot(String name) {
        context.takeScreenshot(name);
    }
}
