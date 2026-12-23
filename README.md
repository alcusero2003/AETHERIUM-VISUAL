# AETHERIUM-VISUAL

Base del sistema visual de AETHERIUM para Minecraft **1.21.4** y **Java 21**.

## Arquitectura

- `client-fabric/`: interfaz del jugador, HUD, temas, biblioteca visual y personalización local.
- `paper-plugin/`: integración con Paper, permisos, comandos y comunicación servidor-cliente.
- `docs/`: decisiones de arquitectura, catálogo de recursos y especificaciones.

## Reglas del proyecto

1. El cliente Fabric dibuja la interfaz; el servidor Paper valida y entrega los datos.
2. No duplicar responsabilidades entre el mod y el plugin.
3. Mantener independientes el tema, el marco exterior del menú y la decoración del retrato del perfil.
4. Las imágenes originales se conservan como recursos; no se reemplazan por dibujos de fallback.
5. La Biblioteca Visual será el catálogo central de fondos, estilos, retratos y decoraciones.
6. No incorporar recursos de otros proyectos sin revisar su procedencia y conservar sus nombres.
7. Toda funcionalidad nueva debe compilar y probarse antes de declararse terminada.

## Distribución dinámica

El plugin [aetherium-control-mods_clients](https://github.com/yurizulag-pixel/aetherium-control-mods_clients) será el centro de publicación de manifiestos y recursos visuales. VISUAL actuará como cliente compatible: recibirá configuraciones versionadas, descargará solo los recursos que cambiaron, validará sus hashes y aplicará temas, imágenes y definiciones de componentes admitidos sin reinstalar el mod.

El cliente ofrecerá un conjunto genérico de componentes y acciones registradas. Por eso CONTROL podrá agregar/quitar botones y secciones declarativas cuando usen capacidades ya soportadas. Una función que requiera código nuevo, un renderer especial o un protocolo incompatible sí necesitará actualizar el cliente.

CONTROL envía el manifiesto por el payload Fabric `aetherium:control`. El cliente procesa `ui.menus[player.main]` y dibuja los botones configurados, con fallback a las 16 secciones base si aún no recibió un manifiesto. La revisión recibida se muestra en el menú.

CONTROL no enviará código ejecutable ni comandos arbitrarios. Las acciones se validan en Paper y cada plugin conserva la autoridad sobre sus datos. En esta primera etapa los botones dinámicos aparecen, pero sus pantallas y acciones de dominio todavía deben conectarse módulo por módulo. La descarga y visualización de imágenes dinámicas queda para la siguiente etapa.

## Compilar

Requiere JDK 21 y Gradle:

```bash
gradle build
```

Los artefactos se generan en los directorios `build/libs` de cada módulo.

## Reconstrucción de la interfaz clásica

La pantalla principal se está reconstruyendo con la composición anterior de AETHERIUM:
- Panel del aventurero a la izquierda, con retrato en marco ornamental y datos de perfil compactos.
- Área principal con las 16 secciones del menú en botones organizados en cuadrícula.
- Cabecera AETHERIUM, lema del mundo y estado de sincronización de CONTROL.
- El engranaje abre la Biblioteca Visual, separada del menú de juego.
- Biblioteca Visual: categorías Temas, Marcos, Decoración y Fondos. La decoración del retrato se personaliza desde aquí.
- Los cambios de tema, marco y ornamento actualizan la vista localmente; todavía falta persistencia de preferencias y sincronización de recursos desde CONTROL.
- Las pantallas de sección son una navegación inicial; no representan todavía la integración funcional de cada plugin.

**Recursos históricos:** el repositorio nuevo no contiene todavía el paquete anterior de imágenes (incluidas las 16 imágenes de estilos y el marco de retrato original). Esta reconstrucción reproduce la estructura y el lenguaje visual descritos, con elementos provisionales dibujados por código. No se reemplazaron ni se eliminaron recursos históricos; deben importarse desde el archivo original cuando esté disponible.
