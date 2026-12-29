# Torre de fuego (Fuego, Activa 5 (área))

`fire_tower`

`particula.png`: su hoja, **hecha con Scenario** (`scenario_sheet.py`); lo de abajo es lo que dibuja la versión procedural de cada fila, que sirvió de referencia. Filas que usa:

- Fila 0, proyectil: Torre de fuego (carga): un anillo de calor con lenguas de fuego que lamen hacia dentro y ascuas que giran hacia el centro, donde el aire empieza a brillar.
- Fila 1, impacto: Torre de fuego (golpe): brota una columna de fuego que llena el círculo y sube hasta salirse por arriba, con un aro de llamas en la base, ascuas que suben y humo al apagarse.
- Fila 2, estado: Capa de quemado: llamitas sueltas por el cuerpo que prenden y se apagan a destiempo, con chispas que suben.
- Fila 4, especial: Torre de fuego, zona de su Réplica: suelo que arde con ondas de calor que suben y brasas.
- Fila 5, canalización: Torre de fuego antes de estallar (canalización): una columna de llamas estrecha que sube desde su base, a 0,72 (el juego la estira hasta su alto y apoya la base en el centro del área).
- Fila 6, estallido: Estallido en llamas (una quemadura que se colapsa, o la Antorcha al tocar un ataque): un fogonazo blanco, un resplandor que se abre, bocanadas de llama de amarillo a rojo, lenguas de fuego que brotan hacia fuera (sobre todo hacia arriba), humo que sube al final y brasas.

`icono.png`: el del libro de habilidades (no sale en el duelo).

Avisos dibujados por código (no son partículas): el aro de lo que alcanzará el área y su sombra, mientras cae.
