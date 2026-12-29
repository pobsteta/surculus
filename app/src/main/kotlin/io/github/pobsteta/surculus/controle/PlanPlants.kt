/*
 * Surculus — suivi des travaux de plantation en forêt.
 * Copyright (C) 2026 Pascal Obstétar
 *
 * Ce fichier est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon
 * les termes de la licence publique générale GNU (GPL), version 3 ou ultérieure (voir LICENSE).
 */
package io.github.pobsteta.surculus.controle

import io.github.pobsteta.surculus.core.geo.PointLambert93
import io.github.pobsteta.surculus.core.placette.EtatDsf
import io.github.pobsteta.surculus.core.placette.Observation
import io.github.pobsteta.surculus.core.placette.UuidPlant
import io.github.pobsteta.surculus.core.session.EtatSession
import io.github.pobsteta.surculus.core.session.PlantSession
import kotlin.math.hypot
import kotlin.math.max

/** Un plant sur le plan : sa place par rapport au piquet, en mètres (x = Est, y = Nord), et son état du jour. */
data class PlantSurPlan(
    val uuid: UuidPlant,
    val numero: Int,
    /** Mètres à l'Est du piquet. */
    val estM: Double,
    /** Mètres au Nord du piquet. */
    val nordM: Double,
    /** État dit aujourd'hui ; `null` : pas encore dit (ou « non observé »). */
    val etat: EtatDsf?,
    val courant: Boolean,
    /** Plant d'un passage précédent : marqué d'un carré. */
    val ancien: Boolean = false,
)

/** Un point à dessiner, en pixels (origine en haut à gauche, y vers le bas). */
data class PointPixel(val x: Float, val y: Float)

/**
 * Le plan des plants autour du piquet, **à l'échelle**, nord en haut (spec § 4.3). Fonction pure de l'état de la session :
 * le dessin ne fait que tracer ce qu'il reçoit. Les plants d'un passage précédent sont dessinés à la position de la couche
 * `plants` de la tournée (mission 392). Sans position, ou à plus de [RAYONS_MAX] rayons du piquet, ils ne sont pas
 * dessinés, seulement comptés pour la mention en petit.
 */
data class PlanPlants(
    val plants: List<PlantSurPlan>,
    /** Rayon de la placette, en mètres : le cercle tracé. */
    val rayonM: Double,
    /** Plants de la liste sans position, donc absents du plan. */
    val nonDessines: Int,
    /** Plants de l'aller trop loin du piquet pour être dessinés sans écraser le plan. */
    val tropLoin: Int = 0,
) {
    /** Demi-largeur du plan en mètres : le rayon, ou le plant le plus loin si un pointage hors rayon a été confirmé. */
    val etendueM: Double
        get() = max(rayonM, plants.maxOfOrNull { hypot(it.estM, it.nordM) } ?: 0.0) * MARGE

    /** Mètres vers pixels dans un carré de [cote] pixels : le piquet au centre, le nord en haut, la même échelle sur les deux axes. */
    fun versPixels(estM: Double, nordM: Double, cote: Float): PointPixel {
        val echelle = cote / 2f / etendueM.toFloat()
        return PointPixel(cote / 2f + estM.toFloat() * echelle, cote / 2f - nordM.toFloat() * echelle)
    }

    fun versPixels(plant: PlantSurPlan, cote: Float) = versPixels(plant.estM, plant.nordM, cote)

    /** Pixels par mètre dans un carré de [cote] pixels. */
    fun echelle(cote: Float): Float = cote / 2f / etendueM.toFloat()

    /** Le plant touché en ([x], [y]) : le plus proche, à [tolerancePx] au plus ; `null` si le doigt est dans le vide. */
    fun plantTouche(x: Float, y: Float, cote: Float, tolerancePx: Float): PlantSurPlan? =
        plants.map { it to versPixels(it, cote) }
            .map { (p, px) -> p to hypot(px.x - x, px.y - y) }
            .filter { it.second <= tolerancePx }
            .minByOrNull { it.second }?.first

    companion object {
        /** Un peu d'air autour du cercle de la placette. */
        const val MARGE = 1.15

        /** Au-delà de ce nombre de rayons, la position d'un plant de l'aller n'est pas dessinée. */
        const val RAYONS_MAX = 2.0

        fun depuis(etat: EtatSession, piquet: PointLambert93, rayonM: Double): PlanPlants =
            depuis(etat.plants, etat.courant, piquet, rayonM)

        fun depuis(plants: List<PlantSession>, courant: UuidPlant?, piquet: PointLambert93, rayonM: Double): PlanPlants {
            var sansPosition = 0
            var tropLoin = 0
            val dessines = plants.filter { !it.remplaceAvant }.mapNotNull { p ->
                val position = p.position ?: p.positionAnterieure
                if (position == null) {
                    sansPosition++
                    return@mapNotNull null
                }
                val est = position.xMetres - piquet.xMetres
                val nord = position.yMetres - piquet.yMetres
                // La limite ne vaut que pour l'aller : un pointage hors rayon confirmé sur le téléphone reste dessiné.
                if (p.position == null && hypot(est, nord) > RAYONS_MAX * rayonM) {
                    tropLoin++
                    return@mapNotNull null
                }
                PlantSurPlan(
                    uuid = p.uuid, numero = p.numero, estM = est, nordM = nord,
                    etat = (p.duJour as? Observation.Observe)?.etat, courant = p.uuid == courant, ancien = p.ancien,
                )
            }
            return PlanPlants(dessines, rayonM, sansPosition, tropLoin)
        }
    }
}

/** Hauteur réservée, en dp, autour du plan couché : barre d'application et marges. */
const val RESERVE_HAUTEUR_PLAN_DP = 88f

/**
 * Côté du carré du plan, en dp (mission 067). Debout, il prend toute la largeur disponible ([largeurDp]).
 * Couché (écran plus large que haut), il est limité à la hauteur de l'écran moins [RESERVE_HAUTEUR_PLAN_DP] : le plan tient
 * dans une vue sans recouvrir de bouton. Le plan est posé dans le flux, sous les boutons.
 */
fun cotePlanDp(largeurDp: Float, hauteurEcranDp: Float): Float {
    val couche = largeurDp > hauteurEcranDp
    val cote = if (couche) minOf(largeurDp, hauteurEcranDp - RESERVE_HAUTEUR_PLAN_DP) else largeurDp
    return cote.coerceAtLeast(0f)
}
