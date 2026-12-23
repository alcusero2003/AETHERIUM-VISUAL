# Integraciones del ecosistema AETHERIUM

Estado: inventario verificado y contrato de integración en preparación. **La inclusión en este documento no significa que el módulo ya esté conectado en runtime.**

## Regla general

- AETHERIUM-VISUAL es el cliente de interfaz común: HUD, menú de jugador, Biblioteca Visual, temas, marcos y panel de Arquitecto.
- AETHERIUM-CORE es el coordinador de módulos y el propietario del protocolo Paper–Fabric `aetherium:main` (protocolo 1.x).
- Cada plugin Paper conserva la autoridad sobre sus datos y acciones.
- Cada mod Fabric aporta únicamente presentación/recursos del cliente; no decide dinero, permisos, rangos, recompensas ni progreso.
- No duplicar comandos ni lógica de negocio dentro de VISUAL.
- Las integraciones serán opcionales cuando el módulo pueda funcionar de forma independiente.
- No abrir una pantalla vacía: si un módulo no está instalado o no negoció compatibilidad, mostrar “Módulo no disponible”.

## Alcance por cuenta

### alcusero2003

| Repositorio | Plataforma detectada | Integración visual prevista |
|---|---|---|
| `AETHERIUM-CORE` | Paper + Fabric + protocolo/API | Handshake, catálogo de módulos, capacidades y transporte común. |
| `AETHERIUM-CHARACTERS` | Paper | Perfil, raza/clase si están disponibles, rango de aventurero y títulos mediante consultas autorizadas. |
| `AETHERIUM-WORLDS` | Paper + Fabric + resource pack | Secciones Mundo, materiales/objetos del mundo y apertura del menú desde `/aetheriummenu`; conservar el pack aparte. |
| `Aetherium-entidades` | Paper + Fabric + datos compartidos | Bestiario, información de criaturas y recursos/modelos del cliente. |
| `Aetherium-NPC-LIFE` | Paper | NPC, facciones/unidades y acciones que el servidor autorice. |
| `Aetherium-3D` | Fabric | Modelos, animaciones, armas y efectos 3D; integración visual cliente. |
| `AETHERIUM-MOTD` | Paper | Estado/mensaje del servidor cuando el módulo exponga un contrato público. |
| `AETHERIUM-AI` | Servicio Paper | Diagnóstico/estado administrativo únicamente; nunca exponer secretos ni permitir acciones no autorizadas. |
| `AETHERIUM-CORE` y APIs | API común | Descubrimiento y registro de módulos, sin absorber su lógica. |

### darcus0esp435-sketch

| Repositorio | Plataforma detectada | Integración visual prevista |
|---|---|---|
| `AETHERIUM-ECONOMY-AC` | Paper | Saldo, historial, transferencias, comercio y subastas cuando sus APIs estén disponibles. |
| `AETHERIUM-DIVINIDADES-` | Paper | Dioses, pactos, favor, notificaciones y paneles de divinidades; chat y acciones validados por servidor. |
| `AETHERIUM-GRIETAS` | Paper | Estado de grietas, expediciones, tiempo restante y acceso autorizado. |
| `AETHERIUM-PORTALES-DEL-MUNDO-` | Paper | Información de portales, destinos y estados de tránsito. |
| `AETHERIUM-CIVILIZATIONS` | Paper | Civilizaciones, territorios y diplomacia cuando se publique su API. |
| `AETHERIUM-solo-leveling` | Paper | Progresión, niveles y habilidades según el estado autoritativo del servidor. |
| `AETHERIUM-FORJA` | Repositorio localizado; plataforma/API por verificar | Sección Forja cuando exista contrato de integración estable. |
| `Aetherium.mobs-levels-` | Repositorio vacío al inspeccionarlo | Pendiente: no hay código que conectar todavía. |
| `AETHERIUM-VISUAL2-EXTENSION` | Repositorio vacío al inspeccionarlo | No duplicar el nuevo VISUAL; revisar su contenido si se completa. |

### yurizulag-pixel

- `Skill-Forge` — **único repositorio de Yuri que se integrará**.
- Exponer la barra de ocho espacios y el catálogo de habilidades en la interfaz.
- Usar el servicio Bukkit público `AetheriumSkillLoadoutApi` y los comandos/validaciones del plugin.
- La asignación y activación de habilidades siempre se validan en Paper.
- No conectar ningún otro repositorio de Yuri.

## Contrato de integración

1. VISUAL consulta a CORE la lista de módulos negociados; no registra por su cuenta módulos que no estén instalados.
2. Cada plugin registra su descriptor en CORE si su API está disponible, y publica DTOs/eventos versionados para su dominio.
3. VISUAL consume DTOs de lectura y envía solicitudes tipadas; el plugin dueño valida permisos, argumentos, estado y cooldowns.
4. Para acciones de escritura, el servidor responde con resultado explícito; el cliente no modifica estado local como si fuera definitivo.
5. Los módulos que todavía no usan CORE deben recibir un adaptador pequeño en su propio repositorio. No se inventarán APIs ni se añadirá una dependencia obligatoria sin verificar compatibilidad.
6. Los módulos Fabric (Entidades y 3D) se registran como capacidades cliente y no reciben autoridad de servidor.
7. Toda integración debe compilar en Java 21/Minecraft 1.21.4 y tener pruebas de protocolo y de ausencia del módulo.

## Orden de implementación

1. Verificar y fijar el contrato real de AETHERIUM-CORE 0.4.x y su protocolo 1.1.
2. Conectar el cliente VISUAL al registro Fabric de CORE y negociar las capacidades del servidor.
3. Implementar adaptadores Paper para cada plugin de alcusero y darcus, reutilizando APIs existentes (por ejemplo, `AdventurerRankProvider`, `AetheriumSkillLoadoutApi`) sin duplicar sistemas.
4. Conectar los módulos Fabric de Entidades y 3D.
5. Probar instalación parcial, instalación completa, reconexión, permisos, desconexión y compatibilidad de versiones.

## Estado actual

- [x] Inventario de repositorios y plataformas principales revisado.
- [x] Exclusión explícita de todos los repositorios de Yuri excepto Skill-Forge.
- [ ] Integración runtime VISUAL ↔ CORE.
- [ ] Adaptadores Paper de módulos.
- [ ] Integración de mods cliente Fabric.
- [ ] Pruebas integrales y JARs verificados.

Este archivo es un plan técnico y un inventario, no una declaración de que todas las conexiones estén terminadas.
