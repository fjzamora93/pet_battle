package com.petbattle.shared_features.pet_status.domain

/** Qué hizo la mascota con la comida que se le ofreció. */
enum class FeedResult {
    /** Era de su dieta y tenía hambre: le sacia. */
    eaten,

    /** Era de su dieta pero no tenía hambre: le sacia igual. */
    overate,

    /** Era su antojo (o un manjar, que cumple cualquiera): le sacia más. */
    craved,

    /** No es de su dieta: se la come a disgusto y no le sacia. */
    disliked,

    /** Era un polluelo, se la comió y con esa comida ha crecido a su especie adulta. */
    grew,
}
