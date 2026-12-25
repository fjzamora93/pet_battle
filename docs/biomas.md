# Fondos y elementos de los biomas

Última actualización: 2026-12-25.

Cómo están hechos los **diez biomas** y qué hace falta para rehacer uno, añadir otro o añadir un elemento.
Qué especies viven en cada uno está en `PetSpecies.biomes` y en [reglas-de-cuidado.md](reglas-de-cuidado.md).
Todas las capas, piezas y combinaciones se ven en `docs/biomas-por-piezas.pdf`, con los prompts y el gasto de Scenario.

## Cómo se monta una escena

De atrás adelante:

| Capa | Fichero | De quién es | En el juego |
|---|---|---|---|
| Cielo | `biome_sky.png` | Común a todos | Avanza sin parar; le cae el filtro del momento del día |
| Fondo | `biome_<bioma>_background.png` | **De cada bioma** | Quieto, salvo el agua y los juncos que marque su mapa |
| Terreno | `biome_terrain.png` | Común a todos | La hierba ondea (`biome_wind.png`); encima se posan las mascotas |
| Arboleda | `decor_grove_<x>.png` | A elegir: pinar o atlántica | Cada árbol se mece por su cuenta |
| Agua | `decor_water_<x>.png` | A elegir: estanque o riachuelo | Se riza; al tocarla van a bañarse |
| Forraje | `decor_forage_<x>.png` | A elegir: gramíneas o trébol y alfalfa | Se mece; se intercala con las mascotas por profundidad |

- La arboleda, el agua y el forraje son los **elementos** (`BiomeDecor`): se ponen, se quitan y se cambian en la
  pestaña **Decorar** del panel de biomas, y se guardan en la partida para cada bioma. Las mismas piezas valen
  para todos.
- `biome_<bioma>.png` es el cielo, el fondo y el terreno juntos, sin elementos: la miniatura del panel y el
  fondo de los combates.

### Lo que hace que todo encaje

- Las capas miden **1284 x 832** y el suelo empieza siempre al **70 %** de la altura (fila 582).
- **Luz**: sol alto y un poco de la derecha. **Cámara**: a la altura de los ojos, con el suelo casi de canto.
- El fondo es lejano y despejado, con el horizonte entre el 32 y el 48 %. Por debajo del 62 % es hierba verde
  y llana, para que se funda con el terreno común.
- El terreno es neutro: ni flores, ni plantas altas, ni piedras grandes.
- Las piezas salen sueltas, sobre transparente y sin sombra (la sombra de contacto la pone el juego).

### Dónde va cada elemento

No son capas enteras: `BiomeDecorLayer.kt` coloca cada pieza según la pantalla, porque en un móvil en horizontal
solo se ve una franja estrecha de suelo.

- **Arboleda**: sale del borde izquierdo, sobre el borde del fondo del suelo, y ocupa menos de media pantalla.
- **Agua**: a la derecha. El **riachuelo** toca siempre el borde, así que entra y sale de la pantalla por él.
- **Forraje**: los mismos sitios para los dos tipos, dejando libres el centro y el agua.

## Rehacer o ampliar

Las láminas, los prompts y las herramientas están en `tools/biome_layers/piezas/`:

- `prompts.py`: los prompts, con los bloques comunes que fijan el estilo, la luz y la cámara.
- `exportar.py`: saca las imágenes del juego de las láminas (recorta, escala y calcula los mapas de agua).
- `montar.py <carpeta de salida> <PDF>`: monta las combinaciones y el PDF. Ninguno de los dos gasta CU.

**Un bioma nuevo** (unos 14 CU): generar su fondo con el bloque de fondo, guardarlo en `fondos/<bioma>.png`, lanzar
`exportar.py` y añadirlo a `Biome` y a `BiomeCatalog.kt`. Si tiene agua, su franja va en `WATER` (en `exportar.py`).

**Un elemento nuevo** (unos 14 CU): generar su lámina con el bloque de pieza suelta (5 árboles o 6 matas en
fila, sin tocarse), añadirla a `exportar.py` y a su `enum` de `BiomeDecor.kt`, y dar sus sitios en
`BiomeDecorLayer.kt`. Los nombres de los `enum` se guardan en la partida: no se renombran sin migrarla.

El quinto árbol de la lámina atlántica es un castaño de Indias, que es de jardín: no se usa.

## Mapas de viento

Los lee el shader de `core/ui/WindShader.kt`: verde = hierba o juncos que ondean; azul = agua que se riza y destella.

- `biome_wind.png`: el de la hierba del terreno, común.
- `biome_<bioma>_background_wind.png`: solo en la pradera (lago), la ribera (río), la costa (mar) y el humedal (canales
  y juncos). Los demás fondos están quietos.
- `decor_water_<x>_map.png`: dónde hay agua en el estanque y el riachuelo. Sirve también para saber si se ha tocado.
- Sin shaders (Android anterior a 13) el agua y la hierba se ven quietas; los árboles y las matas se mecen igual.

## Lo de antes

El resto de `tools/biome_layers/` (`biome_layers.py`, `pintura.py` y las carpetas de cada bioma) hacía los cinco
fondos anteriores, cada uno con su terreno. Ya no se usa, salvo el fondo de la alta montaña, que viene de ahí, y
`biome_wind.png`. **No hay que lanzar `biome_layers.py`**: escribiría encima el cielo y los fondos antiguos.
