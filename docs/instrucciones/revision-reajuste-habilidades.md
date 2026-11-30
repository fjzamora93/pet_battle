# Revisión: reajuste de las habilidades de combate y bonificaciones de aura

Fecha: 2026-11-29. Lo hizo otra sesión (`pet-battle-a1`) **encima de los cambios sin commitear
de la feat `combat`** de la sesión `pet-battle-92`, mientras estaba inactiva. Nada está
commiteado. Este documento explica qué se cambió, por qué y qué conviene revisar.

Las reglas definitivas (lo que hace el código) están en `docs/reglas-de-combate.md`, sección 0
(duelo) y "Habilidades por elemento"; aquí solo se resume para revisar.

---

## 1. Lo que pidió el usuario

**Efecto de cada elemento** (todas las habilidades de ese elemento, cualquier columna):
1. Tierra: normales, sin propiedades especiales.
2. Agua: golpear ralentiza al enemigo temporalmente.
3. Fuego: daño adicional a lo largo del tiempo, acumulable.
4. Aire: si uno de sus ataques choca contra otro ataque, destruye también el otro.

**Columna 3 (defensivas, las que rodean al pájaro)**, además de lo anterior:
1. Tierra: tras golpear, reduce permanentemente (en ese combate) el daño recibido.
2. Agua: tras golpear, se cura; más cuanto más haya golpeado en el combate.
3. Fuego: cada acierto alarga un poco la duración de la quemadura.
4. Aire: cada golpe sube permanentemente (en ese combate) la velocidad de ataque y de movimiento.

La bonificación debe ser **sutil**, porque afecta al resto de habilidades del pájaro. Y los
**stats deben verse durante el combate**.

---

## 2. Lo que se implementó

### Efectos de elemento (`DuelGame.hit`)
| Elemento | Antes | Ahora |
|---|---|---|
| Tierra | Golpe normal | Igual |
| Agua | Golpe + mitad de velocidad 2 s | Igual |
| Fuego | **Sin daño al golpear**; 1,2 × daño en 3 s; una quemadura nueva **sustituía** a la anterior | Golpe normal **+** quemadura de 0,5 × daño en 3 s; **se acumulan** (`DuelFlyer.burns`, lista de `DuelBurn`) |
| Aire | Golpe + empujón de 90 unidades | Golpe normal; sus ataques **rompen** los ataques enemigos con los que chocan (y se rompen ellos) |

Detalles del aire (`DuelGame.breakShots`, llamado en cada `update` tras mover los proyectiles):
- Dos proyectiles de bandos distintos, al menos uno de aire, con los centros a menos de
  `SHOT_COLLISION_FRACTION` (0,6) × lado del proyectil → desaparecen los dos y se dibuja un impacto.
- **Interpretación propia:** un **aura de aire lista** (sin recarga) deshace el primer proyectil
  enemigo que entra en su radio y recarga, como si hubiera golpeado. No cuenta como golpe (no
  da bonificación).
- **Interpretación propia:** un **área de aire**, al caer, deshace los proyectiles enemigos que
  haya dentro del círculo.
- Dos ataques que no son de aire siguen cruzándose sin tocarse.

### Bonificaciones de aura (columna 3)
- `DuelFlyer.auraHits: MutableMap<PetElement, Int>` cuenta los golpes de aura dados, por
  elemento del aura (`skill.element ?: fighter.element`). Se incrementa en `DuelGame.auraHit`.
- De ahí salen propiedades derivadas en `DuelFlyer`: `guard`, `burnBonusSeconds`, `haste` y
  `nextHeal`. Valen para **todas** las habilidades del pájaro (también si cambia de habilidad).
- Valores en `DuelBalance` (sección "Defensivas"):

| Aura | Por golpe | Tope | Dónde se aplica |
|---|---|---|---|
| Tierra (Petrificación) | −4 % de daño recibido | 40 % | `DuelGame.guarded()`: en `hit` y en cada tick de quemadura |
| Agua (Curación) | Cura 1 × nº de golpes de aura de agua (incluido el actual: 1, 2, 3...) | 8 por golpe; la vida no pasa de `MAX_HEALTH` | `auraHit` (número verde `DuelEffect.Kind.HealText`) |
| Fuego (Antorcha) | +0,25 s a sus quemaduras (mismo daño por segundo: más daño total) | +2,5 s | Al crear la `DuelBurn` en `hit` |
| Aire (Céfiro) | +4 % de velocidad de ataque y de vuelo | +40 % | `interval()` (recarga ÷ (1 + haste)) y `fly()` (velocidad × (1 + haste)) |

**Interpretación propia (tierra):** "cuanto más es golpeado, más resistente se vuelve" se ha
leído como: **quien lleva el aura** gana resistencia por cada golpe que **da** con ella (igual
que las otras tres, que benefician a quien golpea). Si el usuario quería que la resistencia
creciera al **recibir** golpes, hay que cambiarlo.

**Notas:**
- La velocidad de vuelo con prisa puede pasar de `MAX_SPEED` (la prisa se aplica al moverse,
  no a la velocidad guardada, que sigue acotada en los rebotes). Es intencionado.
- La quemadura se crea sin restar coraza; la coraza de tierra del objetivo se resta en cada tick.
- El rival también gana bonificaciones si su habilidad al azar es una defensiva.

### Stats visibles (`DuelHud.FighterCard`)
- Firma nueva: `FighterCard(flyer: DuelFlyer, hitDamage: Double, isPlayer)` (antes recibía
  `fighter`, `skill` y `health` por separado). `CombatScreen` le pasa `game.hitDamage(...)`.
- Muestra: daño por golpe, ataques por segundo (`DuelFlyer.attacksPerSecond`, con la prisa) y
  confianza, con iconos (`GameIcon.Damage`, `Speed`, `Confidence`). Debajo, en dorado, las
  bonificaciones ganadas ("Coraza −12% daño", "Cura +3", "Quemadura +0,5 s", "Prisa +8%").
- La ficha pasa de 230 a 240 dp de ancho.
- El widget `StatValue` (icono + valor) era privado en `DefenseHud`; como ahora lo usan dos
  pantallas, se movió a `design_system/components/StatValue.kt` (regla de CLAUDE.md).

### Textos del catálogo (`PetSkillsCatalog`)
Nuevas descripciones de Llamarada, Ráfaga, Antorcha, Curación, Céfiro y Petrificación. Las de
las defensivas ya no prometen lo que no hacen (p. ej. Curación ya no dice "mejora todas sus
necesidades"; Petrificación ya no dice "paraliza").

### Entidades de efecto (`SkillEffectEntity`)
- `KnockbackEffect` **se eliminó**; lo sustituye `data object ShotBreakerEffect`.
- `BurnEffect` cambia de significado: ahora es golpe normal + quemadura extra.
  `fireBurn` pasa de `BurnEffect(1.2, 3.0)` a `BurnEffect(0.5, 3.0)`.

### Modo defensa (sin botón, pero sigue en el código)
Solo se adaptó para que compile y sea coherente con las entidades compartidas:
- `CombatRules`: fuego = golpe + quemadura; aire (`ShotBreakerEffect`) = golpe normal (los
  enemigos no disparan). `HitOutcome` ya no tiene `knockback`.
- `DefenseGame.Enemy.takeHit`: ya no retrocede al enemigo; con aire solo se ve la ráfaga (`gust`).

---

## 3. Ficheros tocados

| Fichero | Cambio |
|---|---|
| `shared_features/pet_skills/domain/entities/SkillEffectEntity.kt` | `ShotBreakerEffect` en lugar de `KnockbackEffect`; doc de `BurnEffect` |
| `shared_features/pet_skills/domain/PetSkillsCatalog.kt` | Efectos y descripciones (sección 2) |
| `features/combat/domain/DuelBalance.kt` | Constantes `EARTH_GUARD_*`, `WATER_HEAL_*`, `FIRE_BURN_SECONDS_*`, `AIR_HASTE_*`, `SHOT_COLLISION_FRACTION`; quitado `KNOCKBACK_SCALE` |
| `features/combat/presentation/game/DuelGame.kt` | `DuelBurn`, `auraHits` y derivadas, `breakShots`, `guarded`, nuevo `hit` (sin `dirX`/`dirY`), `HealText` |
| `features/combat/presentation/game/DuelRenderer.kt` | Dibuja `HealText` en verde |
| `features/combat/presentation/widgets/DuelHud.kt` | `FighterCard` con stats y bonificaciones |
| `features/combat/presentation/CombatScreen.kt` | Llamadas a la nueva `FighterCard` |
| `design_system/components/StatValue.kt` | Nuevo (movido de `DefenseHud`) |
| `features/defense/presentation/widgets/DefenseHud.kt` | Usa el `StatValue` compartido |
| `features/defense/domain/CombatRules.kt`, `features/defense/presentation/game/DefenseGame.kt` | Adaptación (sección 2) |
| `commonTest/.../combat/DuelGameTest.kt` | 8 tests nuevos (abajo) |
| `commonTest/.../defense/DefenseDomainTest.kt`, `commonTest/.../GameStateAndSkillsTest.kt` | Valores nuevos de fuego y aire |
| `desktopTest/.../DuelVisualTest.kt` | Dibuja también las dos `FighterCard`, con bonificaciones de ejemplo |
| `docs/reglas-de-combate.md`, `docs/habilidades.md`, `docs/reglas-pendientes.md` | Reglas al día |

Tests nuevos en `DuelGameTest`: `fireHitsDealTheNormalDamageAndStackBurns`,
`airAttacksDestroyTheEnemyAttacksTheyCollideWith`, `anAirAuraBreaksTheAttacksThatReachIt`,
`earthAuraHitsMakeTheBirdTakeLessDamage`, `waterAuraHitsHealMoreTheMoreHitsTheBirdHasLanded`,
`fireAuraHitsMakeAllItsBurnsLastLonger`, `airAuraHitsSpeedUpAttacksAndFlight`. El helper
`auraHits(...)` da al rival vida de sobra (cada golpe de aura quita 36 y el rival moriría al 3.º).

Estado: `./gradlew :composeApp:desktopTest` pasa entero (109 tests). Captura del HUD en
`composeApp/build/visual/duel-aura-area.png` (la genera `DuelVisualTest`).

---

## 4. Qué revisar / pendiente

1. **Las tres interpretaciones propias** (aura de tierra; aura y área de aire contra
   proyectiles): confirmar con el usuario.
2. **Equilibrio:** las cifras de duración y % de victorias de `reglas-de-combate.md` (sección 0)
   se midieron **antes** de este cambio y están marcadas como pendientes. El fuego ahora hace
   1,5 × el daño de un golpe en total (antes 1,2 ×) y es el elemento más fuerte en daño puro;
   conviene volver a simular (había un `TmpDurationTest` de la otra sesión para esto).
3. **Valores de las bonificaciones:** elegidos a ojo para que sean sutiles; ajustables en
   `DuelBalance`.
4. **HUD en pantallas estrechas:** la línea de bonificaciones se corta con "…" si no cabe (con
   varias a la vez, en móvil). No se ha probado en Android.
5. **Contexto previo de la misma sesión** que puede afectar al combate: las especies se
   redujeron a arrendajo, cuervo, urraca, abejaruco, paloma blanca y cernícalo (más el polluelo),
   cada una con su hoja de sprites (`PetSpecies.sheet`). El arrendajo pasó a elemento **agua** y
   el abejaruco come néctar. `DuelSetup.opponentSpecies` (= `PetSpecies.adults`) ahora tiene 6
   especies, todas con hoja propia.
