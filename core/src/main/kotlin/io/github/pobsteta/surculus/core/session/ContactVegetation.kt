/*
 * Surculus — suivi des travaux de plantation en forêt.
 * Copyright (C) 2026 Pascal Obstétar
 *
 * Ce fichier est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon
 * les termes de la licence publique générale GNU (GPL), version 3 ou ultérieure (voir LICENSE).
 */
package io.github.pobsteta.surculus.core.session

/**
 * Le contact de chaque plant vivant avec la végétation concurrente (mission 338, spec § 4.3 et § 5) et ses deux comptages,
 * `controles.nb_plants_vivants` et `controles.nb_plants_concurrences` (noms lus par sommieR 2026.11.2).
 */
object ContactVegetation {
    /** Codes d'état des plants vivants (`docs/referentiels/etats-plants.yaml`) : les seuls dont le contact se note. */
    fun notable(etat: String?): Boolean = etat == "sain" || etat == "atteint"

    /** [nbNotes] plants vivants au contact noté (oui ou non), dont [nbAuContact] au contact. */
    data class Comptage(val nbNotes: Int, val nbAuContact: Int)

    /** Les comptages d'un contrôle ; `null` si rien n'est noté (colonnes vides, jamais 0). Un plant non noté (`null`) ne compte pas. */
    fun compter(contacts: List<Boolean?>): Comptage? {
        val notes = contacts.filterNotNull()
        return if (notes.isEmpty()) null else Comptage(notes.size, notes.count { it })
    }

    /**
     * Le niveau proposé, jamais imposé : faible sous 20 % au contact, moyenne de 20 % à moins de 50 %, forte à partir de 50 %.
     * Convention de sommieR (`sommier_niveau_concurrence()`, brief du 2026-11-18), dérivée du critère binaire par plant
     * (guide « Réussir la plantation forestière » 2014, p. 52), **à confirmer sur le terrain**.
     */
    fun niveauPropose(c: Comptage): String = when {
        c.nbAuContact * 5 < c.nbNotes -> "faible"
        c.nbAuContact * 2 < c.nbNotes -> "moyenne"
        else -> "forte"
    }
}
