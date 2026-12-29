/*
 * Surculus — suivi des travaux de plantation en forêt.
 * Copyright (C) 2026 Pascal Obstétar
 *
 * Ce fichier est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon
 * les termes de la licence publique générale GNU (GPL), version 3 ou ultérieure (voir LICENSE).
 */
package io.github.pobsteta.surculus.controle

import io.github.pobsteta.surculus.core.geo.PointLambert93
import io.github.pobsteta.surculus.core.placette.UuidPlant
import io.github.pobsteta.surculus.core.session.PlantSession
import kotlin.test.Test
import kotlin.test.assertEquals

/** Mission 392 : plants des passages précédents sur le plan. Lambert-93, x = Est, y = Nord, mètres ; piquet à Couchey. */
class PlansAnciensTest {
    private val piquet = PointLambert93(846_164.76, 6_686_123.26)
    private val rayon = 3.99

    private fun plant(n: Int, est: Double?, ancienneEst: Double? = null, ancien: Boolean = est == null, remplace: Boolean = false) = PlantSession(
        uuid = UuidPlant("p$n"), numero = n, numeroFige = true, essence = null, remplace = null, distanceHorizontaleM = null,
        azimutGeographiqueDeg = null, position = est?.let { PointLambert93(piquet.xMetres + it, piquet.yMetres) }, duJour = null,
        precedent = null, remplaceAvant = remplace, ancien = ancien,
        positionAnterieure = ancienneEst?.let { PointLambert93(piquet.xMetres + it, piquet.yMetres) },
    )

    private fun plan(vararg p: PlantSession) = PlanPlants.depuis(p.toList(), courant = null, piquet = piquet, rayonM = rayon)

    @Test
    fun `un ancien avec position est dessine et marque, celui du jour ne l'est pas, le remplace reste absent`() {
        val p = plan(plant(1, null, 2.0), plant(2, 1.0), plant(3, null, -2.0, remplace = true), plant(4, -1.0, ancien = true))
        assertEquals(listOf(1 to true, 2 to false, 4 to true), p.plants.map { it.numero to it.ancien })
        assertEquals(2.0, p.plants.first().estM, 1e-6)
        assertEquals(0, p.nonDessines)
        assertEquals(0, p.tropLoin)
    }

    @Test
    fun `sans position il est compte, jamais place`() {
        val p = plan(plant(1, null), plant(2, null))
        assertEquals(emptyList(), p.plants)
        assertEquals(2, p.nonDessines)
    }

    @Test
    fun `a plus de deux rayons du piquet il n'ecrase pas le plan, il est compte a part`() {
        val p = plan(plant(1, null, 2 * rayon - 0.01), plant(2, null, 500.0))
        assertEquals(listOf(1), p.plants.map { it.numero })
        assertEquals(1, p.tropLoin)
        assertEquals(0, p.nonDessines)
        assertEquals((2 * rayon - 0.01) * PlanPlants.MARGE, p.etendueM, 1e-6)
    }

    @Test
    fun `un pointage du jour hors rayon reste dessine, meme loin`() {
        assertEquals(1, plan(plant(1, 20.0)).plants.size)
    }

    @Test
    fun `le toucher choisit un ancien`() {
        val p = plan(plant(1, null, 2.0))
        val px = p.versPixels(p.plants.single(), 400f)
        assertEquals(UuidPlant("p1"), p.plantTouche(px.x, px.y, 400f, 20f)?.uuid)
    }
}
