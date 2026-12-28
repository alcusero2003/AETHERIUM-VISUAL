package com.aetherium.auth.client;

final class WelcomeScreen extends AuthScreen {
    WelcomeScreen() {
        super("welcome", "Bienvenido");
    }

    @Override
    protected void init() {
        hotspot(466, 718, 800, 776, "Registrarse", () -> open(new RegisterScreen()));
        hotspot(878, 718, 1210, 776, "Logearse", () -> open(new LoginScreen()));
    }
}
