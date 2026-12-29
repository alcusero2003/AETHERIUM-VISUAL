# Cómo conectar otro plugin con el mod AETHERIUM Login (26.4.1)

Si usas tu propio plugin, quita `AETHERIUM-Auth`: dos plugins en estos canales chocan.
Cadena = longitud en VarInt + bytes UTF-8 (formato de `FriendlyByteBuf.writeUtf`).

| Canal | Sentido | Contenido |
|---|---|---|
| `aetherium:auth` | servidor → mod | 1 byte (0 = falta entrar, 1 = dentro) + cadena con el mensaje (máx. 256) |
| `aetherium:auth_action` | mod → servidor | 1 byte (1 = registrar, 2 = entrar) + cadena nombre (máx. 32) + cadena contraseña (máx. 64) |
| `aetherium:loading` | servidor → mod | entero de 4 bytes (big-endian): segundos de carga, de 1 a 120 |

## Orden

1. Registra `aetherium:auth` y `aetherium:loading` de salida y `aetherium:auth_action` de entrada.
2. Al entrar el jugador, bloquéalo (moverse, chat, comandos, inventario, bloques y daño).
3. En `PlayerRegisterChannelEvent` del canal `aetherium:auth`, envía `0` con mensaje vacío.
   El mod abre la pantalla de bienvenida.
4. Al recibir una acción, valídala. Si falla, envía `0` + el motivo (se muestra en pantalla).
   Si es correcta, envía `1` + mensaje y desbloquea.
5. Para la carga, envía `aetherium:loading` después del `1`, o un tick después de un teletransporte.
   El mod no bloquea al jugador en el servidor: protégelo tú mientras dura.

## Seguridad

- No escribas la contraseña en consola ni la guardes en texto: usa PBKDF2, bcrypt o Argon2.
- Calcula el hash fuera del hilo principal y limita los intentos.
- Bloquea los intentos fallidos por IP, no la cuenta: si no, cualquiera puede dejar fuera al dueño.
- Con `online-mode=false`, rechaza en `AsyncPlayerPreLoginEvent` a quien use el nombre de
  un jugador que ya está dentro; si no, el servidor expulsa al que estaba.

## Interfaz (plugin AETHERIUM-Interfaz)

Va aparte de la seguridad: tu plugin no necesita implementar estos canales.
`aetherium:ui` (bienvenida y aviso), `aetherium:ui_manifest` (fondos disponibles),
`aetherium:ui_asset_request` (el mod pide una imagen) y `aetherium:ui_asset` (trozos).
