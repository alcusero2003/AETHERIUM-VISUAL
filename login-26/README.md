# AETHERIUM VISUAL — Registro e inicio de sesión (Minecraft 26.4.1, Java 25)

- `client/`: mod Fabric (requiere Fabric Loader 0.20.1+ y Fabric API).
- `server/`: plugin Paper `AETHERIUM-Auth`. Sin él el mod no hace nada.

Cuentas en `plugins/AETHERIUM-Auth/accounts.yml` (contraseñas con PBKDF2).
`/aethauth reset <jugador>` borra una cuenta. No usar junto a otro plugin de login.

En servidores con `online-mode=false` la conexión no va cifrada: la contraseña viaja sin protección.
La verificación 2FA que menciona la imagen de registro no está implementada.

## Pantalla de carga

Sale al iniciar sesión, con un teletransporte lejano por comando o plugin y al cambiar de mundo.
Dura 20 s al entrar y 5 s en los viajes. Mientras dura, el jugador no se mueve ni recibe daño. Se configura en `config.yml` (`carga`).
