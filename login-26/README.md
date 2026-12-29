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

## Plugin AETHERIUM-Interfaz

Cambia el contenido sin actualizar el mod.

- Fondos: `plugins/AETHERIUM-Interfaz/imagenes/fondos/` con `bienvenida.png`, `login.png`,
  `registro.png` o `carga.png` (máx. 4 MB y 2048 px). Botones, campos y barra deben quedar
  en el mismo sitio que en las imágenes originales.
- Textos y mantenimiento: `config.yml`.
- `/aethinterfaz reload` aplica los cambios; `/aethinterfaz aviso <texto|off>` publica un aviso.

Los fondos y marcos de HUD del mod VISUAL (1.21.4) se ponen en
`plugins/AETHERIUM-Control/imagenes/` de su servidor.

Esc no cierra las pantallas de registro, sesión ni carga. La bienvenida tiene el botón Desconectarse.
