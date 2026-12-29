package com.aetherium.auth.client;

import net.minecraft.client.gui.components.EditBox;

final class LoginScreen extends AuthScreen {
    private EditBox name;
    private EditBox password;

    LoginScreen() {
        super("login", "Iniciar sesión");
    }

    @Override
    protected void init() {
        String oldName = name == null ? "" : name.getValue();
        String oldPassword = password == null ? "" : password.getValue();
        name = field(655, 1090, 468, "Nombre de usuario", 20, oldName, null);
        password = field(655, 1090, 556, "Contraseña", 64, oldPassword, () -> true);
        hotspot(582, 616, 1090, 708, "Iniciar Sesión",
                () -> send(AuthPayloads.LOGIN, name.getValue(), password.getValue()));
        hotspot(668, 794, 966, 858, "Volver", () -> open(new WelcomeScreen()));
        setInitialFocus(name);
    }
}
