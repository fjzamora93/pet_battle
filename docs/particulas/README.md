# Partículas de las habilidades

Generado por `tools/skill_sprites/exportar_particulas.py` (no editar a mano: se borra y rehace).
Cada habilidad tiene **una hoja** (`skill_<id>.png`) con 6 frames por fila y las mismas 8 filas:

| Fila | Qué lleva |
|---|---|
| 0 | Proyectil (el anillo de las pasivas 2, la carga de un área), en bucle |
| 1 | Impacto, una vez |
| 2 | Estado que pone sobre el golpeado (ardiendo, enfriado, marcado, sangrando), en bucle |
| 3 | Estela, o el tramo que se repite a lo largo de un haz o un camino, en bucle |
| 4 | Especial: luz cargada, rebote, la zona que deja en el suelo..., en bucle |
| 5 | Canalización: lo que se ve antes de lanzarla, en bucle |
| 6 | Estallido (la quemadura que se colapsa, el frío de la Nevada), una vez |
| 7 | Segundo estado (congelado, petrificado, hechizado, crítico guardado), en bucle |

Las filas que no usa son transparentes. En el duelo todo sale de la hoja; por código solo se
dibujan los avisos de juego (aros de alcance, la mira de Marcar...).

## 1 - Pasiva 1 (al chocar)

| Elemento | Habilidad | Filas | Hoja | Icono |
|---|---|---|---|---|
| Fuego | [Brasas](1%20-%20Pasiva%201%20(al%20chocar)/1%20Fuego%20-%20Brasas/LEEME.md) | 2, 6 | ![](1%20-%20Pasiva%201%20(al%20chocar)/1%20Fuego%20-%20Brasas/particula.png) | ![](1%20-%20Pasiva%201%20(al%20chocar)/1%20Fuego%20-%20Brasas/icono.png) |
| Aire | [Viento a favor](1%20-%20Pasiva%201%20(al%20chocar)/2%20Aire%20-%20Viento%20a%20favor/LEEME.md) | — | ![](1%20-%20Pasiva%201%20(al%20chocar)/2%20Aire%20-%20Viento%20a%20favor/particula.png) | ![](1%20-%20Pasiva%201%20(al%20chocar)/2%20Aire%20-%20Viento%20a%20favor/icono.png) |
| Agua | [Enfriar](1%20-%20Pasiva%201%20(al%20chocar)/3%20Agua%20-%20Enfriar/LEEME.md) | 2 | ![](1%20-%20Pasiva%201%20(al%20chocar)/3%20Agua%20-%20Enfriar/particula.png) | ![](1%20-%20Pasiva%201%20(al%20chocar)/3%20Agua%20-%20Enfriar/icono.png) |
| Tierra | [Piel de piedra](1%20-%20Pasiva%201%20(al%20chocar)/4%20Tierra%20-%20Piel%20de%20piedra/LEEME.md) | — | ![](1%20-%20Pasiva%201%20(al%20chocar)/4%20Tierra%20-%20Piel%20de%20piedra/particula.png) | ![](1%20-%20Pasiva%201%20(al%20chocar)/4%20Tierra%20-%20Piel%20de%20piedra/icono.png) |
| Electricidad | [Descarga](1%20-%20Pasiva%201%20(al%20chocar)/5%20Electricidad%20-%20Descarga/LEEME.md) | — | ![](1%20-%20Pasiva%201%20(al%20chocar)/5%20Electricidad%20-%20Descarga/particula.png) | ![](1%20-%20Pasiva%201%20(al%20chocar)/5%20Electricidad%20-%20Descarga/icono.png) |
| Luz | [Fulgor](1%20-%20Pasiva%201%20(al%20chocar)/6%20Luz%20-%20Fulgor/LEEME.md) | — | ![](1%20-%20Pasiva%201%20(al%20chocar)/6%20Luz%20-%20Fulgor/particula.png) | ![](1%20-%20Pasiva%201%20(al%20chocar)/6%20Luz%20-%20Fulgor/icono.png) |
| Oscuridad | [Penumbra](1%20-%20Pasiva%201%20(al%20chocar)/7%20Oscuridad%20-%20Penumbra/LEEME.md) | 2, 4 | ![](1%20-%20Pasiva%201%20(al%20chocar)/7%20Oscuridad%20-%20Penumbra/particula.png) | ![](1%20-%20Pasiva%201%20(al%20chocar)/7%20Oscuridad%20-%20Penumbra/icono.png) |
| Sangre | [Espinas](1%20-%20Pasiva%201%20(al%20chocar)/8%20Sangre%20-%20Espinas/LEEME.md) | 2 | ![](1%20-%20Pasiva%201%20(al%20chocar)/8%20Sangre%20-%20Espinas/particula.png) | ![](1%20-%20Pasiva%201%20(al%20chocar)/8%20Sangre%20-%20Espinas/icono.png) |

## 2 - Pasiva 2 (anillo)

| Elemento | Habilidad | Filas | Hoja | Icono |
|---|---|---|---|---|
| Fuego | [Antorcha](2%20-%20Pasiva%202%20(anillo)/1%20Fuego%20-%20Antorcha/LEEME.md) | 0, 1, 2, 6 | ![](2%20-%20Pasiva%202%20(anillo)/1%20Fuego%20-%20Antorcha/particula.png) | ![](2%20-%20Pasiva%202%20(anillo)/1%20Fuego%20-%20Antorcha/icono.png) |
| Aire | [Céfiro](2%20-%20Pasiva%202%20(anillo)/2%20Aire%20-%20Céfiro/LEEME.md) | 0, 1 | ![](2%20-%20Pasiva%202%20(anillo)/2%20Aire%20-%20Céfiro/particula.png) | ![](2%20-%20Pasiva%202%20(anillo)/2%20Aire%20-%20Céfiro/icono.png) |
| Agua | [Círculo polar](2%20-%20Pasiva%202%20(anillo)/3%20Agua%20-%20Círculo%20polar/LEEME.md) | 0, 1, 2, 7 | ![](2%20-%20Pasiva%202%20(anillo)/3%20Agua%20-%20Círculo%20polar/particula.png) | ![](2%20-%20Pasiva%202%20(anillo)/3%20Agua%20-%20Círculo%20polar/icono.png) |
| Tierra | [Geomancia](2%20-%20Pasiva%202%20(anillo)/4%20Tierra%20-%20Geomancia/LEEME.md) | 0, 1 | ![](2%20-%20Pasiva%202%20(anillo)/4%20Tierra%20-%20Geomancia/particula.png) | ![](2%20-%20Pasiva%202%20(anillo)/4%20Tierra%20-%20Geomancia/icono.png) |
| Electricidad | [Electricidad estática](2%20-%20Pasiva%202%20(anillo)/5%20Electricidad%20-%20Electricidad%20estática/LEEME.md) | 0, 1, 4 | ![](2%20-%20Pasiva%202%20(anillo)/5%20Electricidad%20-%20Electricidad%20estática/particula.png) | ![](2%20-%20Pasiva%202%20(anillo)/5%20Electricidad%20-%20Electricidad%20estática/icono.png) |
| Luz | [Aura sagrada](2%20-%20Pasiva%202%20(anillo)/6%20Luz%20-%20Aura%20sagrada/LEEME.md) | 0, 1 | ![](2%20-%20Pasiva%202%20(anillo)/6%20Luz%20-%20Aura%20sagrada/particula.png) | ![](2%20-%20Pasiva%202%20(anillo)/6%20Luz%20-%20Aura%20sagrada/icono.png) |
| Oscuridad | [Velo](2%20-%20Pasiva%202%20(anillo)/7%20Oscuridad%20-%20Velo/LEEME.md) | 0, 1, 2, 4 | ![](2%20-%20Pasiva%202%20(anillo)/7%20Oscuridad%20-%20Velo/particula.png) | ![](2%20-%20Pasiva%202%20(anillo)/7%20Oscuridad%20-%20Velo/icono.png) |
| Sangre | [Amarre](2%20-%20Pasiva%202%20(anillo)/8%20Sangre%20-%20Amarre/LEEME.md) | 0, 1, 2 | ![](2%20-%20Pasiva%202%20(anillo)/8%20Sangre%20-%20Amarre/particula.png) | ![](2%20-%20Pasiva%202%20(anillo)/8%20Sangre%20-%20Amarre/icono.png) |

## 3 - Activa 1 (básica)

| Elemento | Habilidad | Filas | Hoja | Icono |
|---|---|---|---|---|
| Fuego | [Bola de fuego](3%20-%20Activa%201%20(básica)/1%20Fuego%20-%20Bola%20de%20fuego/LEEME.md) | 0, 1, 2, 6 | ![](3%20-%20Activa%201%20(básica)/1%20Fuego%20-%20Bola%20de%20fuego/particula.png) | ![](3%20-%20Activa%201%20(básica)/1%20Fuego%20-%20Bola%20de%20fuego/icono.png) |
| Aire | [Ráfaga](3%20-%20Activa%201%20(básica)/2%20Aire%20-%20Ráfaga/LEEME.md) | 0, 1 | ![](3%20-%20Activa%201%20(básica)/2%20Aire%20-%20Ráfaga/particula.png) | ![](3%20-%20Activa%201%20(básica)/2%20Aire%20-%20Ráfaga/icono.png) |
| Agua | [Disparo de agua](3%20-%20Activa%201%20(básica)/3%20Agua%20-%20Disparo%20de%20agua/LEEME.md) | 0, 1, 2 | ![](3%20-%20Activa%201%20(básica)/3%20Agua%20-%20Disparo%20de%20agua/particula.png) | ![](3%20-%20Activa%201%20(básica)/3%20Agua%20-%20Disparo%20de%20agua/icono.png) |
| Tierra | [Enraizar](3%20-%20Activa%201%20(básica)/4%20Tierra%20-%20Enraizar/LEEME.md) | 0, 1 | ![](3%20-%20Activa%201%20(básica)/4%20Tierra%20-%20Enraizar/particula.png) | ![](3%20-%20Activa%201%20(básica)/4%20Tierra%20-%20Enraizar/icono.png) |
| Electricidad | [Rayo](3%20-%20Activa%201%20(básica)/5%20Electricidad%20-%20Rayo/LEEME.md) | 0, 1 | ![](3%20-%20Activa%201%20(básica)/5%20Electricidad%20-%20Rayo/particula.png) | ![](3%20-%20Activa%201%20(básica)/5%20Electricidad%20-%20Rayo/icono.png) |
| Luz | [Resplandor](3%20-%20Activa%201%20(básica)/6%20Luz%20-%20Resplandor/LEEME.md) | 0, 1, 4 | ![](3%20-%20Activa%201%20(básica)/6%20Luz%20-%20Resplandor/particula.png) | ![](3%20-%20Activa%201%20(básica)/6%20Luz%20-%20Resplandor/icono.png) |
| Oscuridad | [Sombra](3%20-%20Activa%201%20(básica)/7%20Oscuridad%20-%20Sombra/LEEME.md) | 0, 1, 2, 4 | ![](3%20-%20Activa%201%20(básica)/7%20Oscuridad%20-%20Sombra/particula.png) | ![](3%20-%20Activa%201%20(básica)/7%20Oscuridad%20-%20Sombra/icono.png) |
| Sangre | [Sangría](3%20-%20Activa%201%20(básica)/8%20Sangre%20-%20Sangría/LEEME.md) | 0, 1, 2 | ![](3%20-%20Activa%201%20(básica)/8%20Sangre%20-%20Sangría/particula.png) | ![](3%20-%20Activa%201%20(básica)/8%20Sangre%20-%20Sangría/icono.png) |

## 4 - Activa 2 (corto alcance)

| Elemento | Habilidad | Filas | Hoja | Icono |
|---|---|---|---|---|
| Fuego | [Lenguas de fuego](4%20-%20Activa%202%20(corto%20alcance)/1%20Fuego%20-%20Lenguas%20de%20fuego/LEEME.md) | 0, 1, 2, 3, 6 | ![](4%20-%20Activa%202%20(corto%20alcance)/1%20Fuego%20-%20Lenguas%20de%20fuego/particula.png) | ![](4%20-%20Activa%202%20(corto%20alcance)/1%20Fuego%20-%20Lenguas%20de%20fuego/icono.png) |
| Aire | [Ventisca](4%20-%20Activa%202%20(corto%20alcance)/2%20Aire%20-%20Ventisca/LEEME.md) | 0, 1 | ![](4%20-%20Activa%202%20(corto%20alcance)/2%20Aire%20-%20Ventisca/particula.png) | ![](4%20-%20Activa%202%20(corto%20alcance)/2%20Aire%20-%20Ventisca/icono.png) |
| Agua | [Marea](4%20-%20Activa%202%20(corto%20alcance)/3%20Agua%20-%20Marea/LEEME.md) | 0, 1, 2, 3 | ![](4%20-%20Activa%202%20(corto%20alcance)/3%20Agua%20-%20Marea/particula.png) | ![](4%20-%20Activa%202%20(corto%20alcance)/3%20Agua%20-%20Marea/icono.png) |
| Tierra | [Roca](4%20-%20Activa%202%20(corto%20alcance)/4%20Tierra%20-%20Roca/LEEME.md) | 0, 1 | ![](4%20-%20Activa%202%20(corto%20alcance)/4%20Tierra%20-%20Roca/particula.png) | ![](4%20-%20Activa%202%20(corto%20alcance)/4%20Tierra%20-%20Roca/icono.png) |
| Electricidad | [Chispazo](4%20-%20Activa%202%20(corto%20alcance)/5%20Electricidad%20-%20Chispazo/LEEME.md) | 0, 1 | ![](4%20-%20Activa%202%20(corto%20alcance)/5%20Electricidad%20-%20Chispazo/particula.png) | ![](4%20-%20Activa%202%20(corto%20alcance)/5%20Electricidad%20-%20Chispazo/icono.png) |
| Luz | [Destello](4%20-%20Activa%202%20(corto%20alcance)/6%20Luz%20-%20Destello/LEEME.md) | 0, 1, 4, 5 | ![](4%20-%20Activa%202%20(corto%20alcance)/6%20Luz%20-%20Destello/particula.png) | ![](4%20-%20Activa%202%20(corto%20alcance)/6%20Luz%20-%20Destello/icono.png) |
| Oscuridad | [Orbe oscuro](4%20-%20Activa%202%20(corto%20alcance)/7%20Oscuridad%20-%20Orbe%20oscuro/LEEME.md) | 0, 1, 2, 4 | ![](4%20-%20Activa%202%20(corto%20alcance)/7%20Oscuridad%20-%20Orbe%20oscuro/particula.png) | ![](4%20-%20Activa%202%20(corto%20alcance)/7%20Oscuridad%20-%20Orbe%20oscuro/icono.png) |
| Sangre | [Colmillo](4%20-%20Activa%202%20(corto%20alcance)/8%20Sangre%20-%20Colmillo/LEEME.md) | 0, 1, 2 | ![](4%20-%20Activa%202%20(corto%20alcance)/8%20Sangre%20-%20Colmillo/particula.png) | ![](4%20-%20Activa%202%20(corto%20alcance)/8%20Sangre%20-%20Colmillo/icono.png) |

## 5 - Activa 3 (largo alcance)

| Elemento | Habilidad | Filas | Hoja | Icono |
|---|---|---|---|---|
| Fuego | [Láser de calor](5%20-%20Activa%203%20(largo%20alcance)/1%20Fuego%20-%20Láser%20de%20calor/LEEME.md) | 0, 1, 2, 3, 4, 6 | ![](5%20-%20Activa%203%20(largo%20alcance)/1%20Fuego%20-%20Láser%20de%20calor/particula.png) | ![](5%20-%20Activa%203%20(largo%20alcance)/1%20Fuego%20-%20Láser%20de%20calor/icono.png) |
| Aire | [Vendaval](5%20-%20Activa%203%20(largo%20alcance)/2%20Aire%20-%20Vendaval/LEEME.md) | 0, 1 | ![](5%20-%20Activa%203%20(largo%20alcance)/2%20Aire%20-%20Vendaval/particula.png) | ![](5%20-%20Activa%203%20(largo%20alcance)/2%20Aire%20-%20Vendaval/icono.png) |
| Agua | [Aguja de hielo](5%20-%20Activa%203%20(largo%20alcance)/3%20Agua%20-%20Aguja%20de%20hielo/LEEME.md) | 0, 1, 2 | ![](5%20-%20Activa%203%20(largo%20alcance)/3%20Agua%20-%20Aguja%20de%20hielo/particula.png) | ![](5%20-%20Activa%203%20(largo%20alcance)/3%20Agua%20-%20Aguja%20de%20hielo/icono.png) |
| Tierra | [Arenal](5%20-%20Activa%203%20(largo%20alcance)/4%20Tierra%20-%20Arenal/LEEME.md) | 0, 1 | ![](5%20-%20Activa%203%20(largo%20alcance)/4%20Tierra%20-%20Arenal/particula.png) | ![](5%20-%20Activa%203%20(largo%20alcance)/4%20Tierra%20-%20Arenal/icono.png) |
| Electricidad | [Megalochispa](5%20-%20Activa%203%20(largo%20alcance)/5%20Electricidad%20-%20Megalochispa/LEEME.md) | 0, 1, 4 | ![](5%20-%20Activa%203%20(largo%20alcance)/5%20Electricidad%20-%20Megalochispa/particula.png) | ![](5%20-%20Activa%203%20(largo%20alcance)/5%20Electricidad%20-%20Megalochispa/icono.png) |
| Luz | [Lanza de luz](5%20-%20Activa%203%20(largo%20alcance)/6%20Luz%20-%20Lanza%20de%20luz/LEEME.md) | 0, 1, 3, 4, 5 | ![](5%20-%20Activa%203%20(largo%20alcance)/6%20Luz%20-%20Lanza%20de%20luz/particula.png) | ![](5%20-%20Activa%203%20(largo%20alcance)/6%20Luz%20-%20Lanza%20de%20luz/icono.png) |
| Oscuridad | [Pesadilla](5%20-%20Activa%203%20(largo%20alcance)/7%20Oscuridad%20-%20Pesadilla/LEEME.md) | 0, 1, 2, 4, 7 | ![](5%20-%20Activa%203%20(largo%20alcance)/7%20Oscuridad%20-%20Pesadilla/particula.png) | ![](5%20-%20Activa%203%20(largo%20alcance)/7%20Oscuridad%20-%20Pesadilla/icono.png) |
| Sangre | [Encanto carmesí](5%20-%20Activa%203%20(largo%20alcance)/8%20Sangre%20-%20Encanto%20carmesí/LEEME.md) | 0, 1, 2, 3, 7 | ![](5%20-%20Activa%203%20(largo%20alcance)/8%20Sangre%20-%20Encanto%20carmesí/particula.png) | ![](5%20-%20Activa%203%20(largo%20alcance)/8%20Sangre%20-%20Encanto%20carmesí/icono.png) |

## 6 - Activa 4 (cono)

| Elemento | Habilidad | Filas | Hoja | Icono |
|---|---|---|---|---|
| Fuego | [Deflagración](6%20-%20Activa%204%20(cono)/1%20Fuego%20-%20Deflagración/LEEME.md) | 0, 1, 2, 3, 6 | ![](6%20-%20Activa%204%20(cono)/1%20Fuego%20-%20Deflagración/particula.png) | ![](6%20-%20Activa%204%20(cono)/1%20Fuego%20-%20Deflagración/icono.png) |
| Aire | [Corriente infinita](6%20-%20Activa%204%20(cono)/2%20Aire%20-%20Corriente%20infinita/LEEME.md) | 0, 1, 3, 4 | ![](6%20-%20Activa%204%20(cono)/2%20Aire%20-%20Corriente%20infinita/particula.png) | ![](6%20-%20Activa%204%20(cono)/2%20Aire%20-%20Corriente%20infinita/icono.png) |
| Agua | [Nevada](6%20-%20Activa%204%20(cono)/3%20Agua%20-%20Nevada/LEEME.md) | 0, 1, 2, 3, 4, 6, 7 | ![](6%20-%20Activa%204%20(cono)/3%20Agua%20-%20Nevada/particula.png) | ![](6%20-%20Activa%204%20(cono)/3%20Agua%20-%20Nevada/icono.png) |
| Tierra | [Perdigonada](6%20-%20Activa%204%20(cono)/4%20Tierra%20-%20Perdigonada/LEEME.md) | 0, 1, 3 | ![](6%20-%20Activa%204%20(cono)/4%20Tierra%20-%20Perdigonada/particula.png) | ![](6%20-%20Activa%204%20(cono)/4%20Tierra%20-%20Perdigonada/icono.png) |
| Electricidad | [Tormenta en abanico](6%20-%20Activa%204%20(cono)/5%20Electricidad%20-%20Tormenta%20en%20abanico/LEEME.md) | 0, 1, 3 | ![](6%20-%20Activa%204%20(cono)/5%20Electricidad%20-%20Tormenta%20en%20abanico/particula.png) | ![](6%20-%20Activa%204%20(cono)/5%20Electricidad%20-%20Tormenta%20en%20abanico/icono.png) |
| Luz | [Estallido solar](6%20-%20Activa%204%20(cono)/6%20Luz%20-%20Estallido%20solar/LEEME.md) | 0, 1, 3, 5 | ![](6%20-%20Activa%204%20(cono)/6%20Luz%20-%20Estallido%20solar/particula.png) | ![](6%20-%20Activa%204%20(cono)/6%20Luz%20-%20Estallido%20solar/icono.png) |
| Oscuridad | [Zarcillos de oscuridad](6%20-%20Activa%204%20(cono)/7%20Oscuridad%20-%20Zarcillos%20de%20oscuridad/LEEME.md) | 0, 1, 2, 3, 4 | ![](6%20-%20Activa%204%20(cono)/7%20Oscuridad%20-%20Zarcillos%20de%20oscuridad/particula.png) | ![](6%20-%20Activa%204%20(cono)/7%20Oscuridad%20-%20Zarcillos%20de%20oscuridad/icono.png) |
| Sangre | [Fauces](6%20-%20Activa%204%20(cono)/8%20Sangre%20-%20Fauces/LEEME.md) | 0, 1, 2, 3, 5 | ![](6%20-%20Activa%204%20(cono)/8%20Sangre%20-%20Fauces/particula.png) | ![](6%20-%20Activa%204%20(cono)/8%20Sangre%20-%20Fauces/icono.png) |

## 7 - Activa 5 (área)

| Elemento | Habilidad | Filas | Hoja | Icono |
|---|---|---|---|---|
| Fuego | [Torre de fuego](7%20-%20Activa%205%20(área)/1%20Fuego%20-%20Torre%20de%20fuego/LEEME.md) | 0, 1, 2, 4, 5, 6 | ![](7%20-%20Activa%205%20(área)/1%20Fuego%20-%20Torre%20de%20fuego/particula.png) | ![](7%20-%20Activa%205%20(área)/1%20Fuego%20-%20Torre%20de%20fuego/icono.png) |
| Aire | [Mariposas](7%20-%20Activa%205%20(área)/2%20Aire%20-%20Mariposas/LEEME.md) | 0, 1 | ![](7%20-%20Activa%205%20(área)/2%20Aire%20-%20Mariposas/particula.png) | ![](7%20-%20Activa%205%20(área)/2%20Aire%20-%20Mariposas/icono.png) |
| Agua | [Anillo de hielo](7%20-%20Activa%205%20(área)/3%20Agua%20-%20Anillo%20de%20hielo/LEEME.md) | 0, 1, 2, 7 | ![](7%20-%20Activa%205%20(área)/3%20Agua%20-%20Anillo%20de%20hielo/particula.png) | ![](7%20-%20Activa%205%20(área)/3%20Agua%20-%20Anillo%20de%20hielo/icono.png) |
| Tierra | [Círculo de runas](7%20-%20Activa%205%20(área)/4%20Tierra%20-%20Círculo%20de%20runas/LEEME.md) | 0, 1, 7 | ![](7%20-%20Activa%205%20(área)/4%20Tierra%20-%20Círculo%20de%20runas/particula.png) | ![](7%20-%20Activa%205%20(área)/4%20Tierra%20-%20Círculo%20de%20runas/icono.png) |
| Electricidad | [Tormenta eléctrica](7%20-%20Activa%205%20(área)/5%20Electricidad%20-%20Tormenta%20eléctrica/LEEME.md) | 0, 1, 4, 5 | ![](7%20-%20Activa%205%20(área)/5%20Electricidad%20-%20Tormenta%20eléctrica/particula.png) | ![](7%20-%20Activa%205%20(área)/5%20Electricidad%20-%20Tormenta%20eléctrica/icono.png) |
| Luz | [Juicio](7%20-%20Activa%205%20(área)/6%20Luz%20-%20Juicio/LEEME.md) | 0, 1, 4 | ![](7%20-%20Activa%205%20(área)/6%20Luz%20-%20Juicio/particula.png) | ![](7%20-%20Activa%205%20(área)/6%20Luz%20-%20Juicio/icono.png) |
| Oscuridad | [Tinieblas](7%20-%20Activa%205%20(área)/7%20Oscuridad%20-%20Tinieblas/LEEME.md) | 0, 1, 2, 4 | ![](7%20-%20Activa%205%20(área)/7%20Oscuridad%20-%20Tinieblas/particula.png) | ![](7%20-%20Activa%205%20(área)/7%20Oscuridad%20-%20Tinieblas/icono.png) |
| Sangre | [Hemorragia](7%20-%20Activa%205%20(área)/8%20Sangre%20-%20Hemorragia/LEEME.md) | 0, 1, 2, 4 | ![](7%20-%20Activa%205%20(área)/8%20Sangre%20-%20Hemorragia/particula.png) | ![](7%20-%20Activa%205%20(área)/8%20Sangre%20-%20Hemorragia/icono.png) |

## 8 - Activa 6 (especial)

| Elemento | Habilidad | Filas | Hoja | Icono |
|---|---|---|---|---|
| Fuego | [Purgatorio](8%20-%20Activa%206%20(especial)/1%20Fuego%20-%20Purgatorio/LEEME.md) | 0, 1, 2, 6 | ![](8%20-%20Activa%206%20(especial)/1%20Fuego%20-%20Purgatorio/particula.png) | ![](8%20-%20Activa%206%20(especial)/1%20Fuego%20-%20Purgatorio/icono.png) |
| Aire | [Tornado](8%20-%20Activa%206%20(especial)/2%20Aire%20-%20Tornado/LEEME.md) | 0, 1 | ![](8%20-%20Activa%206%20(especial)/2%20Aire%20-%20Tornado/particula.png) | ![](8%20-%20Activa%206%20(especial)/2%20Aire%20-%20Tornado/icono.png) |
| Agua | [Toque helado](8%20-%20Activa%206%20(especial)/3%20Agua%20-%20Toque%20helado/LEEME.md) | 0, 1, 2 | ![](8%20-%20Activa%206%20(especial)/3%20Agua%20-%20Toque%20helado/particula.png) | ![](8%20-%20Activa%206%20(especial)/3%20Agua%20-%20Toque%20helado/icono.png) |
| Tierra | [Lluvia de meteoros](8%20-%20Activa%206%20(especial)/4%20Tierra%20-%20Lluvia%20de%20meteoros/LEEME.md) | 0, 1 | ![](8%20-%20Activa%206%20(especial)/4%20Tierra%20-%20Lluvia%20de%20meteoros/particula.png) | ![](8%20-%20Activa%206%20(especial)/4%20Tierra%20-%20Lluvia%20de%20meteoros/icono.png) |
| Electricidad | [Relámpago en cadena](8%20-%20Activa%206%20(especial)/5%20Electricidad%20-%20Relámpago%20en%20cadena/LEEME.md) | 0, 1, 3 | ![](8%20-%20Activa%206%20(especial)/5%20Electricidad%20-%20Relámpago%20en%20cadena/particula.png) | ![](8%20-%20Activa%206%20(especial)/5%20Electricidad%20-%20Relámpago%20en%20cadena/icono.png) |
| Luz | [Prisma](8%20-%20Activa%206%20(especial)/6%20Luz%20-%20Prisma/LEEME.md) | 0, 1 | ![](8%20-%20Activa%206%20(especial)/6%20Luz%20-%20Prisma/particula.png) | ![](8%20-%20Activa%206%20(especial)/6%20Luz%20-%20Prisma/icono.png) |
| Oscuridad | [Ejército espectral](8%20-%20Activa%206%20(especial)/7%20Oscuridad%20-%20Ejército%20espectral/LEEME.md) | 0, 1, 2, 4 | ![](8%20-%20Activa%206%20(especial)/7%20Oscuridad%20-%20Ejército%20espectral/particula.png) | ![](8%20-%20Activa%206%20(especial)/7%20Oscuridad%20-%20Ejército%20espectral/icono.png) |
| Sangre | [Vampirismo](8%20-%20Activa%206%20(especial)/8%20Sangre%20-%20Vampirismo/LEEME.md) | 0, 1, 2 | ![](8%20-%20Activa%206%20(especial)/8%20Sangre%20-%20Vampirismo/particula.png) | ![](8%20-%20Activa%206%20(especial)/8%20Sangre%20-%20Vampirismo/icono.png) |
