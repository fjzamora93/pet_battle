# Propuesta: rediseño del sistema de cuidados

Estado: **propuesta aceptada, en implementación**. Cada sección dice si está ✅ **hecha** (y
entonces lo que vale es lo que describen [reglas-de-cuidado.md](reglas-de-cuidado.md) y
[reglas-de-combate.md](reglas-de-combate.md)) o ⏳ **pendiente**. El resumen de lo que falta está
al final, en "Pendientes".

Fecha: 2026-12-20 (séptima versión: las plumas dan 1 punto de habilidad y las mejoras pasan a un árbol de constelación. Sexta versión: hecho el señuelo con su sprite provisional; mejoras sin árbol,
todas al mismo nivel, con Tamaño y Enfriamiento en todas las habilidades; las plumas regaladas
caen al suelo y se quedan hasta que se recogen. Quinta versión: hechas las plumas (bolsa, darlas a una mascota, mejoras
ocultas hasta desbloquearlas) con regalos provisionales sin vínculo; quitado el modo defensa;
en el modo de pruebas no se gana experiencia y el nivel se sube y baja a mano. Cuarta versión: decididos los puntos de habilidad por nivel, la experiencia
según el cuidado, las plumas que se aplican a una mascota y se acumulan, las mejoras comunes a
todas las habilidades y abrir todos los biomas; hechos la rareza por especie, los biomas, los
puntos de habilidad, la experiencia y el oro según el cuidado).

> **Sin producción: se puede reemplazar libremente.** El juego está en desarrollo y no hay
> partidas de jugadores que conservar. Al cambiar las necesidades, la rareza o las mejoras **no
> hace falta migrar partidas guardadas ni mantener compatibilidad**: se reemplaza el modelo y,
> si una partida vieja no encaja, se empieza de cero.

---

## Resumen

**La idea central:** dejar de pedirle al jugador que vigile barras y pasar a que **la mascota
pida lo que quiere**. Cada petición se resuelve con **un solo gesto con sentido**, y cuidar
**hace avanzar algo que se conserva**. Lo más importante que se gana cuidando son las **plumas
de colección**, que dan puntos de habilidad para las mejoras de combate (además de los niveles). Así, el cuidado alimenta
directamente al combate.

| # | Propuesta | En una frase | Estado |
|---|---|---|---|
| 1 | **Peticiones** | La mascota enseña un bocadillo con lo que necesita o le apetece. Cumplirla tiene premio. | ⏳ |
| 2 | **4 necesidades** | Hambre, Energía, Ánimo y Aseo, cada una con una sola forma de cuidarla. Se reemplaza el modelo sin migrar. | ⏳ |
| 3 | **Antojos de comida** | Cuando tiene hambre, pide una comida concreta de su dieta. Darle su antojo vale más. | ⏳ |
| 4 | **Charco de baño** (en lugar de la ducha) | Se deja un charco en el suelo y la mascota va a bañarse sola. La suciedad se ve en el sprite. | ⏳ |
| 5 | **Sueño por especie y siesta** | Diurnas, crepusculares y nocturnas duermen a distintas horas. Fuera de su horario, la siesta recupera la energía en tiempo real. Dormida no pelea. | ⏳ |
| 6 | **El señuelo** (en lugar de los mimos) | Juego de puntería con la habilidad equipada: oleadas de señuelos de madera que hay que derribar en 10 s, cada vez más y más duros, hasta que no puedas con la oleada. | ✅ (falta el botón Probar del libro y el vínculo) |
| 7 | **Vínculo** | Progresión por mascota (corazones) que solo sube. Desbloquea nombre, regalos, trucos y accesorios. | ⏳ |
| 8 | **Regalos** | Una mascota con vínculo y bien cuidada deja a veces un regalo: monedas, comida rara o una **pluma de colección**. | ⏳ (versión provisional de plumas, ✅) |
| 9 | **Plumas y mejoras** | Cada pluma se da a una mascota de su elemento y le da **1 punto de habilidad**, que se gasta libremente en el **árbol de constelación** de mejoras de cualquier habilidad (cada mejora pide la anterior de su rama). | ✅ (falta el álbum) |
| 10 | **Rareza por especie y biomas abiertos** | La rareza (1 a 5 estrellas) es de cada especie y decide lo fácil que es conseguirla. Todos los biomas se pueden comprar y visitar. | ✅ |
| 11 | **Rutina diaria y racha** | 3 tareas pequeñas al día; completarlas da un cofre y alarga una racha con premios. | ⏳ |
| 12 | **"Bien cuidada" y experiencia según el cuidado** | +50 % de oro si todo el equipo entra bien cuidado; la experiencia del duelo, proporcional al cuidado (nada sin cuidar, × 1,5 con todo lleno). | ✅ |
| 13 | **Ritmo de sesiones** | Las necesidades caen más despacio: bastan 2-4 visitas cortas al día. | ⏳ |

**El bucle resultante:** abres la app → recoges los regalos (con suerte, una pluma que
desbloquea una mejora) → ves los bocadillos → resuelves cada petición con un gesto o una partida
al señuelo → suben el vínculo y la rutina del día → luchas con mascotas bien cuidadas (más oro y
XP) y con las mejoras que has desbloqueado → crías o consigues especies más raras, que traen
plumas de mejoras de nivel más alto → vuelves por los regalos y la racha.

**Lo que se quita:** los mimos a base de toques, la ducha manteniendo pulsado, dormir 10 s para
llenar la energía, la noche igual para todas las especies, el plumaje y el pico y las garras
como necesidades, la rareza al azar de cada mascota (✅ quitada) y ganar puntos de habilidad
por victorias (✅ quitado: ahora, 1 por nivel).

---

## Diagnóstico: por qué hoy aporta poco

1. **No hay decisiones.** Cada necesidad tiene una solución instantánea: la ducha llena las
   tres de salud en medio segundo, 10 s de sueño llenan el descanso y la diversión se sube
   tocando.
2. **Lo que hay es repetitivo.** Los mimos (+10 por toque) y la ducha mantenida.
3. **Hay que leer barras.** Nada en la escena te dice "tengo hambre".
4. **Solo castiga, y no da nada.** Cuidar bien sirve únicamente para que los stats no bajen, y
   no conecta con la progresión del combate (habilidades y mejoras).
5. **El ritmo castiga la ausencia.** Con el hambre a −18/h, una mascota pasa de 80 a estar
   descuidada en unas 3 h despierta.
6. **Todas las especies viven igual,** y la rareza de una mascota (al azar) no tiene efecto.
7. **El modo de pruebas lo apaga todo.** Con las necesidades siempre a 100, ahora mismo el
   cuidado no tiene ningún efecto. Para probar esta propuesta hace falta poder desactivarlo (o
   que deje de forzar las necesidades).

## Principios de diseño

- **La mascota pide y el jugador responde.** No hay que adivinar ni memorizar.
- **Un gesto por cuidado.** Lo que requiere habilidad es un juego con principio y final, no
  repetir el mismo toque.
- **Todo se ve.** Suciedad en el plumaje, bostezos, el bocadillo, la pluma y la mejora que
  desbloquea.
- **Recompensa antes que castigo.** Lo que engancha es lo que se gana.
- **Pocas reglas, todas a la vista.** Sin multiplicadores ocultos.
- **Barato de implementar.** Reutilizar lo que ya existe (comida en el suelo, el motor del
  duelo, el árbol de mejoras, la simulación de la app cerrada).

---

## Desglose

### 1. Peticiones (la mascota pide) ⏳

Encima de la mascota aparece un **bocadillo** con un icono: lo que necesita o le apetece. Una
mascota enseña **como mucho un bocadillo a la vez**, el más urgente; las demás peticiones esperan
en cola.

| Tipo | Cuándo sale | Peticiones |
|---|---|---|
| **Necesidad** | Cuando una necesidad baja de **50** (se calcula, no se guarda) | 🍽️ hambre (con antojo, ver 3), 💤 sueño, 🛁 baño, 🎯 practicar (ánimo bajo → el señuelo, ver 6) |
| **Deseo** | 1-3 veces al día, al azar | ⚔️ "¡quiero pelear!" (un duelo con ella, se gane o se pierda), 🐦 "quiero un compañero" (cuando está sola: anima a criar o a conseguir otra de su especie), ⭐ antojo especial (una comida concreta aunque no tenga hambre) |

- **Cumplir una petición:** animación de alegría, **+5 de ánimo**, +vínculo (ver 7) y cuenta para
  la rutina diaria (ver 11). Los deseos dan además 3 monedas.
- **Ignorarla:** no pasa nada extra. La necesidad sigue bajando y el deseo caduca a las pocas
  horas.
- **Urgencia visible:** el bocadillo cambia de color (blanco < 50, ámbar < 30, rojo < 15).
- **Dormida no pide** (salvo que la despiertes).
- **En el reloj** funciona especialmente bien: un bocadillo se entiende de un vistazo.
- **Opcional, más adelante:** notificaciones locales con la app cerrada.

**Coste técnico.** Las peticiones de necesidad son una función pura de las necesidades; solo se
guardan los deseos (tipo y hora de caducidad).

### 2. Cuatro necesidades ⏳

Se **reemplaza el modelo** de 6 necesidades por 4, cada una con **una sola forma de cuidarla**:

| Necesidad | Sustituye a | Se cuida con | Stat de combate |
|---|---|---|---|
| **Hambre** | Hambre | Comida (y antojos) | Daño |
| **Energía** | Descanso | Dormir (horario propio y siesta) | Velocidad |
| **Ánimo** | Diversión | El señuelo y las peticiones cumplidas | Confianza |
| **Aseo** | Higiene y plumaje | Charco de baño | Daño y confianza (a medias) |

- **El pico y las garras** dejan de ser una necesidad: pasan a ser **un estado solo de combate**
  (ya se afilan solos en el duelo) que empieza siempre en su valor base.
- **Social y clima** siguen siendo ambientales. Social genera el deseo "quiero un compañero".
- Se mantiene que cada punto que falta resta lo mismo (lineal). Con todo a 100 los stats son los
  de ahora.
- **Sin migración**: se cambia `PetNeedsEntity` y lo que dependa de ella.

### 3. Antojos de comida ⏳

- Cuando tiene hambre, el bocadillo enseña **una comida concreta de su dieta**: su **antojo**.
- **Darle el antojo:** +40 de hambre y +vínculo. **Otra comida de su dieta:** +25, como ahora.
- El antojo sale al azar de su dieta, con más peso para su **comida favorita**.
- En el polluelo, el antojo es una **pista de en qué se convertirá**.
- Si dejas el antojo en el suelo, **va primero la que lo pidió**.

### 4. Charco de baño (en lugar de la ducha) ⏳

- **La suciedad se ve:** con el aseo por debajo de 50, el sprite lleva manchas o plumas revueltas
  (una capa encima del sprite con dos niveles).
- **Bañarla:** se coge el agua, se toca el suelo y aparece un **charco**; la mascota va a bañarse
  sola (aleteo, salpicaduras, sacudida). Un gesto, aseo lleno.
- **Las demás también pueden ir:** un charco puede bañar a varias.
- Se seca a los 15 s si nadie lo usa.

### 5. Sueño por especie y siesta ⏳

**Horario de sueño.** Cada especie tiene un **ritmo de vida**:

| Ritmo | Duerme sola | Especies |
|---|---|---|
| **Diurna** | 0:00–6:00 (la noche) | Arrendajo, cuervo, urraca, abejaruco, paloma blanca, cernícalo, martín pescador, golondrina, lavandera, abubilla, milano real, alcaudón, gorrión, pito real, mito, curruca cabecinegra, estrilda, vencejo, jilguero, mosquitero, focha, gaviota reidora y garza bueyera |
| **Crepuscular** | 1:00–4:00 y 13:00–16:00 (dos sueños cortos) | Mirlo, petirrojo, ánade real y flamenco |
| **Nocturna** | 12:00–18:00 (el mediodía) | Mochuelo, cárabo y chotacabras |
| **Polluelo** | Como la especie a la que crecerá si viene de cría; si no, diurno | — |

- Las asignaciones siguen, en lo posible, a la especie real.
- **Se ve en su ficha** (sol, luna o sol y luna).
- **En su horario se duerme sola:** recupera energía, lo demás baja al 40 % y no pide nada.
- **Se la puede despertar** sin castigo: deja de recuperar energía y pedirá dormir en cuanto baje
  de 50.
- **Lo que aporta:** a cada hora hay alguna despierta y otra durmiendo, y las nocturnas son las
  que están frescas para luchar de noche.
- **Sustituye a la regla actual** de que de noche todas descansan sin dormirse.

**Siesta (fuera de su horario).**
- Dormir a mano recupera la energía **en tiempo real**: de 0 a 100 en unos **30 minutos**.
- **Dormida no puede pelear**: hay que decidir entre luchar ya con ella o dormirla y luchar con
  otra.
- **La pide ella** (💤 y bostezos) cuando baja de 50.
- **Bonus "Descansada":** si la siesta llega a 100 sin interrumpirla, +vínculo.

**Coste técnico.** Un campo `activity` por especie, una función "¿está en su horario de sueño?" y
el ritmo de recuperación. La simulación de la app cerrada cambia "¿era de noche?" por "¿era su
horario de sueño?".

### 6. El señuelo (minijuego de puntería con la habilidad equipada) ✅

**Hecho ✅** como se describe en las reglas (reglas-de-cuidado.md, sección 2): botón del señuelo en
la barra de acciones, opciones recordadas, oleadas de 10 s, 1 de vida por golpe (con 0,3 s de
gracia en vez de "una por lanzamiento"), huida, récord, +2 de ánimo por derribado y −5 de
energía. Sprite provisional: la hoja de referencia repintada a madera, una por vida (sin las
animaciones de golpe, rotura y huida, que siguen pendientes). Falta: el botón **Probar** del libro
y el vínculo (no existe aún).


Sustituye a los mimos. Es **el único minijuego** y sirve también de **entrenamiento**: se ve
cómo funcionan las habilidades equipadas y se practica la puntería antes del combate.

**El señuelo.** Un **pájaro de madera** (el señuelo que usan los cazadores) con alas
articuladas. Cada señuelo tiene **1, 2 o 3 de vida**, que se ven como muescas encima.

**Cómo se juega.**
- La mascota vuela en la arena del duelo como siempre, con **sus tres huecos equipados**: la
  automática se lanza sola hacia el señuelo más cercano, la manual se lanza tocando la pantalla y
  la pasiva actúa al chocar (o el anillo, al tocarlo).
- El juego va por **oleadas**. En cada una entran uno o varios señuelos que **vuelan como un
  rival normal** (en línea recta y rebotando, con la física del duelo), pero **no atacan**.
- **Cada oleada dura 10 segundos.** Si los derribas a todos antes, pasa a la siguiente tras una
  pausa corta con el aviso de lo que viene ("Oleada 5: 2 señuelos × 2 vidas"). Si a los 10 s
  queda alguno, **sale volando de la pantalla y la partida termina**.
- **Cada ataque que da a un señuelo le quita 1 de vida**, sea cual sea su daño. Un mismo
  lanzamiento quita como mucho 1 de vida a cada señuelo, aunque golpee varias veces (así la
  Perdigonada o una estela no lo derriban de una vez), pero un cono o un área que pilla a varios
  señuelos le quita 1 a cada uno. Los efectos que duran (quemadura, sangrado) no quitan vida.
- **La confianza cuenta**: si la tirada de puntería falla, el disparo sale desviado, como en el
  duelo. Una mascota con poco ánimo o aseo acierta menos, así que cuidarla también se nota aquí.
- **Gasta 5 de energía** por partida.

**La progresión de las oleadas.** Primero sube la vida y después el número de señuelos:

| Oleada | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | … |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Señuelos | 1 | 1 | 1 | 2 | 2 | 2 | 3 | 3 | 3 | 4 | … |
| Vida de cada uno | 1 | 2 | 3 | 1 | 2 | 3 | 1 | 2 | 3 | 1 | … |

Sigue así sin final: la partida dura hasta que la mascota no es capaz de derribar una oleada
entera en 10 s. Como cada oleada tiene el mismo tiempo y cada vez más vida que quitar, siempre
llega un momento en que no se puede.

**Antes de empezar se eligen dos opciones:**
- **Señuelos de la primera oleada:** de **1 a 10**.
- **Vida mínima:** **1, 2 o 3**. Es la vida con la que empieza cada grupo. Con mínimo 2, la
  secuencia es 2, 3, y al subir un señuelo vuelve a 2. Con mínimo 3, todas las oleadas son de
  vida 3 y cada una suma un señuelo.

Ejemplo, empezando con 3 señuelos y vida mínima 2: 3 × 2, 3 × 3, 4 × 2, 4 × 3, 5 × 2…

El juego **recuerda las dos opciones** (se guardan en la partida). Al volver salen las de la
última vez.

**Puntuación y premio.**
- Se cuentan los **señuelos derribados** en la partida. Así, empezar con más señuelos o más vida
  no penaliza: se derriban más por oleada.
- Al acabar se ve el total, la oleada a la que se llegó y el **récord** de la mascota.
- **Ánimo:** +2 por señuelo derribado (no pasa de 100).
- **Vínculo:** +2 con 10 derribados y +3 con 25, **una vez por mascota cada 4 h**.
- No da oro ni XP: no sale a cuenta repetirlo sin fin.

**Como entrenamiento.** En el libro de habilidades, una habilidad aprendida tiene un botón
**Probar**: abre el señuelo con esa habilidad en su hueco (sin cambiar lo equipado). Probar desde
el libro no da ánimo ni vínculo y no gasta energía.

**El sprite del señuelo (hay que hacerlo).**
- **Aspecto:** un pájaro de madera tallada con la pintura algo gastada, las vetas a la vista y
  alas sujetas con bisagras o clavos. Se tiene que distinguir de un pájaro de verdad a primera
  vista.
- **La vida se ve en el señuelo:** con 1 de vida, madera clara sin pintar; con 2, pintado; con 3,
  pintado y con refuerzos de metal. Al perder vida le salen grietas y saltan astillas.
- **Animaciones** (mismo tamaño de casilla que las hojas de los pájaros, 176 × 176, y las vistas
  que use el duelo):

  | Animación | Frames | Uso |
  |---|---|---|
  | Vuelo | 4 | Aleteo rígido, de juguete: las alas suben y bajan sobre la bisagra |
  | Golpe | 2 | Destello y astillas al perder 1 de vida |
  | Rotura | 5 | Se parte en piezas que caen (al llegar a 0) |
  | Huida | 3 | Acelera y se inclina al salir de la pantalla a los 10 s |

  Las tres pinturas pueden ser tres hojas o una hoja con capas de pintura y refuerzos encima.
  Las grietas pueden ser una capa aparte con dos niveles. Opción barata para el prototipo:
  repintar a madera la fila de vuelo de la hoja de referencia con `recolor_species.py` y añadir
  después la rotura.
- Cuando exista, se documenta en [sprites-de-pajaros.md](sprites-de-pajaros.md).

**Coste técnico.** Reutiliza el motor del duelo: rivales especiales (vida en golpes en vez de
puntos, sin habilidades, sin frenesí), varios a la vez, un temporizador por oleada, la salida de
pantalla a los 10 s y el contador. Lo nuevo de verdad es el sprite y el soporte de **varios
rivales a la vez**, si el duelo aún no lo tiene. No hay en el reloj (allí no hay combate).

### 7. Vínculo ⏳

Algo que **solo sube** y se ve: cada mascota tiene un **vínculo de 0 a 5 corazones** (por
ejemplo, 10, 20, 35, 50 y 75 puntos).

| Acción | Puntos |
|---|---|
| Petición cumplida | +1 |
| Antojo acertado | +2 |
| Siesta completa | +1 |
| Señuelo: 10 / 25 derribados (una vez cada 4 h) | +2 / +3 |
| Deseo cumplido | +2 |
| Duelo ganado | +1 |

- **No baja.** Descuidar a la mascota se nota en sus necesidades, no en el vínculo.

| Corazón | Desbloqueo |
|---|---|
| 1 | Poder ponerle nombre |
| 2 | Empieza a traer **regalos** (ver 8) |
| 3 | Un **truco** propio de su especie en las animaciones de reposo |
| 4 | Un **accesorio** cosmético que se ve en el bioma y en el duelo |
| 5 | Escudo de nivel con borde de corazón y más probabilidad de regalo |

- **Sin efecto en los stats de combate**, a propósito.
- **Cría (opcional):** cambiar "los dos por encima del 90 % de satisfacción" por "los dos con 2
  corazones o más y bien cuidados".

### 8. Regalos ⏳ (versión provisional ✅)

**Versión provisional ✅** (`GiftRules`), para que la partida normal tenga plumas mientras no hay
vínculo: cada 8 h, cada adulta bien cuidada tiene un **30 %** de regalar una **pluma de su
especie**, que **cae al suelo de su bioma** y se queda allí hasta que se recoge con un toque
(entonces sale el aviso y pasa a la bolsa). Sin monedas ni comida rara. Lo que sigue es la
versión completa, aún pendiente.

**Quién.** Una mascota con **2 corazones o más** y **bien cuidada** (sus 4 necesidades por
encima de 70; ver 12).

**Cuándo.** Como mucho **un regalo cada 8 horas** por mascota. Al cumplirse las 8 h se tira el
dado una vez, con el estado que tenga la mascota en ese momento:

| Vínculo | Probabilidad de regalo |
|---|---|
| 2 corazones | 30 % |
| 3 corazones | 40 % |
| 4 corazones | 50 % |
| 5 corazones | 60 % |

Funciona igual con la app abierta que cerrada (la simulación del tiempo hace la tirada en el
minuto en que tocaba).

**Qué trae.**

| Regalo | Probabilidad | Qué hace |
|---|---|---|
| **Pluma de colección** | 40 % | Una pluma **de su especie**, con una rareza al azar entre 1 y la de su especie. Va a la bolsa de plumas (ver 9) y al álbum |
| **Monedas** | 40 % | 5 a 10 de oro |
| **Comida rara** | 20 % | La come cualquier especie: +40 de hambre, cumple cualquier antojo y da +2 de vínculo. Se guarda hasta que la uses |

**Cómo se recoge.** Aparece en el suelo del bioma junto a la mascota, con un brillo, y se
recoge con **un toque**. No caduca, pero mientras no lo recojas esa mascota no trae otro. Al
recoger una pluma sale una tarjeta ("Pluma de abejaruco ★★★") que ofrece dársela ya a una
mascota o guardarla.

**Coste técnico.** Por mascota, la hora del último regalo y el regalo pendiente. Una tirada al
azar en la simulación del tiempo.

### 9. Plumas y mejoras de combate ✅ (álbum y mejoras de Tamaño y Enfriamiento ⏳)

**Puntos de habilidad ✅.** Cada nivel que sube una mascota le da **1 punto de habilidad**; es la
única forma de conseguirlos (ya no los dan el entrenamiento ni los escenarios intermedios de la
campaña). Siguen sirviendo para comprar mejoras. El ritmo de subida de nivel queda como está y
se debatirá aparte (ver "Pendientes"). En el **modo de pruebas** no se gana experiencia: el nivel
se sube y se baja a mano en el panel de la mascota, y con él sus puntos de habilidad ✅.

**Mejoras ocultas ✅.** En la **partida normal**, las mejoras de las habilidades están
**bloqueadas e invisibles**. La única forma de desbloquearlas son las **plumas de colección**.
Una mejora desbloqueada se ve en el árbol de esa mascota y **se puede comprar o no** con puntos
de habilidad, como ahora (una de dos en cada nivel del árbol). En el **modo de pruebas** todas
están visibles y son gratis, como hoy.

**La pluma ✅.** Cada pluma tiene **una especie** ("pluma de abejaruco") y **una rareza** (1 a 5
estrellas). Una especie de rareza N da plumas de rareza **entre 1 y N** (ver 10): un ave rara da
plumas de su rareza o inferiores.

**Las plumas se acumulan y se dan a una mascota ✅** (botón de la pluma en el bioma; en el modo de
pruebas, con botones para conseguir una de cada rareza).
- Las plumas van a una **bolsa** y se **acumulan** por tipo (especie y rareza): "Pluma de
  abejaruco ★★★ × 3".
- **Una pluma desbloquea una mejora para una sola mascota.** Al usarla se elige **qué mascota**
  la recibe. Solo pueden recibirla las que tienen el **elemento de la pluma** (el elemento
  primario de su especie) entre los suyos, primario o secundario. Las demás salen apagadas, con
  el motivo.
- Se gasta una pluma de la bolsa y esa mascota desbloquea **una mejora al azar**:
  - **la especie de la pluma decide el elemento** (su elemento primario: el abejaruco, aire);
  - **la rareza decide el nivel de la habilidad**:

    | Rareza de la pluma | Habilidad que mejora (del elemento de la pluma) |
    |---|---|
    | ★ | Activa 1 (básica) |
    | ★★ | Activa 2 (corto alcance) |
    | ★★★ | Activa 3 (largo alcance) |
    | ★★★★ | Pasiva 2 (anillo) o activa 4 (cono), al azar entre las que tengan mejoras por desbloquear |
    | ★★★★★ | Activa 5 (área) o activa 6 (especial), al azar entre las que tengan mejoras por desbloquear |

  - dentro de esa habilidad, una mejora al azar entre las que esa mascota aún no tiene
    desbloqueadas. **No hay árbol**: todas las mejoras están al mismo nivel.
  - ★ también puede tocar la pasiva 1 (al chocar).
- Ejemplo: una **pluma de abejaruco ★★★** dada a una lavandera (aire) le desbloquea una mejora
  del **Vendaval** (aire, activa 3), por ejemplo Tamaño. Luego la compra con sus
  puntos si quiere.
- Se puede desbloquear aunque la mascota aún no conozca esa habilidad: la tendrá lista cuando la
  aprenda.
- Al usarla, una tarjeta dice qué ha desbloqueado.
- **Plumas que no sirven:** si esa habilidad ya tiene todo desbloqueado para esa mascota, la
  pluma no se gasta y se avisa. Se puede probar con otra mascota.

**Mejoras de todas las habilidades ✅.** Sin árbol: cada habilidad tiene su lista, cada mejora se
compra una vez por 1 punto, en cualquier orden. Todas las habilidades (pasivas y activas, de la 1 a
la 6) tienen estas dos:
1. **Tamaño:** zona de golpe más grande.
2. **Enfriamiento:** recarga más corta.

Además, las activas 1 y 3 tienen velocidad, rebote y romper; la activa 2, velocidad, alcance y
romper; el anillo, su efecto en enfriamiento. El resto de mejoras de las pasivas 1, los conos, las
áreas y las especiales están **por decidir** (las irás pensando); de momento solo tienen Tamaño y
Enfriamiento.

**El álbum ⏳.** Una página por especie con una casilla por cada rareza que puede dar (de 1 a la
suya), con cuántas has conseguido de cada una (aunque ya las hayas usado).

**Coste técnico.** La bolsa de plumas en la partida, las mejoras desbloqueadas de cada mascota,
un filtro en el árbol del libro (solo se ven las desbloqueadas en la partida normal), el diálogo
para elegir la mascota y el álbum. Para las mejoras de Tamaño y Enfriamiento en todas las
habilidades hay que tocar el duelo (zona de golpe y recarga de cada tipo de habilidad). Los
rivales y jefes no cambian: siguen llevando mejoras según sus puntos de dificultad.

### 10. Rareza por especie y biomas abiertos ✅

Hecho tal como se describe en [reglas-de-cuidado.md](reglas-de-cuidado.md) (secciones 3, 4 y 5).
En resumen:

- **La rareza es de cada especie** (1 a 5 estrellas) y se ve en la ficha y en el escudo de nivel.
  Ya no hay tiradas al comprar huevos ni al criar.
- **Una legendaria por elemento:** cada pluma mejora habilidades del elemento primario de su
  especie, así que cada elemento necesita una especie ★★★★★ para que sus áreas y especiales se
  puedan mejorar. Dentro de cada elemento, la rareza sigue el orden de los jefes de la campaña:

  | Elemento | ★ | ★★ | ★★★ | ★★★★ | ★★★★★ |
  |---|---|---|---|---|---|
  | Fuego | Petirrojo | | Cernícalo | | Estrilda común |
  | Aire | Lavandera | | Mito | | Abejaruco |
  | Electricidad | Golondrina | | Vencejo | | Pito real |
  | Agua | Gaviota reidora, focha común | Arrendajo | Martín pescador | Ánade real | Flamenco |
  | Tierra | Gorrión | | Urraca | | Abubilla |
  | Luz | Jilguero | Mosquitero | Garza bueyera | | Paloma blanca |
  | Oscuridad | Mirlo | Curruca cabecinegra | Mochuelo | Cárabo común | Chotacabras |
  | Sangre | Cuervo | | Alcaudón | | Milano real |

  En la luz, los jefes de la campaña pasan a seguir este orden (el mosquitero deja de ser el
  último).
- **Conseguir las raras:** al crecer, el polluelo sortea entre las especies candidatas con más
  peso cuanto más común (100, 50, 25, 10 y 4). Dos de la misma especie crían esa especie, así que
  una pareja de raras es lo más valioso.
- **Todos los biomas abiertos:** se compran por 20 de oro y se visitan desde el botón de biomas
  (arriba a la izquierda). Cada especie se puede conseguir en sus biomas.
- **Plumas por rareza ⏳:** una especie de rareza N da plumas de 1 a N, todas igual de probables
  (se hará con los regalos, sección 8).

### 11. Rutina diaria y racha ⏳

- Cada día, **3 tareas pequeñas** sorteadas de una lista corta, por ejemplo:
  - cumple 3 peticiones;
  - dale su antojo a 2 mascotas;
  - derriba 15 señuelos en una partida;
  - completa una siesta;
  - gana un duelo con una mascota bien cuidada.
- **Completar las 3:** un cofre con oro (por ejemplo, 15) y una pequeña probabilidad de comida
  rara.
- **Racha:** a los 3, 7 y 14 días seguidos, un premio mayor (un huevo gratis, un accesorio).
- **Sin castigo duro:** perder un día deja la racha a la mitad, no a 0.

### 12. "Bien cuidada" y experiencia según el cuidado ✅

Hecho tal como se describe en las dos reglas (sección 2 de cuidado, sección 4 de combate;
`PetCare`):

- **Bien cuidada:** sus necesidades que dependen del jugador **todas por encima de 70**. Hoy son
  hambre, descanso, diversión, higiene, plumaje y pico y garras; con las 4 necesidades nuevas
  (2) serán hambre, energía, ánimo y aseo. Social y clima no cuentan.
- **Oro +50 %** si **todo el equipo** que entra al duelo está bien cuidado: 15 por victoria y 8
  por derrota. Solo en la partida normal. El resumen del final lo indica.
- **Experiencia proporcional al cuidado:** la del duelo se multiplica por **1,5 × el nivel de
  cuidado** de la ganadora (la media de esas necesidades, de 0 a 1): con todo lleno, × 1,5; a la
  mitad, × 0,75; sin cuidar, nada. Como los puntos de habilidad salen de subir de nivel, cuidar
  acelera también las mejoras.
- **Qué no cambia:** la penalización de stats ni la vida inicial, así que no toca el balance de
  los duelos ni las simulaciones.
- ⏳ Falta: el corazón brillante de "bien cuidada" junto al nombre y el aviso en la elección de
  equipo (qué mascota falla y qué le falta). Es también la condición de los regalos (8).

### 13. Ritmo de sesiones ⏳

Objetivo: **2-4 visitas al día de 1-3 minutos**.

| Necesidad | Hoy | Propuesta (punto de partida) | De 100 a petición (50) |
|---|---|---|---|
| Hambre | −18/h | −8/h | ~6 h |
| Energía | −4/h (y −1 por disparo) | −4/h despierta; el combate y el señuelo la gastan | según lo que luche |
| Ánimo | −12/h (+50 % por necesidad descuidada) | −6/h (se mantiene el +50 %) | ~8 h |
| Aseo | Higiene −8/h, plumaje −3/h | −5/h; el combate la gasta | ~10 h |

Dormida (en su horario o en una siesta), todo baja al 40 %.

---

## Qué se quita

| Hoy | Se sustituye por |
|---|---|
| Mimos: +10 por toque | El señuelo (6) y las peticiones cumplidas (1) |
| Ducha manteniendo pulsado | Charco de baño (4) |
| Dormir 10 s y descanso lleno | Siesta en tiempo real (5) |
| De noche todas descansan igual | Horario de sueño por especie (5) |
| Higiene y plumaje por separado | Aseo (2) |
| Pico y garras como necesidad de cuidado | Solo estado de combate (2) |
| Leer las barras para saber qué le falta | Bocadillos (1) y suciedad visible (4) |
| Rareza al azar por mascota (`TierRules`) | Rareza por especie (10) ✅ |
| Puntos de habilidad por victoria | 1 punto por nivel (9) ✅, y plumas que desbloquean qué se puede comprar (9) ⏳ |

La **exploración** no forma parte de esta propuesta: hoy está fuera del juego.

## Pendientes

### Por implementar (ya decidido)

En el orden sugerido:

1. **Las 4 necesidades** (2) y el nuevo ritmo (13). Reemplazo directo, sin migración.
2. **Peticiones** de necesidad (1).
3. **Antojos** de comida (3).
4. **Charco de baño** y suciedad visible (4).
5. **Horario de sueño por especie** y siesta en tiempo real (5).
6. **Indicadores de "bien cuidada"** en el bioma y en la elección de equipo (12).
7. **Vínculo** (7) y **regalos** completos (8), que sustituyen a la versión provisional.
8. ~~**Plumas** (9)~~ ✅ hecho.
9. ~~**Mejoras de Tamaño y Enfriamiento** (9)~~ ✅ hecho.
10. ~~**El señuelo** (6)~~ ✅ hecho con el sprite provisional; falta el botón Probar del libro.
11. **Rutina diaria y racha** (11).
12. **Deseos** (1).
13. **Contenido:** sprite definitivo del señuelo, álbum de plumas, trucos y accesorios por vínculo.

### Por decidir

- **Ritmo de subida de nivel.** Ahora que los puntos de habilidad solo salen de subir de nivel
  (1 por nivel, hasta 10), cuántos niveles hay y cuánta experiencia cuesta cada uno decide
  cuántas mejoras puede tener una mascota. De momento se queda como estaba (10 × (n + 1) XP, nivel
  máximo 10).
- **El resto de mejoras de cada habilidad**, aparte de Tamaño y Enfriamiento, para los árboles de
  las pasivas, los conos, las áreas y las especiales.
- **Dificultad de la campaña:** algunos jefes deben atascar al jugador (los primeros niveles se
  superan fácil). Se verá más adelante.
- ¿El deseo "pelear" da su premio aunque se pierda el duelo? (La propuesta dice que sí.)
- ¿Se cambia la condición de la cría al vínculo o se mantiene la satisfacción del 90 %?
- ¿El botón Probar deja probar también habilidades no aprendidas?

## Impacto en balance y documentación

- **Combate:** con las necesidades llenas los stats no cambian. Al hacer las 4 necesidades
  cambiará qué necesidad resta a cada stat, y el pico y las garras pasarán a ser solo de combate.
  Las mejoras de Tamaño y Enfriamiento para todas las habilidades sí tocan el balance: habrá que
  simularlas.
- **Modo de pruebas:** hoy fuerza las necesidades a 100, así que el cuidado no se nota. Para
  probarlo hace falta poder desactivarlo. Las mejoras siguen todas disponibles en él.
- **Partidas guardadas:** no se migran.
- **Reloj:** peticiones, antojos, charco, sueño, vínculo y regalos funcionan igual. El señuelo no.
