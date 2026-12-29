# AETHERIUM-VISUAL

Sistema visual de AETHERIUM para Minecraft **1.21.4** y **Java 21**.

## Arquitectura

- `client-fabric/`: interfaz del jugador, perfil 3D, HUD, temas, marcos, fondos y biblioteca visual.
- `paper-plugin/`: integración con Paper, permisos, comandos y comunicación servidor-cliente.
- `control-plugin/`: configuración de menús, tienda, avisos y datos visuales.
- `login-26/`: componentes separados de autenticación para Minecraft/Paper 26.4.1 y Java 25.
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

## Biblioteca Visual recuperada

- 13 marcos PNG para el perfil del aventurero.
- 32 ilustraciones y 32 miniaturas para la biblioteca visual.
- Selector de marcos y fondos con previsualización y desplazamiento.
- HUD con datos del jugador en vivo y modelo 3D.
- Menú principal con secciones, perfil y conexión con CONTROL.

## Funciones heredadas de 0.7.0

- Pantallas y funciones del menú principal.
- Perfil, razas, clases, habilidades, rangos, clanes, inventario, misiones, bestiario, monturas, forja, NPC, mundos y ajustes.
- Módulo independiente AETHERIUM LOGIN CLIENT 1.0.0.
- Plugins separados AETHERIUM AUTH 1.0.0 y AETHERIUM INTERFAZ 1.0.0, compilados desde `login-26/` con su workflow específico.

## Comercio integrado desde 0.8.0

- Pantalla unificada de Comercio.
- Tienda general, Casa de subastas y Mercado de jugadores.
- Cliente y protocolo de subastas.
- Recursos gráficos de comercio: tienda, subasta, mercado, marco, ornamentos y botones.
- Mejoras de tienda y grupos/categorías de materiales de CONTROL.

La autoridad de objetos, saldo, pujas, impuestos, vencimientos y reclamos permanece en los plugins del servidor.

## Versión 0.9.0

Esta versión reúne la base funcional de 0.7.0 con las funciones de comercio que faltaban de 0.8.0. Los módulos de login permanecen separados para evitar instalar dos mods que registren las mismas pantallas.

## Compilar

Requiere JDK 21 y Gradle 8.12.1 para los módulos visuales:

```bash
gradle build --no-daemon
```

Los componentes de `login-26/` se compilan por separado con Java 25 mediante su workflow de GitHub Actions. Los artefactos se generan en los directorios `build/libs` de cada módulo.
