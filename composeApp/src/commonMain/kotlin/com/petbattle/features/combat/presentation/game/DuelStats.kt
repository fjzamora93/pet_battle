package com.petbattle.features.combat.presentation.game

/**
 * Lo que ha hecho un bando durante el combate (todas sus mascotas juntas), para el resumen del final.
 * El daño y la curación se miden por la vida que se pierde o se gana en cada paso del juego, así que
 * cuentan todo: golpes, quemaduras, sangrados, zonas de fuego...
 */
class DuelSideStats {
    /** Vida que le ha quitado al otro bando (sin contar lo que pasa de cero). */
    var damageDealt = 0.0
        internal set

    /** Vida que ha recuperado (robo de vida, curaciones). */
    var healed = 0.0
        internal set

    /** Ataques que ha lanzado (automáticos y manuales). */
    var attacks = 0
        internal set

    /** Golpes que ha acertado (un ataque puede dar varios: esquirlas, conos, rebotes...). */
    var hits = 0
        internal set

    /** Rivales que ha derribado. */
    var knockouts = 0
        internal set
}
