# Integración Visual ↔ CONTROL ↔ Economy AC

## Versiones de esta rama

- AETHERIUM-VISUAL Fabric: 0.9.10 (Minecraft 26.4.1, Java 25).
- AETHERIUM-PAPER-VISUAL: 0.3.0.
- AETHERIUM-CONTROL: 0.9.2 (actualización autorizada de 0.9.1).
- AETHERIUM-ECONOMY-AC: 0.16.1 (Paper 26.4.1, Java 25).

## Flujo de autoridad

1. Fabric VISUAL solo muestra pantallas y envía solicitudes de red. No guarda saldos, no modifica AC y no se conecta a Vault.
2. CONTROL recibe las solicitudes de tienda del cliente y consulta el servicio Bukkit `NpcMarketApi` registrado por Economy AC. Las compras se ejecutan en el servicio propietario de Economy.
3. Economy AC mantiene SQLite, precios, stock, custodia, pagos, entregas y auditoría como única fuente de verdad.
4. Las subastas se envían por el protocolo binario `aetherium:auction_*` v1 al puente Paper de Economy AC.
5. PAPER-VISUAL 0.3.0 administra la autenticación del Arquitecto y el manifiesto de respaldo. Cuando CONTROL está activo, no pisa su manifiesto.

## Contratos de red

### Tienda
- Cliente → servidor: `aetherium:shop_request` (`GamePayloads.ShopRequest`).
- Cliente → servidor: `aetherium:shop_buy` (`GamePayloads.ShopBuy`).
- CONTROL → cliente: `aetherium:shop` (JSON codificado con `Wire`).
- CONTROL resuelve `com.aetherium.economy.shop.NpcMarketApi` mediante Bukkit ServicesManager/reflexión. Usa `shops()`, `stockSnapshot`, `quote` y el servicio de compra de Economy.

### Subastas
- Cliente y Economy comparten `aetherium:auction_*` con protocolo binario v1.
- Paper valida las solicitudes de listado, detalle, creación, puja, cancelación y reclamo.
- Economy mantiene custodia, liquidación y entrega; el cliente no decide importes ni resultados.

### Manifiesto y panel
- CONTROL publica el manifiesto por `aetherium:control`.
- PAPER-VISUAL declara `softdepend: [AETHERIUM-Control]` para que CONTROL se habilite primero cuando esté instalado.
- El manifiesto de respaldo de PAPER-VISUAL solo se envía si CONTROL no está instalado o está deshabilitado.

## Vault y actualizaciones

Los módulos AETHERIUM no consultan Vault para comprar, vender, pujar o consultar AC. Usan los servicios de dominio de Economy AC y los protocolos anteriores. Economy AC publica compatibilidad Vault clásica y VaultUnlocked 2.x únicamente para plugins externos. Vault es opcional; no se empaqueta dentro de Visual, CONTROL ni Paper Visual.

Para mantener compatibilidad ante nuevas versiones, los consumidores descubren servicios por Bukkit ServicesManager y contratos versionados. Si Vault cambia sus interfaces binarias, se necesita un adaptador y pruebas nuevas; ningún código puede garantizar compatibilidad automática con una API incompatible.

- No cambiar nombres de canales o payloads sin actualizar cliente y servidor en la misma entrega.
- Mantener el protocolo de subastas v1 para cambios compatibles; cambios incompatibles requieren versión y negociación nuevas.
- Mantener `NpcMarketApi` como contrato; cambios incompatibles requieren adaptador o versión de API nueva.
- En CI, compilar con Java 25 y Minecraft/Paper 26.4.1. La prueba E2E real sigue siendo necesaria para validar transporte, compras, pujas y entregas.
