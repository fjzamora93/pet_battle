# Reglas pendientes de definir

Ideas y sistemas **aún no implementados**. A diferencia de
[reglas-de-combate.md](reglas-de-combate.md) y [reglas-de-cuidado.md](reglas-de-cuidado.md),
que describen lo que hace el código, aquí se apunta lo planeado. Cuando algo se implemente,
se pasa al documento que corresponda y se quita de aquí.

Última actualización: 2026-12-22 (el señuelo incremental, hecho; queda lo que falta de él. Antes, el mismo día: añadido el señuelo incremental, sección 6. Antes, el mismo día: añadido cómo se aprenderán las mejoras de las habilidades de nivel 6, sección 5. Antes, el mismo día: el pago real de los diamantes pasa a [diamantes-y-pagos.md](diamantes-y-pagos.md); antes, el mismo día, añadido el pago real del ámbar, sección 4). 2026-12-21 (el equilibrio de la comida ya está hecho: pasa a reglas-de-cuidado.md, sección 5). 2026-12-20 (quitado el modo defensa, y con él la rotación de mascotas en la reserva y las especiales en defensa).

---

## 1. Combate entre jugadores (PvP)

Diseñar y crear una mecánica de combate entre varios usuarios.

Por definir:
- Formato del enfrentamiento (en tiempo real o por turnos, defensa contra ataque, simétrico…).
- Cómo se emparejan los jugadores y qué recompensas da.
- Qué se necesita en el servidor (hoy el juego no tiene backend ni cuentas: todo se guarda en
  el dispositivo).
- Cómo influyen las necesidades y el nivel de cada mascota en el combate PvP.

## 2. Clima real (API meteorológica)

Hoy la necesidad **clima** vale siempre 100. La idea es calcularla con el tiempo real.

- **Fuente**: Open-Meteo, consultada por *polling* **cada 30 minutos**:
  `https://api.open-meteo.com/v1/forecast?latitude=43.2630&longitude=-2.9350&current=weather_code`
  (coordenadas fijas de Bilbao).
- **Interpretación** del `weather_code` (códigos WMO) en tres estados:

  | Código | Significado | Estado |
  |---|---|---|
  | 0, 1 | Despejado, mayormente despejado | Soleado |
  | 2, 3, 45, 48 | Nublado, niebla | Nublado |
  | Cualquier otro (51 en adelante) | Llovizna, lluvia, nieve o tormenta | Lluvia |

  Referencia (pseudocódigo):

  ```
  enum WeatherState { soleado, nublado, lluvia }

  WeatherState parseWeatherCode(int code) {
    if (code == 0 || code == 1) {
      return WeatherState.soleado; // 0: Despejado, 1: Mayormente despejado
    } else if (code == 2 || code == 3 || code == 45 || code == 48) {
      return WeatherState.nublado; // 2-3: Nublado, 45-48: Niebla
    } else {
      return WeatherState.lluvia;  // 51+: Llovizna, lluvia, nieve o tormenta
    }
  }
  ```

Por definir:
- Cuánto vale la necesidad clima en cada estado (y si depende de la especie o del bioma).
- Si el clima afecta a algo más que a la velocidad (aspecto del cielo, comportamiento de las
  mascotas…).
- Qué pasa sin conexión o si la API falla (último valor conocido, 100 por defecto…).
- Cómo se trata el clima durante la puesta al día con la app cerrada (la API solo da el
  tiempo actual).
- Si la ubicación siempre es fija o se usa la del dispositivo.

## 3. Lógica de las habilidades de combate

En el duelo, los disparos (activas 1, 2 y 3: básica, corto y largo alcance), los conos (activa 4),
las auras (pasiva 2, con su lógica propia) y los golpes en área (activa 5) ya funcionan (ver
[habilidades.md](habilidades.md)). Falta la lógica propia que describen las áreas
de fuego y aire (arrastrar, subir la velocidad de ataque de los cercanos…), además de decidir si se
desbloquean por nivel.

## 4. Pago real de los diamantes

Lo pendiente del sistema de pagos (pasarela real, validación de compras, quitar la cantidad escrita,
qué pasa al cambiar de dispositivo, arte definitivo y precios) está en
[diamantes-y-pagos.md](diamantes-y-pagos.md), sección "Pendiente".

## 5. Mejoras de las habilidades de nivel 6

Las mejoras se aprenden gastando plumas: una pluma de N estrellas enseña las de las
habilidades de nivel N (ver [reglas-de-combate.md](reglas-de-combate.md), sección 1). Como no hay
plumas de 6 estrellas, las de las **especiales** (activa 6) no se pueden aprender así: se
desbloquearán por **otro proceso**, aún sin definir. Mientras, en la partida normal su árbol se
puede leer pero no aprender (en el modo de pruebas se asignan igual, gratis).

## 6. Lo que falta del señuelo incremental

Hecho y descrito en [reglas-de-cuidado.md](reglas-de-cuidado.md) («El señuelo»). Falta, de la
[propuesta](propuesta-senuelos.md): el señuelo de **goma** (devuelve los proyectiles), los **hitos**
de las oleadas 10, 20 y 30 (un cofre una vez por mascota), el reto diario **como tarea de la rutina
diaria** y enseñar la mejor oleada en la ficha de la mascota (tocan otras partes del juego).
