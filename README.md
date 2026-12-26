# AETHERIUM-VISUAL

Sistema visual de AETHERIUM para Minecraft **1.21.4** y **Java 21**.

## Arquitectura

- `client-fabric/`: interfaz del jugador, perfil 3D, HUD, temas, marcos, fondos y biblioteca visual.
- `paper-plugin/`: integración con Paper, permisos, comandos y comunicación servidor-cliente.
- `docs/`: decisiones de arquitectura, catálogo de recursos y especificaciones.

## Reglas del proyecto

1. El cliente Fabric dibuja la interfaz; el servidor Paper valida y entrega los datos.
2. No duplicar responsabilidades entre el mod y el plugin.
3. Mantener independientes el tema, el marco exterior del menú y la decoración del retrato del perfil.
4. Conservar los recursos históricos y adaptar su uso a la arquitectura nueva.
5. La Biblioteca Visual será el catálogo central de fondos, estilos, retratos y decoraciones.
6. No incorporar recursos de otros proyectos sin revisar su procedencia y conservar sus nombres.
7. Toda funcionalidad nueva debe compilar y probarse antes de declararse terminada.

## Distribución dinámica

El plugin `aetherium-control-mods_clients` será el centro de publicación de manifiestos y recursos visuales. VISUAL actuará como cliente compatible: recibirá configuraciones versionadas, descargará solo los recursos que cambiaron, validará sus hashes y aplicará temas, imágenes y definiciones de componentes admitidos sin reinstalar el mod.

CONTROL no enviará código ejecutable ni comandos arbitrarios. Las acciones se validan en Paper y cada plugin conserva la autoridad sobre sus datos.

El cliente procesa `ui.menus[player.main]` y dibuja los botones configurados, con fallback a las 17 secciones base. Las pantallas de sección y acciones de dominio todavía deben conectarse módulo por módulo. La descarga de recursos dinámicos desde CONTROL queda para una etapa posterior; los recursos históricos integrados en esta versión ya vienen dentro del JAR del cliente.

## Biblioteca Visual recuperada

La versión 0.2.0 integra los recursos del paquete visual histórico:

- 12 marcos PNG originales para el perfil del aventurero.
- 15 ilustraciones PNG para fondos del menú.
- 15 miniaturas PNG para previsualizar los fondos en la galería.
- Selector de marcos y fondos con previsualización y desplazamiento.
- El marco elegido se muestra en el juego (HUD), arriba a la izquierda, con datos del jugador en vivo.
- El fondo elegido se aplica al menú principal con una capa oscura para conservar la legibilidad.
- Se conserva el modelo 3D del jugador, la cuadrícula desplazable de secciones y la conexión con CONTROL.

Los antiguos archivos Java no se copian directamente porque dependían de pantallas y mixins que no existen en la arquitectura actual. Sus recursos gráficos sí se reutilizan desde la Biblioteca Visual nueva.

## Compilar

Requiere JDK 21 y Gradle:

```bash
gradle build
```

Los artefactos se generan en los directorios `build/libs` de cada módulo.

## 0.7.0 (CONTROL 0.5.0)

- Razas y clases: elección desde el menú (AETHERIUM-CHARACTERS 0.7.2).
- Habilidades: asignación a 9 ranuras, rejilla en pantalla y teclas del teclado numérico (reasignables).
  La recarga se cuenta desde el mensaje de activación del plugin; la energía no se muestra porque el plugin no la publica.
- Avisos: subida de rango o nivel de clase, y `/aetheriumcontrol aviso <jugador|todos> <título> | <texto> | [imagen]`.
- Tienda visual: configura `tiendas:` en `plugins/AETHERIUM-Control/config.yml` (requiere AetheriumEconomy).
- El rango oficial de `/aerank` tiene prioridad sobre el texto libre de `/aeperfil`.


## Comercio 0.7.1

El menú principal agrupa Tienda general, Casa de subastas y Mercado de jugadores bajo un único icono **Comercio**.

- La tienda general consulta el mercado `aetherium:vanilla` de AETHERIUM-ECONOMY mediante AETHERIUM-CONTROL.
- CONTROL debe tener `tiendas: [{ id: "aetherium:vanilla", nombre: "Tienda general" }]`; esta versión ya lo configura por defecto.
- La Casa de subastas usa el protocolo binario `aetherium:auction_*` v1 de AETHERIUM-ECONOMY. Paper conserva autoridad sobre objetos, saldo, pujas, impuestos, vencimientos y reclamos.
- El Mercado de jugadores muestra accesos a ofertas, publicaciones propias y reclamos mediante los comandos de Economy.
- AETHERIUM-ECONOMY prepara el catálogo vanilla al iniciar para que CONTROL pueda leerlo incluso antes de que alguien abra `/tienda`.

Compatibilidad objetivo: Minecraft 1.21.4, Fabric 1.21.4, Java 21, AETHERIUM-ECONOMY 0.16.0+ y AETHERIUM-CONTROL incluido en este repositorio. La integración necesita pruebas conjuntas en un servidor Paper real antes de producción.
