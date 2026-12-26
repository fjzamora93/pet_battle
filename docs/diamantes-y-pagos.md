# Diamantes y pagos

Este documento recoge el sistema de **pagos** del juego: los **diamantes** (la moneda de pago o
*token*), cómo se consiguen, en qué se gastan, la tienda y lo que falta para cobrar de verdad. Describe
**lo que hace el código**; al cambiar un precio, una regla o la tienda hay que actualizarlo aquí (y, si
afecta a los cuidados o al combate, también en [reglas-de-cuidado.md](reglas-de-cuidado.md) o
[reglas-de-combate.md](reglas-de-combate.md)).

Última actualización: 2026-12-26 (las **probabilidades** de los paquetes se ven siempre en la tienda, no solo en depuración. Antes, las **probabilidades** de los paquetes solo se ven en depuración; la barra de energía se ofrece al ir a combatir sin energía o al tocar la Energía; ventanas de huevos más cortas. Antes, ya no hay mejoras de rango 4, de 12 h. Antes, 2026-12-25: omitir el tutorial en depuración da 1000 diamantes. Antes, el mismo día: la especie de un huevo de pareja no se puede cambiar; el modo de pruebas con todo desbloqueado abre también el bioma de pago. Antes, el mismo día: el bioma de pago, el altiplano, pasa a llamarse alta montaña. Antes, el 2026-12-24: **cartas de especies** en vez de vencer al jefe o pagar por desbloquearlas, con nivel de especie; cuatro especies iniciales; huevos de 5 min y polluelos de 15; toda espera a 1 diamante por minuto; se empieza con 85 diamantes; sugerencia de barra de energía; el modo de pruebas pasa a las opciones, solo en compilaciones de depuración. Antes, el mismo día: el tutorial empieza con 70 diamantes y enseña a acelerar las esperas. Antes, el 2026-12-22: la tienda usa las pestañas de carpeta laterales del cajón: la X arriba y las cuatro pestañas repartiendo el alto; nombre de la pestaña y saldos en la cabecera de la página. Antes, el mismo día: las pestañas de la tienda van en el orden huevos, especies, diamantes y oro; los contadores siguen abriendo directamente la suya. Antes, el mismo día: todo gasto de diamantes se confirma antes en una ventana, también los biomas de pago; el reloj de arena de las esperas pasa a la pestaña Info del cajón. Antes, el mismo día: tienda rehecha: cuatro pestañas en una fila con los saldos, paquetes arriba y la urraca plegada debajo, biomas en su panel, "+" solo en los diamantes. Antes, el mismo día: los diamantes aceleran el **aprendizaje** de las mejoras (lo que enseña una pluma); asignar o quitar puntos es al momento. Antes, el mismo día: especies en dos pasos: vencer al jefe las pone a la venta y se
compran con oro o diamantes; elegir la especie de un huevo que ya tienes; recuperar mejoras a 100 de
oro cada una. Antes, el mismo día, primera versión: la moneda pasa de ámbar a **diamantes**, con la
urraca como mascota de la tienda; el reset de los puntos de habilidad cuesta oro; las especies de pago
solo se desbloquean comprándolas).

Fuentes en el código:
- Reglas y precios: `shared_features/diamonds/domain/DiamondRules.kt` (`DiamondPack`, `DiamondOffer`).
- Saldo: `GameStateEntity.diamonds`; especies compradas: `GameStateEntity.purchasedSpecies`.
- Esperas que se aceleran: `GameRules.hatchNow` (huevos), `GrowthRules.finishNow` (polluelos),
  `TrainingRules.finishNow` (mejoras de habilidad).
- Recuperar mejoras (con oro): `GameRules.refundUpgrade` (una) y `GameRules.resetSkillPoints` (todas).
- Paquetes y cartas: `shared_features/species_cards/domain/SpeciesCardRules.kt` (`CardPack`); nivel de especie:
  `SpeciesLevels.kt`, al lado.
- Tienda de especies (con oro): `shared_features/pet_status/domain/SpeciesShopRules.kt`; especie de un huevo
  que ya tienes: `GameRules.chooseEggSpecies`.
- Diamantes del cofre: `DailyRules.CHEST_DIAMONDS` y `DailyRules.streakPrize`.
- Interfaz: la tienda (`features/biome/presentation/widgets/ShopDrawer.kt`), el botón que gasta
  diamantes (`design_system/components/DiamondButton.kt`), la ventana de las esperas
  (`SpeedUpDialog.kt`).
- Repetir el reto diario del señuelo: `GameRules.startDecoyDaily` y `DecoyRules.DAILY_RETRY_DIAMONDS`.

---

## 1. La moneda: diamantes

- **Qué son**: un objeto brillante, un **diamante** de talla brillante azul (`ui_diamond`, generado
  por `tools/ui_icons/generate_ui.py`; color de texto `GameUi.Diamond`).
- **Ambientación**: los diamantes los **recogen las urracas** y te los traen. Por eso la urraca sale
  junto a los diamantes: hoy, al pie de la pestaña Diamantes de la tienda, debajo de los paquetes.
- **"¿Sabías que…?"**: que a las urracas les atraen los objetos brillantes es un **mito**. En un
  experimento de la Universidad de Exeter (Shephard, Lea y Hempel de Ibarra, 2014, *Animal
  Cognition*) las urracas no se acercaban más a los objetos brillantes, sino que los evitaban
  (desconfían de lo nuevo). El juego **ya no lo cuenta** en ninguna pantalla (se quitó con los textos que
  sobraban); el componente y el texto siguen en `DidYouKnow.kt` (`BirdFacts`), sin usar.
- **Arte definitivo** (pendiente): el diamante, acompañado de vez en cuando por una urraca en los
  banners. El icono de ahora es provisional, dibujado con el generador de iconos.

## 2. Cómo se consiguen

| Fuente | Cantidad |
|---|---|
| Compra (pestaña Diamantes) | Paquetes o cantidad escrita (abajo) |
| Cofre de la rutina diaria | **2** cada cofre |
| Premio de racha de 7 días | +**5** (con el huevo gratis) |
| Premio de racha de 14 días | +**10** (con 3 manjares y 30 de oro) |
| Cada 7 días después (21, 28…) | +**5** (con el huevo gratis) |
| Partida nueva (con tutorial) | Empieza con **85** (`TutorialRules.STARTING_DIAMONDS`): acelerar **4 huevos** (5 cada uno) y **sus 4 polluelos** (15 cada uno), y la primera mejora (5). El tutorial gasta 45 (dos pájaros y la mejora) y quedan 40 para otros dos |
| Omitir el tutorial, solo en compilaciones de depuración | **1000**, una vez (`TutorialRules.DEBUG_SKIP_DIAMONDS`), y 1000 de oro |
| Modo de pruebas | Cada vez que se activa, **1000** (`TEST_MODE_DIAMONDS`; no se guarda) |

El combate no da diamantes. Jugando a diario sin pagar salen unos **2,7 al día** (2 del cofre y los
premios de racha repartidos).

**Paquetes** (precio que tendrán cuando el pago sea real):

| Diamantes | Precio | Diamantes por euro |
|---|---|---|
| 80 | 0,99 € | 80,8 |
| 500 | 4,99 € | 100,2 |
| 1200 | 9,99 € | 120,1 |
| 2500 | 19,99 € | 125,1 |
| 6500 | 49,99 € | 130,0 |

También se puede **escribir una cantidad** (1 a 100 000 de una vez, `MAX_PURCHASE`).

## 3. Pago simulado (lo que hay hoy)

No hay pasarela de pago: comprar diamantes los **da al momento, sin cobrar nada**
(`DiamondRules.purchase`), en la partida normal y en la de pruebas. La pestaña lo dice ("Pago
simulado"). En la partida normal se guardan con la partida; en la de pruebas, no (como todo ese modo).

## 4. En qué se gastan

| Qué | Precio | Dónde |
|---|---|---|
| **Terminar ya una espera** | Según lo que falte (sección 5) | Huevo, polluelo, mejora que se aprende |
| **Oro** | 50 por 10 · 150 por 25 · 500 por 70 | Tienda, Recursos |
| **Barras de energía** | 1 por 5 · 5 por 20 | Tienda, Recursos |
| **Bioma de pago**: la alta montaña | 150 | Panel de Biomas |
| **Paquetes de cartas** de especies (sección 6) | 20 el normal · 60 el especial · 150 el legendario | Tienda, Cartas |
| **Huevo a elegir** (la especie, en vez de sorpresa) | ★ 10 · ★★ 20 · ★★★ 40 · ★★★★ 80 · ★★★★★ 150 | Tienda, Huevos, o el diálogo del huevo |
| **Especie de un huevo que ya tienes** | El mismo que el huevo a elegir | Tocando el huevo (ventana de su espera) |
| **Repetir el reto diario del señuelo** antes de que pasen las 20 h | 2 cada vez | El señuelo, Reto diario |

- **Especies**: ninguna se compra con diamantes. Los diamantes compran **paquetes** (sección 6); al completar las cartas
  de una especie, se compra con **oro**.
- **Bioma de pago**: el resto de biomas cuestan 20 de oro y la pradera es gratis. En el modo de
  pruebas con todo desbloqueado también está abierto; su compra se prueba empezando en un jefe. Las partidas que ya lo tenían lo conservan.
- **Huevo a elegir**: solo entre las especies **desbloqueadas** del bioma actual; el polluelo crecerá
  seguro a esa especie. Se incuba igual que el sorpresa. No gasta el huevo gratis.
- **Repetir el reto diario del señuelo**: sin límite de veces y sin tocar la espera del gratis. Su cofre
  no da diamantes, así que no se puede jugar en bucle.
- **Especie de un huevo que ya tienes**: tocar un huevo abre su espera y, si es comprado (los de una
  pareja son siempre de la especie de sus padres),
  debajo, la fila de especies de su bioma; elegir una **desbloqueada** y pagar su precio hace que sea
  exactamente de esa especie. No cambia lo que le falta de incubar.

**Confirmación**: **todo gasto de diamantes** pide confirmación antes, en una ventana
(`DiamondConfirmDialog`): "¿Gastar N diamantes?", lo que se compra y cuántos quedarán, con
**Cancelar** y **Gastar**. La abren los botones verdes que gastan diamantes (`DiamondButton`), sea cual
sea el precio, y la compra de un **bioma de pago** (la alta montaña) desde el panel de biomas. Si no
alcanza, los botones salen apagados y dicen cuántos faltan; si falta para un bioma, la tienda salta a
la pestaña Diamantes.

## 5. Acelerar esperas

Terminar ya una espera cuesta **1 diamante por minuto** que falte, **redondeado hacia arriba** (`DiamondRules.speedUpCost`):
con 1 segundo pendiente, 1 diamante. Vale para **todas** las esperas del juego:

| Espera | Dura | Diamantes recién empezada |
|---|---|---|
| Huevo (de la tienda, del tutorial o de una pareja) | 5 min | 5 |
| Polluelo (solo se acelera el tiempo: si no ha comido, no crece hasta que coma) | 15 min | 15 |
| Aprender una mejora de habilidad, según su rango | 5 min · 30 min · 2 h · 6 h | 5 · 30 · 120 · 360 |

Criar un pájaro sin esperar cuesta, pues, 20. Solo **aprender** una mejora lleva tiempo: asignar o quitar el punto de
habilidad es al momento. El reto diario del señuelo no es una espera que se acelere: repetirlo tiene su propio precio.

Dónde: tocar un huevo o el **reloj de arena** de la pestaña Info del cajón del bioma (tocar una
mascota abre sus Necesidades) abren la espera (`SpeedUpDialog`); las mejoras, además, desde la tarjeta "Entrenando…" del libro
(botón **Ya**) y desde la estrella que se entrena en el árbol (**Terminar ya**).

## 6. Paquetes de cartas

**Cartas de especies** (`SpeciesCardRules`; en los documentos de cuidado, combate y pagos). Cada especie se
desbloquea **juntando sus cartas**, que salen de los paquetes y de vencer por primera vez a su jefe:

1. **Bloqueada**, sin ninguna carta: silueta negra, sin nombre.
2. **En camino**, con alguna: ya se ven su nombre y su dibujo **translúcido**, y una **barra** que se llena.
3. **Completa**: se puede **comprar** en la tienda, con oro, para criarla.
4. **Comprada**: sale de los polluelos y se elige en los huevos. Las **cartas de más** suben el **nivel de la especie**.

| Rareza | ★ | ★★ | ★★★ | ★★★★ | ★★★★★ |
|---|---|---|---|---|---|
| Cartas para completarla | 2 | 3 | 5 | 7 | 10 |
| Cartas que da su jefe (solo la primera victoria) | 1 | 2 | 3 | 4 | 5 |
| Precio al completarla | 25 de oro | 50 | 100 | 200 | 400 |

**Paquetes** (`CardPack`). Cada carta sortea primero la rareza y luego la especie; dentro de su rareza, una especie
**empezada y sin completar** sale 3 veces más (`STARTED_WEIGHT`), para que se acaben las que se empiezan.

| Paquete | Cartas | Precio | ★ | ★★ | ★★★ | ★★★★ | ★★★★★ | Asegurada |
|---|---|---|---|---|---|---|---|---|
| Normal | 3 | 20 | 58 % | 28 % | 10 % | 3 % | 1 % | — |
| Especial | 5 | 60 | 34 % | 34 % | 21 % | 8 % | 3 % | Una de ★★★ o más |
| Legendario | 7 | 150 | 8 % | 28 % | 34 % | 21 % | 9 % | Una de ★★★★ o más |

La tienda enseña **siempre** estas probabilidades (por carta) en cada paquete, antes de comprarlo, junto a cuántas cartas trae y la que está
asegurada: Google Play exige informar de las probabilidades de lo que se compra al azar. La asegurada, si no ha salido ya, se sortea entre las
rarezas que promete, en la misma proporción.

**Gratis**:

| De dónde | Paquete |
|---|---|
| Cofre de la rutina diaria | Uno normal, siempre |
| Racha de 7 días, y cada 7 después | Uno especial |
| Racha de 14 días | Uno legendario |
| Reto diario del señuelo (solo el intento gratis) | Uno normal; especial con las 20 oleadas |
| Señuelo normal, con cofre | Uno normal, el 10 % de las veces |

Los paquetes ganados o comprados se guardan **sin abrir** en la pestaña **Cartas**. Al abrir uno salen sus cartas boca abajo y
se giran al tocarlas; cada una enseña la barra de su especie y avisa si es nueva, si la completa o si la sube de nivel. El
**nivel de especie** y lo que mejora están en [reglas-de-combate.md](reglas-de-combate.md), sección 5.

## 7. Sumideros de oro que empujan a los diamantes

- **Especies a la venta** (con sus cartas completas): de 25 a 400 (~1 a 7 días de oro jugando a diario).
- **Recuperar puntos de habilidad** (árbol de mejoras): asignar un punto a una mejora aprendida es
  al momento, y quitarlo también, pero solo pagando **100 de oro por mejora**
  (`GameRules.SKILL_REFUND_GOLD`); la mejora sigue aprendida:
  - **uno a uno** (`GameRules.refundUpgrade`, "Recuperar punto · 100" al tocar una asignada; de fuera
    hacia dentro, sin dejar colgada otra);
  - **todos a la vez** (`GameRules.resetSkillPoints`, botón **Reset**): los de todas sus habilidades,
    por 100 cada uno (no toca lo que esté aprendiendo).

  Gratis en el modo de pruebas. Una mascota con 10 mejoras cuesta 1000 de oro resetearla entera
  (~17 días de oro, o ~140 diamantes: ~1,2 € en el paquete de 1200). Las dos piden confirmación y, si
  falta oro, lo dicen y recuerdan que se consigue con diamantes.

## 8. La tienda

Un panel lateral a todo el alto (`ShopDrawer`, botón del **puesto de mercado** arriba a la izquierda)
con el mismo sistema de **pestañas de carpeta** que el cajón de la mascota (`SideFolderRail`): a su
izquierda, arriba la X y debajo las pestañas con icono que se reparten el alto, en este orden:
**Huevos**, **Cartas**, **Especies**, **Diamantes** y **Oro** (oro y barras de energía); la elegida, con el borde
dorado, se funde con la página. En la página, una cabecera con el nombre de la pestaña y el oro y los
diamantes que se tienen. El botón de la
tienda abre la última vista (de entrada, Huevos). El contador de oro abre directamente la pestaña Oro
(se toca el contador, sin "+"); el de diamantes, que sí lleva **"+"** (es dinero real), la de
Diamantes; en la tienda, el "+" del saldo de diamantes salta a esa pestaña. La pestaña Diamantes
empieza por los **paquetes** y la cantidad libre; debajo, la nota del pago simulado. La pestaña **Huevos** tiene dos tarjetas iguales, que se
tocan enteras (**Sorpresa**, con oro, y **Elegir especie**, con diamantes), y la fila de especies del bioma con su nivel y sus cartas. La pestaña **Cartas** lleva los tres paquetes
(con los que se tienen sin abrir y su botón de abrir); la de **Especies**, la colección con sus barras: tocar una
abre su ficha y, si está completa, deja comprarla. Los
**biomas** van en su propio panel (botón de biomas), con el mismo encabezado. En el reloj no hay tienda (sí se puede
terminar ya una mejora desde el libro, y elegir la especie del huevo).

## 9. Métricas para ajustar (los valores de ahora son de partida)

- **Euros por diamante**: de 0,0124 € (80 por 0,99 €) a 0,0077 € (6500 por 49,99 €).
- **Oro por diamante**: 5 (paquete pequeño), 6 y 7,1 (grande). Con el oro a ~60 al día jugando, un
  día de oro son ~9-12 diamantes.
- **Diamantes gratis al día**: ~2,7 → un paquete normal (20) son ~7 días sin pagar; el bioma de pago (150), ~55; criar un
  pájaro sin esperar (20), ~7.
- **Euros por paquete** (con los diamantes a 0,0124-0,0077 €): el normal, 0,15-0,25 €; el especial, 0,46-0,74 €; el
  legendario, 1,15-1,86 €.
- **Paquetes gratis** (jugando a diario): ~14 normales y 1 especial a la semana, unas 47 cartas.
- **Oro por diamante frente a los sumideros**: recuperar una mejora (100 de oro) son ~14-20 diamantes;
  una especie de ★★★★★ (400), ~56-80.
- **Esperas**: un huevo y su polluelo cuestan 20, la cuarta parte del paquete de diamantes más pequeño (80). Las mejoras de
  rango alto (360 y 720) salen caras a propósito de la regla de 1 por minuto: son unos 3 y 6 € en el paquete de 1200.

## 10. Pendiente

- **Pago real**: conectar la pasarela de cada plataforma (Google Play Billing en Android; en
  escritorio, por definir) y validar las compras, idealmente en un servidor (hoy no existe).
- Quitar la compra de una **cantidad escrita** (solo sirve para probar) y dejar los paquetes.
- Qué pasa con los diamantes si se borra la partida o se cambia de dispositivo (hoy se guardan solo en
  el dispositivo, con la partida).
- **Arte definitivo** del diamante y de la urraca de los banners; más banners con la urraca (ofertas,
  la pantalla de compra).
- Precios definitivos de los paquetes y de lo que se compra con diamantes.
