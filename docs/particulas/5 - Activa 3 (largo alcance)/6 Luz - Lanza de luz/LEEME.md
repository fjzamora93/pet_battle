# Lanza de luz (Luz, Activa 3 (largo alcance))

`light_spear`

- `particula_propia.png`: su hoja (fila 0 proyectil o anillo, fila 1 impacto).
- `particula_elemento.png`: la del elemento (luz); su fila 2 es la capa de estado (—).
- `particula_luz_cargada.png`: la que rodea al proyectil cuando ha absorbido un ataque.
- `icono.png`: el del libro de habilidades (no sale en el duelo).
- Dibujado por código: Primero, durante 0,5 s, un láser fino dibujado por código (blanco cálido; arcoíris si ya absorbió algo) persigue al enemigo. Luego sale el rayo: la cabeza es su fila 0 y la estela arcoíris, que se diluye hacia atrás, se dibuja por código (drawAimLaser, drawBeam).
