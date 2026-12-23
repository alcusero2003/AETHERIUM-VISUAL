# AETHERIUM-VISUAL

Base limpia del sistema visual de AETHERIUM para Minecraft **1.21.4** y **Java 21**.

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

## Compilar

Requiere JDK 21 y Gradle:

```bash
gradle build
```

Los artefactos se generan en los directorios `build/libs` de cada módulo.
