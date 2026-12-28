package com.aetherium.auth.client;

import net.minecraft.client.gui.components.EditBox;

final class RegisterScreen extends AuthScreen {
    private EditBox name;
    private EditBox password;
    private EditBox confirm;
    private boolean showPassword;
    private boolean showConfirm;

    RegisterScreen() {
        super("register", "Registro de cuenta");
    }

    @Override
    protected void init() {
        String oldName = name == null ? "" : name.getValue();
        String oldPassword = password == null ? "" : password.getValue();
        String oldConfirm = confirm == null ? "" : confirm.getValue();
        name = field(668, 1105, 396, "Ej: KevinGamer", 20, oldName, null);
        password = field(668, 1064, 505, "Ingresa tu contraseña", 64, oldPassword, () -> !showPassword);
        confirm = field(668, 1064, 613, "Repite tu contraseña", 64, oldConfirm, () -> !showConfirm);
        hotspot(1074, 488, 1120, 522, "Mostrar contraseña", () -> showPassword = !showPassword);
        hotspot(1074, 596, 1120, 630, "Mostrar confirmación", () -> showConfirm = !showConfirm);
        hotspot(628, 792, 1046, 876, "Registrarse", this::register);
        hotspot(30, 828, 264, 892, "Volver", () -> open(new WelcomeScreen()));
        setInitialFocus(name);
    }

    private void register() {
        if (!password.getValue().equals(confirm.getValue())) {
            AuthClient.message = "Las contraseñas no coinciden.";
        } else {
            send(AuthPayloads.REGISTER, name.getValue(), password.getValue());
        }
    }
}
