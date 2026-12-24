# Diamantes y pagos

Este documento recoge el sistema de **pagos** del juego: los **diamantes** (la moneda de pago o
*token*), cómo se consiguen, en qué se gastan, la tienda y lo que falta para cobrar de verdad. Describe
**lo que hace el código**; al cambiar un precio, una regla o la tienda hay que actualizarlo aquí (y, si
afecta a los cuidados o al combate, también en [reglas-de-cuidado.md](reglas-de-cuidado.md) o
[reglas-de-combate.md](reglas-de-combate.md)).

Última actualización: 2026-12-24 (el tutorial empieza con 70 diamantes y enseña a acelerar las esperas. Antes, el 2026-12-22: la tienda usa las pestañas de carpeta laterales del cajón: la X arriba y las cuatro pestañas repartiendo el alto; nombre de la pestaña y saldos en la cabecera de la página. Antes, el mismo día: las pestañas de la tienda van en el orden huevos, especies, diamantes y oro; los contadores siguen abriendo directamente la suya. Antes, el mismo día: todo gasto de diamantes se confirma antes en una ventana, también los biomas de pago; el reloj de arena de las esperas pasa a la pestaña Info del cajón. Antes, el mismo día: tienda rehecha: cuatro pestañas en una fila con los saldos, paquetes arriba y la urraca plegada debajo, biomas en su panel, "+" solo en los diamantes. Antes, el mismo día: los diamantes aceleran el **aprendizaje** de las mejoras (lo que enseña una pluma); asignar o quitar puntos es al momento. Antes, el mismo día: especies en dos pasos: vencer al jefe las pone a la venta y se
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
- Tienda de especies: `shared_features/pet_status/domain/SpeciesShopRules.kt`; especie de un huevo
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
| Partida nueva (con tutorial) | Empieza con **70** (`TutorialRules.STARTING_DIAMONDS`): el tutorial los hace gastar en acelerar sus dos huevos (11 cada uno), sus dos polluelos (20 cada uno) y la primera mejora (3); sobran 5 |
| Modo de pruebas | Empieza **cada sesión** con **1000** (`TEST_MODE_DIAMONDS`; no se guarda) |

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
| **Bioma de pago**: el altiplano | 150 | Panel de Biomas |
| **Especies de pago**: martín pescador (★★★★), mochuelo (★★★), vencejo (★★) | 120 cada una | Tienda, Especies |
| **Huevo a elegir** (la especie, en vez de sorpresa) | ★ 10 · ★★ 20 · ★★★ 40 · ★★★★ 80 · ★★★★★ 150 | Tienda, Huevos, o el diálogo del huevo |
| **Especie de un huevo que ya tienes** | El mismo que el huevo a elegir | Tocando el huevo (ventana de su espera) |
| **Repetir el reto diario del señuelo** antes de que pasen las 20 h | 2 cada vez | El señuelo, Reto diario |

- **Especies** (regla, para todas las no comunes; `SpeciesShopRules`): **vencer a su jefe** en la
  campaña la pone **a la venta** en la tienda (hasta entonces sale en silueta negra, "???") y
  **comprarla** la desbloquea en tus biomas (ya puede salir de los polluelos y elegirse en los huevos).
  La mayoría se compran con **oro** según su rareza (★★ 50, ★★★ 100, ★★★★ 200, ★★★★★ 400); las tres
  **de pago** (martín pescador, mochuelo y vencejo), con **120 diamantes**. En el modo de pruebas todo
  está a la venta y las de oro ya son tuyas; las de diamantes hay que comprarlas (con los 1000 del
  modo), para poder probar la compra.
- **Bioma de pago**: el resto de biomas cuestan 20 de oro y la pradera es gratis. En el modo de
  pruebas todos están abiertos salvo este. Las partidas que ya lo tenían lo conservan.
- **Huevo a elegir**: solo entre las especies **desbloqueadas** del bioma actual; el polluelo crecerá
  seguro a esa especie. Se incuba igual que el sorpresa. No gasta el huevo gratis.
- **Repetir el reto diario del señuelo**: sin límite de veces y sin tocar la espera del gratis. Su cofre
  no da diamantes, así que no se puede jugar en bucle.
- **Especie de un huevo que ya tienes**: tocar un huevo (de la tienda o de una pareja) abre su espera y,
  debajo, la fila de especies de su bioma; elegir una **desbloqueada** y pagar su precio hace que sea
  exactamente de esa especie. No cambia lo que le falta de incubar.

**Confirmación**: **todo gasto de diamantes** pide confirmación antes, en una ventana
(`DiamondConfirmDialog`): "¿Gastar N diamantes?", lo que se compra y cuántos quedarán, con
**Cancelar** y **Gastar**. La abren los botones verdes que gastan diamantes (`DiamondButton`), sea cual
sea el precio, y la compra de un **bioma de pago** (el altiplano) desde el panel de biomas. Si no
alcanza, los botones salen apagados y dicen cuántos faltan; si falta para un bioma, la tienda salta a
la pestaña Diamantes.

## 5. Acelerar esperas

Terminar ya una espera cuesta según **lo que falte**, interpolando en línea recta entre estos puntos
(`DiamondRules.speedUpCost`; redondeado hacia arriba, mínimo 1): 1 min → 1, 1 h → 20, 1 día → 260,
1 semana → 1000. Cuanto más larga, más barato sale cada minuto.

| Falta | 30 s | 5 min | 30 min | 1 h | 2 h | 6 h | 8 h | 12 h |
|---|---|---|---|---|---|---|---|---|
| Diamantes | 1 | 3 | 11 | 20 | 31 | 73 | 94 | 135 |

Esperas del juego (los tiempos, en [reglas-de-cuidado.md](reglas-de-cuidado.md) y
[reglas-de-combate.md](reglas-de-combate.md)):
- **Huevo de la tienda**: 30 min, también en el tutorial (el primero de una partida sin tutorial, 30 s) → recién comprado, 11.
- **Huevo de una pareja**: 8 h → 94.
- **Polluelo**: 1 h → 20. Solo se acelera el tiempo: si no ha comido, no crece hasta que coma.
- **Aprender una mejora de habilidad** (lo que enseña una pluma): 5 min, 30 min, 2 h, 6 h o 12 h
  según su rango → 3, 11, 31, 73 o 135. Una rama entera, del centro al rango 4, cuesta 253 si se
  termina todo al momento. Solo aprender lleva tiempo: asignar o quitar el punto de habilidad es al
  momento, así que los diamantes aceleran el desbloqueo inicial (una mejora cada vez, por mascota).
  También en el modo de pruebas (que empieza con 1000 diamantes y donde las aves sueltan una pluma
  cada minuto).

Dónde: tocar un huevo o el **reloj de arena** de la pestaña Info del cajón del bioma (tocar una
mascota abre su Info) abren la espera (`SpeedUpDialog`); las mejoras, además, desde la tarjeta "Entrenando…" del libro
(botón **Ya**) y desde la estrella que se entrena en el árbol (**Terminar ya**).

## 6. Sumideros de oro que empujan a los diamantes

- **Especies a la venta**: las de oro cuestan de 50 a 400 (~1 a 7 días de oro jugando a diario).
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

## 7. La tienda

Un panel lateral a todo el alto (`ShopDrawer`, botón del **puesto de mercado** arriba a la izquierda)
con el mismo sistema de **pestañas de carpeta** que el cajón de la mascota (`SideFolderRail`): a su
izquierda, arriba la X y debajo cuatro pestañas con icono que se reparten el alto, en este orden:
**Huevos**, **Especies**, **Diamantes** y **Oro** (oro y barras de energía); la elegida, con el borde
dorado, se funde con la página. En la página, una cabecera con el nombre de la pestaña y el oro y los
diamantes que se tienen. El botón de la
tienda abre la última vista (de entrada, Huevos). El contador de oro abre directamente la pestaña Oro
(se toca el contador, sin "+"); el de diamantes, que sí lleva **"+"** (es dinero real), la de
Diamantes; en la tienda, el "+" del saldo de diamantes salta a esa pestaña. La pestaña Diamantes
empieza por los **paquetes** y la cantidad libre; debajo, la nota del pago simulado. Las especies aún sin desbloquear salen en
silueta con un candado y una sola pista arriba ("Vence a su jefe para ponerla a la venta"). Los
**biomas** van en su propio panel (botón de biomas), con el mismo encabezado. En el reloj no hay tienda (sí se puede
terminar ya una mejora desde el libro, y elegir la especie del huevo).

## 8. Métricas para ajustar (los valores de ahora son de partida)

- **Euros por diamante**: de 0,0124 € (80 por 0,99 €) a 0,0077 € (6500 por 49,99 €).
- **Oro por diamante**: 5 (paquete pequeño), 6 y 7,1 (grande). Con el oro a ~60 al día jugando, un
  día de oro son ~9-12 diamantes.
- **Diamantes gratis al día**: ~2,7 → una especie de pago (120) son ~44 días sin pagar; el bioma de
  pago (150), ~55; acabar ya un polluelo (20), ~7.
- **Oro por diamante frente a los sumideros**: recuperar una mejora (100 de oro) son ~14-20 diamantes;
  una especie de ★★★★★ (400), ~56-80.
- **Esperas**: en el tutorial se pagan con los 70 diamantes de regalo; después, un huevo y su polluelo cuestan 31,
  algo más de un tercio del paquete más pequeño (80).

## 9. Pendiente

- **Pago real**: conectar la pasarela de cada plataforma (Google Play Billing en Android; en
  escritorio, por definir) y validar las compras, idealmente en un servidor (hoy no existe).
- Quitar la compra de una **cantidad escrita** (solo sirve para probar) y dejar los paquetes.
- Qué pasa con los diamantes si se borra la partida o se cambia de dispositivo (hoy se guardan solo en
  el dispositivo, con la partida).
- **Arte definitivo** del diamante y de la urraca de los banners; más banners con la urraca (ofertas,
  la pantalla de compra).
- Precios definitivos de los paquetes y de lo que se compra con diamantes.
