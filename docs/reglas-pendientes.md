# Reglas pendientes de definir

Ideas y sistemas **aún no implementados**. A diferencia de
[reglas-de-combate.md](reglas-de-combate.md) y [reglas-de-cuidado.md](reglas-de-cuidado.md),
que describen lo que hace el código, aquí se apunta lo planeado. Cuando algo se implemente,
se pasa al documento que corresponda y se quita de aquí.

Última actualización: 2026-12-21 (propuesta pendiente: equilibrar el coste de la comida con los ingresos). 2026-12-20 (quitado el modo defensa, y con él la rotación de mascotas en la reserva y las especiales en defensa).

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

## 4. Equilibrar el coste de la comida con los ingresos

Desde el 2026-12-21 la comida cuesta oro (de 1 a 4 según lo que sacia; ver
[reglas-de-cuidado.md](reglas-de-cuidado.md), sección 5) y la partida empieza con 30 de oro. Los
precios son **provisionales**: **hay que crear una propuesta** que equilibre lo que cuesta
alimentar a las mascotas con lo que se ingresa.

Datos de partida para la propuesta:
- **Gasto:** cada mascota pierde unos 163 de hambre al día (−8/h despierta, al 40 % de noche):
  de ~8 de oro al día (solo semillas) a ~19 (solo pescado), por mascota; hasta 5 mascotas.
- **Ingresos:** duelos (10 / 5, o 15 / 8 con el equipo bien cuidado), deseos cumplidos (+3),
  regalos de monedas (5 a 10, con vínculo), y lo que se gasta en huevos (10) y biomas (20).
- **El arranque:** el polluelo no puede luchar; con 30 de oro tiene que llegar a crecer
  (10 comidas). Red de seguridad ya hecha: sin ninguna adulta y sin oro, las comidas más baratas
  son gratis, y sin ninguna mascota el huevo es gratis.

Por definir: precios y saciedad de cada comida, si el antojo o el bioma cambian el precio, y si
la rutina diaria (cofre) debe dar oro para compensar.

