# Integración Visual ↔ CONTROL ↔ Economy AC

## Versiones de esta rama

- AETHERIUM-VISUAL Fabric: 0.9.11 (Minecraft 26.4.1, Java 25).
- AETHERIUM-PAPER-VISUAL: 0.3.0.
- AETHERIUM-CONTROL: 0.9.2 en esta rama. Es posterior al 0.9.1 solicitado; se conserva la versión real de la rama para no degradar el módulo.
- AETHERIUM-ECONOMY-AC: contrato objetivo 0.16.1 (Paper 26.4.1, Java 25).

## Flujo de autoridad

1. Fabric VISUAL solo muestra pantallas y envía solicitudes de red. No guarda saldos, no modifica AC y no se conecta a Vault.
2. CONTROL recibe las solicitudes de tienda del cliente y consulta el servicio Bukkit `NpcMarketApi` registrado por Economy AC. Las compras se ejecutan en el servicio propietario de Economy.
3. Economy AC mantiene SQLite, precios, stock, custodia, pagos, entregas y auditoría como única fuente de verdad.
4. Las subastas se envían por el protocolo binario `aetherium:auction_*` v1 directamente al `AuctionNetworkBridge` de Economy AC.
5. PAPER-VISUAL 0.3.0 administra la autenticación del Arquitecto y el manifiesto de respaldo. Cuando CONTROL está activo, no pisa su manifiesto.

## Contratos de red verificados en el código

### Tienda

- Cliente → servidor: `aetherium:shop_request` (`GamePayloads.ShopRequest`).
- Cliente → servidor: `aetherium:shop_buy` (`GamePayloads.ShopBuy`).
- CONTROL → cliente: `aetherium:shop` (JSON codificado con `Wire`).
- CONTROL resuelve `com.aetherium.economy.shop.NpcMarketApi` a través de Bukkit ServicesManager, y usa `stockSnapshot`, `quote` y las operaciones de compra del plugin Economy.

### Subastas

- Cliente y Economy comparten `aetherium:auction_*` con protocolo binario v1.
- Las solicitudes de listado, detalle, creación, puja, cancelación y reclamo se validan en Paper.
- Economy mantiene custodia, liquidación y entrega; el cliente no decide importes ni resultados.

### Manifiesto y panel

- CONTROL publica el manifiesto por `aetherium:control`.
- PAPER-VISUAL declara `softdepend: [AETHERIUM-Control]` para que CONTROL se habilite primero cuando esté instalado.
- El manifiesto de respaldo de PAPER-VISUAL solo se envía si CONTROL no está instalado o está deshabilitado.

## Vault no forma parte del camino interno

Los módulos AETHERIUM no deben consultar Vault para comprar, vender, pujar o consultar AC. Deben usar los servicios de dominio de Economy AC y los protocolos anteriores. Economy AC publica compatibilidad Vault/VaultUnlocked únicamente para plugins externos que necesiten esos contratos.

## Reglas para actualizaciones

- No cambiar nombres de canales o estructura de payload sin actualizar cliente y servidor en la misma entrega.
- Mantener el protocolo de subastas en v1 para cambios compatibles; para cambios incompatibles, introducir una nueva versión y negociar/validar antes de aceptar operaciones.
- Mantener `NpcMarketApi` como contrato de servicio; cambios incompatibles requieren un adaptador o nueva versión de API.
- No convertir Vault en dependencia obligatoria de Visual, CONTROL o PAPER-VISUAL.
- En CI, compilar los tres módulos visuales con Java 25 y Minecraft/Paper 26.4.1. La prueba real multijugador sigue siendo necesaria para validar transporte, compras, pujas y entrega en un servidor conectado.
