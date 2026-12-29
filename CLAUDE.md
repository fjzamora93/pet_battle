# Pet Battle

Kotlin Multiplatform + Compose Multiplatform (Android y escritorio JVM). Ver README.md
para comandos de compilación y reglas del juego.

## Convenciones

- **Todos los comentarios del código deben ir en español** (`//`, `/* */`, KDoc `/** */`,
  `#` en ficheros de configuración y `<!-- -->` en XML). Los identificadores (clases,
  funciones, variables) se mantienen en inglés.
- **Componentes compartidos**: todo componente de interfaz que use más de una pantalla va en
  `composeApp/src/commonMain/kotlin/com/petbattle/design_system/components/`. Lo que solo usa
  una pantalla se queda en `features/<pantalla>/presentation/widgets`; si pasa a usarlo otra,
  se mueve a `design_system/components`. Colores, estilo de texto e iconos: `design_system/GameUi.kt`.
- **Legibilidad** (reglas de contraste en el KDoc de `GameUi`): sobre madera, solo títulos y etiquetas
  con contorno (`OutlinedText`) o tinta (`GameUi.ink`); los textos de lectura van en una superficie
  oscura (`InsetPanel`) con `GameUi.bodyText`/`noteText`. Los diálogos, con `GameDialog` (y los de sí
  o no, `ConfirmDialog`); campos de texto, interruptores y opciones de elegir una, `GameTextField`, `GameSwitch` y `GameRadio`; elegir una carta de mejora, `CardPicker`. Nada de
  diálogos ni controles de Material.
- **Regla de oro, textos de depuración**: todo texto o botón que solo se vea en depuración (o que sea de pruebas) va con
  su propio estilo, distinto de todo lo demás: **rojo y en Courier New** (`GameUi.debugText`, `DebugText`,
  `WoodButton(debug = true)`), y solo se pinta con `LocalDebug.current`. Nunca con los estilos normales.
- **Textos para el jugador**: frases muy cortas, que digan lo que algo hace (no lo que no hace), sin repetir ni detallar de más.
- **Partículas**: cada habilidad tiene una sola hoja `skill_<id>.png` de 8 filas (proyectil, impacto,
  estado, estela, especial, canalización, estallido, segundo estado; `ParticleSheet`, `particles.SKILL_ROWS`).
  Ninguna partícula se dibuja por código; por código solo van los avisos de juego (aros, mira, barras).
  El estado se pinta con la hoja de la habilidad que lo puso, no la del elemento.
- **Ventanas**: todo se ve de un vistazo en horizontal (800×400 dp), sin desplazamiento vertical; las listas largas, en una fila horizontal.

## Documentación

- La carpeta `docs/` guarda la documentación del diseño del juego.
- **`docs/reglas-de-combate.md` y `docs/reglas-de-cuidado.md` deben mantenerse al día**:
  cada vez que se cambie una regla o un valor de balance hay que actualizar el documento que
  corresponda en el mismo cambio (y su fecha de "Última actualización"). Deben describir lo
  que hace el código, no lo planeado.
  - **Combate** (`reglas-de-combate.md`): partida, enemigos, stats de combate, habilidades,
    recompensas y progresión (XP y niveles).
  - **Cuidado** (`reglas-de-cuidado.md`): necesidades de la mascota, cría, rareza, tienda y
    biomas, y ciclo del día.
  - **Compartido**: cómo afectan los cuidados a los stats de combate (y cómo el combate
    desgasta las necesidades) va en **los dos** documentos, aunque quede duplicado.
- `docs/habilidades.md` es el catálogo de las habilidades de combate equipables (cuadrícula de
  elemento × alcance) y su diseño; si se añade, cambia o se implementa una, hay que actualizarlo.
- `docs/particulas/` tiene las partículas de las habilidades clasificadas por nivel, para revisarlas;
  la genera `tools/skill_sprites/exportar_particulas.py`. Tras cambiar una partícula
  (`generate_skills.py`) o la cuadrícula, hay que volver a lanzarlo.
- `docs/biomas.md` describe cómo se montan los biomas (cielo y terreno comunes, fondo de cada uno y
  elementos a elegir: arboleda, agua y forraje) y cómo se sacan sus imágenes; si cambia el formato, se
  rehace un bioma o se añade un elemento, hay que actualizarlo.
- `docs/simulaciones/README.md` explica cómo se simulan los duelos (`SkillMatchupSimulation`,
  `tools/simulations/`) y lleva el historial de ajustes de balance con sus resultados; al hacer un
  ajuste a partir de una simulación, añádelo ahí con sus números.
- `docs/diamantes-y-pagos.md` es el sistema de **pagos**: los diamantes (la moneda de pago), cómo se
  consiguen, en qué se gastan y a qué precio, la tienda, el pago simulado y lo pendiente. Si se cambia
  un precio, una forma de conseguirlos o de gastarlos, hay que actualizarlo (y, si toca a los cuidados
  o al combate, también el documento de reglas que corresponda).
- `docs/reglas-pendientes.md` recoge lo planeado pero aún no implementado. Al implementar
  algo de ahí, pásalo al documento de reglas que corresponda y quítalo de pendientes.
