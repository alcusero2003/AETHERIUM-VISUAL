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

El cliente procesa `ui.menus[player.main]` y dibuja los botones configurados, con fallback a las 17 secciones base. Las pantallas de sección y acciones de dominio todavía deben conectarse módulo por módulo. El cliente admite recursos dinámicos publicados por CONTROL: fondos de menú (`ui.background`) e iconos de botones (`components[].icon`). Descarga PNG/JPEG por HTTPS, valida tamaño, dimensiones y SHA-256, y los guarda en `config/aetherium_visuals/dynamic-assets`. CONTROL es el único publicador del manifiesto; Visual Paper no envía un manifiesto paralelo para evitar sobrescribir la configuración central.

## Recursos dinámicos desde CONTROL (cliente 0.2.4)\n\n- Fondo remoto: `ui.background` referencia un ID declarado en `assets`.\n- Iconos remotos: cada botón puede incluir `icon` con el ID de un recurso declarado.\n- Límites: PNG/JPEG, hasta 2 MiB y 2048×2048 por imagen, URL HTTPS y SHA-256 obligatorio.\n- La Biblioteca Visual muestra el estado de sincronización de imágenes.\n\n## Biblioteca Visual recuperada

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
