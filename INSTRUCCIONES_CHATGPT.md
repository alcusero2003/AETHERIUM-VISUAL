# VISUAL 0.8.0: interfaz de Comercio

Repositorio: alcusero2003/AETHERIUM-VISUAL
Rama: work/comercio-ui-0.8.0 (creada desde integration/0.7.1-commerce-hub)
Entrega: versión 0.8.0 (también el nombre del artifact en .github/workflows/build.yml), Action en verde y JAR descargables.

Imágenes: están en iconos_comercio.zip. Van en client-fabric/src/main/resources/assets/aetherium/textures/gui/commerce/ (no en gui/frames). Reducirlas a tamaño de textura.

## CommerceScreen.java
- Usar tienda_general.png, casa_subastas.png y mercado_jugadores.png como botones, en fila.
- Debajo, cuadro de ayuda grande que cambia al pasar el cursor, con guía general por defecto.
- diosa.png a la derecha del cuadro sin tapar texto; marco.png alrededor sin tapar nada.
- Probar escalas de GUI (1920x1080 en escala 4 son unos 480x260). Si no cabe, ocultar marco y diosa.
- Ayuda Tienda: elegir categoría y cantidad (1, 8, 16, 64), Comprar; Reclamar entrega pendientes.
- Ayuda Subastas: sostener el objeto, poner precio y horas (1 a 168) y publicar; pujar al menos el mínimo; reclamar objetos pendientes.
- Ayuda Mercado: "Próximamente".

## ShopScreen.java
- Stock 9223372036854775807 se muestra como ∞.
- Precio y stock no deben montarse sobre Comprar; nombres largos con tooltip.
- adorno_carrito.png pequeño junto a "Comprar N".
- Botones Anterior y Siguiente y un solo indicador de página.
- Categorías: Todo, Bloques, Decoración, Comida, Armadura, Herramientas, Combate, Redstone, Transporte.
- Todo muestra solo botones de material (Madera, Piedra, Bambú, Metales, Otros...) con icono; cada uno abre sus productos.
- Filtrar sobre todo el catálogo en el servidor (revisar quién responde shop_request) y paginar. Precios, stock y compras los valida el servidor.

## Comprobar
gradle build; probar en 1.21.4 menú, categorías, páginas y una compra.
