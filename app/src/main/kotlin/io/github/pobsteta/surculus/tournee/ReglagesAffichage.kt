/*
 * Surculus — suivi des travaux de plantation en forêt.
 * Copyright (C) 2026 Pascal Obstétar
 *
 * Ce fichier est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon
 * les termes de la licence publique générale GNU (GPL), version 3 ou ultérieure (voir LICENSE).
 */
package io.github.pobsteta.surculus.tournee

import io.github.pobsteta.surculus.ui.theme.ChoixTheme

/** Dépôt du projet et liste complète des dépendances et licences (mission 045), sur la branche `main`. */
const val URL_GITHUB = "https://github.com/pobsteta/surculus"
const val URL_LICENCES = "https://github.com/pobsteta/surculus/blob/main/docs/dependances.md"

/** Plein écran : faux par défaut, comme Marculus (mission 044). */
const val PLEIN_ECRAN_PAR_DEFAUT = false

/**
 * Ligne « Version … » de la boîte « À propos » : [versionName] est celui du paquet installé (release : `2026.12.1` ;
 * fumée : `2026.12.1-fumee`). Absent ou vide : on le dit, on n'invente pas de numéro.
 */
fun texteVersion(versionName: String?): String =
    versionName?.trim()?.takeIf { it.isNotEmpty() }?.let { "Version $it" } ?: "Version inconnue"

/** Ce que les réglages d'affichage lisent et écrivent sur le téléphone (SharedPreferences en vrai, mémoire dans les tests). */
interface MagasinAffichage {
    fun lireBooleen(cle: String, parDefaut: Boolean): Boolean
    fun ecrireBooleen(cle: String, valeur: Boolean)
    fun lireTexte(cle: String): String?
    fun ecrireTexte(cle: String, valeur: String)
}

/** Réglages d'affichage, **gardés sur le téléphone seulement** (comme les réglages Kanban de la mission 043). */
class ReglagesAffichage(private val magasin: MagasinAffichage) {
    var pleinEcran: Boolean
        get() = magasin.lireBooleen(CLE_PLEIN_ECRAN, PLEIN_ECRAN_PAR_DEFAUT)
        set(v) = magasin.ecrireBooleen(CLE_PLEIN_ECRAN, v)

    /** Thème (mission 051) : [ChoixTheme.SYSTEME] par défaut, comme Marculus ; gardé sous la clé « theme ». */
    var choixTheme: ChoixTheme
        get() = ChoixTheme.depuis(magasin.lireTexte(CLE_THEME))
        set(v) = magasin.ecrireTexte(CLE_THEME, v.name)

    /** Vue en colonnes de l'accueil (mission 392). Pas la clé `vue_kanban`, reste d'avant la 050, ignoré exprès. */
    var modeColonnes: Boolean
        get() = magasin.lireBooleen(CLE_COLONNES, false)
        set(v) = magasin.ecrireBooleen(CLE_COLONNES, v)

    private companion object {
        const val CLE_COLONNES = "vue_colonnes"
        const val CLE_PLEIN_ECRAN = "plein_ecran"
        const val CLE_THEME = "theme"
    }
}
