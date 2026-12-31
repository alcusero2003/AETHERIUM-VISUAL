# Integraciones del ecosistema AETHERIUM

Estado: inventario y contratos de integración en preparación. **La inclusión de un módulo en este documento no significa que su conexión esté activa en runtime.**

## Componentes centrales

- **AETHERIUM-VISUAL**: cliente Fabric común para HUD, menú, Biblioteca Visual, temas, marcos y panel de Arquitecto. La tecla **E** abre el menú del jugador.
- **aetherium-control-mods_clients**: plugin Paper de publicación y control dinámico de manifiestos, recursos visuales y configuración de UI para clientes compatibles.
- **AETHERIUM-CORE**: registro de módulos, negociación de capacidades y contratos comunes Paper–Fabric.
- **Plugins de dominio**: conservan sus datos, reglas y acciones; Visual no replica su lógica.

### Distribución dinámica

CONTROL podrá publicar imágenes, iconos, fondos, temas, marcos, etiquetas, orden, visibilidad y botones declarativos. VISUAL descarga los recursos que cambiaron, verifica SHA-256 y aplica la configuración. Los cambios se aplican en caliente cuando el componente lo permite.

Un botón para un módulo nuevo puede aparecer sin actualizar el cliente si utiliza componentes genéricos y una acción previamente registrada. Una función que requiera código nuevo, renderer especializado o protocolo incompatible sí requiere actualizar AETHERIUM-VISUAL. No se ejecuta código arbitrario ni comandos libres enviados por el manifiesto.

## Reglas generales

- Paper es autoridad sobre dinero, inventarios, permisos, rangos, progresión y acciones de juego.
- Fabric presenta la interfaz y envía solicitudes tipadas.
- Recursos dinámicos: HTTPS, hash, formatos permitidos, límites de tamaño y caché.
- Los manifiestos son versionados y se aplican de forma atómica; si fallan, se conserva la última versión válida.
- Si un módulo no está instalado o no negoció compatibilidad, mostrar “Módulo no disponible”.
- No duplicar comandos ni lógica de negocio dentro de VISUAL.

## Alcance por cuenta

### alcusero2003

| Repositorio | Plataforma | Integración visual prevista |
|---|---|---|
| `AETHERIUM-CORE` | Paper + Fabric | Registro, handshake, capacidades y transporte. |
| `AETHERIUM-CHARACTERS` | Paper | Perfil, raza/clase, rango y títulos según API. |
| `AETHERIUM-WORLDS` | Paper + Fabric + pack | Sección Mundo y objetos; mantener el pack aparte. |
| `Aetherium-entidades` | Paper + Fabric | Bestiario y recursos de entidades. |
| `Aetherium-NPC-LIFE` | Paper | NPC y facciones autorizadas. |
| `Aetherium-3D` | Fabric | Modelos, animaciones, armas y efectos. |
| `AETHERIUM-MOTD` | Paper | Estado/mensaje del servidor. |
| `AETHERIUM-AI` | Paper | Diagnóstico administrativo autorizado. |

### darcus0esp435-sketch

| Repositorio | Plataforma | Integración visual prevista |
|---|---|---|
| `AETHERIUM-ECONOMY-AC` | Paper | Saldo e historial; Tienda general con catálogo vanilla, Casa de subastas y Mercado de jugadores mediante API de mercados y protocolo de subastas. |
| `AETHERIUM-DIVINIDADES-` | Paper | Dioses, pactos, favor y notificaciones. |
| `AETHERIUM-GRIETAS` | Paper | Grietas, expediciones y temporizadores. |
| `AETHERIUM-PORTALES-DEL-MUNDO-` | Paper | Portales y destinos. |
| `AETHERIUM-CIVILIZATIONS` | Paper | Civilizaciones y territorios. |
| `AETHERIUM-solo-leveling` | Paper | Progresión y habilidades. |
| `AETHERIUM-FORJA` | Pendiente de verificar | Integrar cuando exista API estable. |

### yurizulag-pixel

- **Skill-Forge únicamente**. Ningún otro repositorio de Yuri se integra al ecosistema Visual.

## Estado

La rama `integration/economy-commerce-26.4.1` incorpora la conexión específica de Comercio con AETHERIUM-ECONOMY-AC: catálogo vanilla, tiendas de jugadores y protocolo Paper para subastas. La compilación de Economy y sus pruebas unitarias pasan; la compilación de Visual se valida por separado. La integración aún requiere pruebas de extremo a extremo en un servidor Paper 26.4.1 y cliente Fabric 26.4.1 antes de instalarla en producción. Las demás integraciones de este inventario continúan pendientes; no deben considerarse activas por aparecer en la tabla.
