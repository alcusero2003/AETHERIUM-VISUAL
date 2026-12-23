# Arquitectura visual

## Responsabilidades

### Cliente Fabric
- Pantallas y navegación.
- HUD compacto del jugador.
- Inventario visual y paneles.
- Temas y fondos.
- Biblioteca Visual y selección de recursos.
- Marco exterior del menú.
- Decoración independiente del retrato del perfil.

### Servidor Paper
- Comandos y permisos.
- Validación de acciones.
- Consulta de datos del jugador.
- Mensajería y sincronización con el cliente.

## Personalizaciones independientes

- **Tema:** paleta y fondo de la interfaz.
- **Marco de menú:** borde exterior que rodea la pantalla.
- **Decoración del perfil:** marco ornamental alrededor del retrato del HUD.

No deben compartir el mismo ajuste ni sobrescribirse entre sí.

## Biblioteca Visual

Será el catálogo único para imágenes de temas, fondos, retratos y decoraciones. Los archivos originales deben conservarse con sus nombres y metadatos. La migración de imágenes se hará en una etapa separada, después de inventariar y respaldar el repositorio anterior.
