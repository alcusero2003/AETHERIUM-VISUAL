# AETHERIUM VISUAL 0.9.10

Target: Minecraft Java 26.4.1 / Fabric client / Paper 26.4.1 / Java 25.

- `client-fabric/`: mod cliente Fabric 0.9.10.
- `paper-plugin/`: plugin Paper AETHERIUM-Visual 0.3.0.
- `control-plugin/`: plugin Paper AETHERIUM-Control 0.9.2.
- Economy target: AETHERIUM-ECONOMY-AC 0.16.1.
- `login-26/`: módulos de autenticación separados; no forman parte del JAR principal de Visual.

El cliente usa las APIs oficiales de Minecraft 26.4.1 y Mojang mappings. Los plugins se compilan contra Paper API 26.4.1 y Java 25.

La integración de tienda y subastas está documentada en `docs/integrations/ECONOMY-AC-0.16.1.md`. Economy AC conserva la autoridad de saldos, precios, stock, custodia y entregas; Visual no depende de Vault.
