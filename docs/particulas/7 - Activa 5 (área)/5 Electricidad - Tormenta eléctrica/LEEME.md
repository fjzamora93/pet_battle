# Tormenta eléctrica (Electricidad, Activa 5 (área))

`electric_storm`

`particula.png`: su hoja, **hecha con Scenario** (`scenario_sheet.py`); lo de abajo es lo que dibuja la versión procedural de cada fila, que sirvió de referencia. Filas que usa:

- Fila 0, proyectil: Tormenta eléctrica (carga): el aire se carga en anillo: una bruma tormentosa con arcos eléctricos que saltan por el borde (distintos en cada frame) y chispas que se acercan al centro.
- Fila 1, impacto: Tormenta eléctrica (golpe): caen tres rayos del cielo, uno tras otro, sobre el círculo; cada uno deja un fogonazo y descargas que corren por el suelo hasta el borde, con chispas.
- Fila 4, especial: Tormenta eléctrica, zona de su Réplica: suelo azul con chispas quebradas que saltan.
- Fila 5, canalización: Tormenta eléctrica antes de estallar (canalización): un rayo que cae de lo alto del frame hasta su punta, a 0,78, quebrado (el juego lo estira desde el cielo hasta el centro del área).

`icono.png`: el del libro de habilidades (no sale en el duelo).

Avisos dibujados por código (no son partículas): el aro de lo que alcanzará el área y su sombra, mientras cae.
