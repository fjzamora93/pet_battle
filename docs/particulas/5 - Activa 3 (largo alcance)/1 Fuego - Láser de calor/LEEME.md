# Láser de calor (Fuego, Activa 3 (largo alcance))

`fire_heat_laser`

`particula.png`: su hoja, **hecha con Scenario** (`scenario_sheet.py`); lo de abajo es lo que dibuja la versión procedural de cada fila, que sirvió de referencia. Filas que usa:

- Fila 0, proyectil: Láser de calor: la punta del haz (el juego dibuja el haz por detrás, ver DuelRenderer.drawHeatLaser), limpia y sin contorno: el haz (halo naranja, amarillo y núcleo blanco) llega por la izquierda, apagándose hacia el borde del frame para fundirse con el del juego, y acaba en un punto blanco con su resplandor.
- Fila 1, impacto: Láser de calor: impacto fulminante, sin contornos: un fogonazo blanco que ciega un instante, una onda de calor que se abre, chorros de llama que salen despedidos, brasas que saltan y caen y un humo que sube al final.
- Fila 2, estado: Capa de quemado: llamitas sueltas por el cuerpo que prenden y se apagan a destiempo, con chispas que suben.
- Fila 3, estela: Láser de calor, tramo del haz (estela): halo naranja difuminado, haz amarillo y núcleo blanco, que tiembla un poco.
- Fila 4, especial: Láser de calor, el suelo que arde donde choca con el borde: un resplandor naranja y llamas repartidas por el círculo (una en el centro y un anillo), cada una con su fase.
- Fila 6, estallido: Estallido en llamas (una quemadura que se colapsa, o la Antorcha al tocar un ataque): un fogonazo blanco, un resplandor que se abre, bocanadas de llama de amarillo a rojo, lenguas de fuego que brotan hacia fuera (sobre todo hacia arriba), humo que sube al final y brasas.

`icono.png`: el del libro de habilidades (no sale en el duelo).
