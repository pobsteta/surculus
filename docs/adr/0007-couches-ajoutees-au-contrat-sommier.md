# ADR 0007 — Couches ajoutées au contrat `travaux.gpkg` : schéma possédé par sommieR, écrit par anticipation par Surculus

- **Date :** 2026-10-15
- **Statut :** acceptée par Pascal (2026-10-15), après critique du `contradicteur`
- **Proposée par :** Claude (orchestrateur)
- **Tranchée par :** Pascal

## La décision en une phrase

Le schéma des couches de plants (`plants`, `etats_plants`, `constats_reprise`, `vides`,
`positions_controles`, `projet`) appartient à sommieR, qui les définira dans son modèle
sans préfixe (brief `vers-sommier` lot 2) ; Surculus les écrit à l'identique, par
anticipation, sans toucher aux couches ni aux champs existants de sommieR, conformes au
standard GeoPackage, avec une version unique au niveau du fichier ; et, tant que sommieR
ne verse pas les plants à l'aller, Surculus reprend ceux de la tournée rendue précédente.

## Contexte

Le contrat appartient à sommieR (brief, ADR 0001). L'import 0.31.1 lit une **liste fixe**
de couches (`travaux_surf`, `travaux_lin`, `travaux_pt`, `placettes`, `controles`,
`photos` : `R/travaux_qfield.R` l. 167-177 et 309-310) et en ignore toute autre, sans
erreur ni avertissement.

**Erreur corrigée** (l'orchestrateur s'était trompé) : la première version proposait des
couches préfixées `surculus_`, possédées par Surculus, à l'inverse du brief lot 2 déjà
écrit, qui demande à sommieR de créer `plants`, `etats_plants` et `projet` dans son
modèle. Le brief lot 2 avait aussi pris du retard sur la spec (états du DSF, non observé,
regarnis, azimut brut) : il est réaligné.

Options envisagées :

1. **Schéma possédé par sommieR, sans préfixe, écrit par anticipation par Surculus**
   (retenue par Pascal) : une seule source du schéma.
2. **Schéma possédé par Surculus, préfixe `surculus_`** : plus autonome, deux sources du
   schéma des plants.
3. **Fichier séparé** (`surculus.gpkg`) : deux fichiers à garder ensemble.
4. **Champs ajoutés aux couches de sommieR** : interdit par le brief.

## Règles

| Sujet | Règle |
|---|---|
| Couches de sommieR | lues et écrites comme 0.31.1, sans champ ajouté ni renommé ; totaux de `controles` toujours écrits |
| Couches de plants | noms et champs de `docs/spec.md` § 5, identiques au brief lot 2 ; tant que sommieR ne les a pas dans son modèle, Surculus les crée lui-même ; dès qu'il les a, c'est sa définition qui fait foi |
| Conformité GeoPackage | chaque table enregistrée dans `gpkg_contents` (`features` ou `attributes`, OGC 12-128 Req. 118) ; clé primaire INTEGER alias de `rowid` (Req. 119) ; `srs_id` repris de `gpkg_spatial_ref_sys` déjà présent ; valeurs permises (`etat`, `cause_groupe`, `unite_azimut`…) par l'extension **Schema** (`gpkg_data_columns`, `gpkg_data_column_constraints`), qui voyage avec le fichier |
| Version | **une seule**, au niveau du fichier, dans `projet` ; les champs écrits par sommieR (`nom`, `foret`, `prepare_le`, `version_sommier`, version du schéma) sont séparés de ceux de Surculus (`operateur`, `version_surculus`) ; un lecteur de version N lit un fichier N+1 en ignorant les champs nouveaux |
| Repère | lu dans `gpkg_spatial_ref_sys`, jamais codé en dur ; EPSG:2154 tant que sommieR n'est pas passé à EPSG:9794 par une version de son modèle (modèle QGIS, base, import et ortho ensemble, ADR 0003) ; un fichier qui mêle 2154 et 9794 est refusé |
| Plants à l'aller | tant que sommieR ne les verse pas : Surculus reprend les plants de la **tournée rendue précédente** (son `.zip` exporté ou sa copie locale), rattachés par `placette_uuid` ; dès que sommieR les verse, sa version fait foi (arbitrage de Pascal) |
| Photos à l'aller | **Amendé le 2026-10-28 (décision de Pascal : la photo sert d'abord l'agent au passage suivant).** Tant que sommieR ne verse pas les photos dans la tournée d'aller (`DCIM/` vide aujourd'hui, `R/travaux_qfield.R` l. 5), Surculus reprend celles de la tournée rendue précédente (fichiers de `DCIM/`, couches `photos` et `photos_terrain`), rattachées par `placette_uuid` et `plant_uuid` ; dès que sommieR les verse, sa version fait foi |
| Septième couche | **Amendé le 2026-10-28.** `photos_terrain` (spec § 5) s'ajoute aux six couches ajoutées ; partout où ce tableau dit « six couches ajoutées » (F3, extension Schema), il faut lire « sept » dès que l'export écrit `photos_terrain` (mission de code des photos) ; à porter au brief du lot 2 vers sommieR |
| Export | un `.zip` ; décompressé, c'est le dossier que lit l'import de sommieR |
| Critère de CI | **Amendé le 2026-10-21 (mission 026, décision de Pascal, après critique du `contradicteur`).** L'import tourne sur l'export décompressé de Surculus (scénario Couchey), avec un service PostgreSQL/PostGIS en CI. **F1** : le bilan de `sommier_importer_qfield_travaux()` égale le bilan d'export de Surculus (`bilan-export.json`). « Déjà présents » de sommieR = lignes de la tournée de départ (`travaux_*`, `placettes`, `controles` avec `uuid`) ; le `dejaPresentes` de Surculus a un autre sens (rejeu d'export) et n'est pas comparé (décision de Pascal, 2026-10-21). **F2** : les couches de la tournée de départ ne diffèrent de l'export que par des ajouts, aux UUID attendus. **F3** : le schéma complet (DDL de `sqlite_master`, déclencheurs, index, lignes de `gpkg_*`, `application_id`, `user_version`) est identique à celui de la tournée de départ, aux six couches ajoutées près ; `feature_count` est vérifié (départ + ajouts de F2), et seule `gpkg_contents.last_change` est exclue ; l'extension Schema (`gpkg_schema`, OGC 12-128 annexe F.9 ; `gpkg_data_columns`, `gpkg_data_column_constraints`) est admise, mais une ligne `gpkg_schema` de `gpkg_extensions` seulement sur une des six couches ou sur ces deux tables, jamais sur une couche de sommieR. Restent (b) le schéma des couches de sommieR égal au modèle `inst/qgis/travaux.gpkg` (champs, types, géométrie, `srs_id`) et (c) `sf::st_layers()` liste toutes les couches ajoutées. **Abandonné** : l'ancien critère (a), bilans « avec » et « sans » les couches ajoutées identiques ; l'import 0.31.1 ignore ces couches par construction, donc (a) ne pouvait presque pas échouer, et il deviendra faux dès que sommieR lira les plants (lot 2). Le témoin « sans » reste en simple avertissement, hors verdict, et deviendra rouge par construction au lot 2 de sommieR. Limite : les UUID attendus de F2 viennent du code même de l'export ; le registre attendu écrit à la main (mission 027) la lèvera. **Complété le 2026-10-22 (mission 028, décisions de Pascal du 2026-10-21 et du 2026-10-22).** **F4** : après l'import, le registre de sommieR porte exactement les valeurs de `fixtures/export/registre-attendu-couchey.json` (totaux et `visite_le`, contrôle retrouvé par le code de sa placette : `payload.placette_id` vers `v_placette.code_placette`) ; le `point` attendu est comparé à la couche `positions_controles` de l'export (`docs/spec.md` § 5, l. 259), non au registre, avec la tolérance de 0,5 m (décision de Pascal, mission 027) ; sans mesure (P35-02), c'est le piquet, lu dans la couche `placettes` de l'export. **Amendé le 2026-11-03 (missions 087 et 088, décision de Pascal du 2026-11-02, « en faire le cas sans position »).** P35-02 est désormais un contrôle ouvert sans position mesurée : F4 exige pour lui une seule ligne de `positions_controles`, à géométrie NULL, `sans_position_mesuree` et `rattache_par_identite` vrais, `precision_m` vide, et prend son point (le piquet) dans la couche `controles` de l'export ; F5 ajoute deux sabotages (ligne sans position retirée, géométrie remplie), qui doivent passer au rouge. Raison : sommieR 0.31.1 n'inscrit aucune position sur un contrôle (`R/registre6.R:150-180`, `R/travaux_terrain.R:156`, `R/travaux_qfield.R:262-277`, `inst/sql/003_geometrie.sql:26-31`) ; le résumé du job le dit. **F5** : chaque contrôle F1 à F4 est rejoué sur une copie sabotée de l'export (contrôle retiré, ligne existante modifiée, déclencheur ajouté, total faux, point déplacé de 5 m) et doit passer au rouge ; un sabotage resté vert fait échouer le job (garde-fou = test vu rouge). F3 vérifie aussi les lignes d'une table de l'extension Schema créée par l'export : permises sur les six couches seulement. |

## Le crible FRANCE

| Lettre | Question | Réponse (une ligne) | Ce que ça coûte |
|---|---|---|---|
| **F**rugale | La plus simple qui tienne ? | Oui : un seul fichier, un seul schéma, aucune modification des couches existantes. | Écrire des tables conformes au standard (extension Schema comprise). |
| **R**esponsable | Qui fait quoi ? | sommieR possède le schéma ; Surculus l'écrit ; Pascal porte le brief dans sommieR. | Pascal, seul mainteneur des deux, porte la décision côté sommieR. |
| **A**nticipateur | Si l'imprévu arrive ? | Si sommieR tarde, Surculus écrit les couches et reprend les plants de la tournée précédente : l'essai du printemps 2027 ne dépend pas de sommieR. | Risque de **retard** côté registre : les plants n'y entrent que quand sommieR les lit. |
| **N**ovateur | Toutes les idées ? | Quatre options ; extension Schema et Metadata du standard examinées. | — |
| **C**oût | Coût pour l'ensemble ? | Trois contrôles (F1, F2, F3) qui mesurent vraiment l'export, à la place d'une comparaison « avec / sans » qui ne mesurait presque rien. | Un service PostGIS en CI ; R dans la CI de Surculus. |
| **É**cologique | Que réutilise-t-on, qui réutilisera ? | Standard OGC, extension Schema lue par GDAL (≥ 3.3), QGIS, QField. | — |

Ajouté le 2026-10-22 (mission 028) : au coût ci-dessus s'ajoutent F4, qui compare le
registre de sommieR aux valeurs écrites à la main (mission 027), et F5, un auto-test par
sabotage qui prouve que F1 à F4 peuvent échouer ; ils rejouent l'import sur des copies
sabotées de l'export, dans le même job.

## Valeurs sacrifiées

- **Autonomie de Surculus** : il attend la spec de sommieR pour figer le schéma, et doit
  suivre ses changements. Accepté pour une seule source du schéma.

## Sources

- sommieR : `R/travaux_qfield.R` (l. 59-102, 162-177, 216, 299, 309-314, 465, 472-474),
  `data-raw/qfield_modele.py` (l. 58, 139, 164-169, 825-832, 864, 869),
  `tests/testthat/test-travaux-qfield-db.R`.
- `pilotage/briefs/vers-sommier/2026-10-15-travaux-2-plants.md` (réaligné le 2026-10-15).
- `docs/spec.md` § 4.3, 4.4, 5, 10 ; ADR 0001, 0002, 0003, 0004.
- OGC GeoPackage 1.4 (OGC 12-128r19), Req. 118 et 119, annexes F.8 et F.9 :
  https://www.geopackage.org/spec/ ; extension Schema :
  https://www.geopackage.org/guidance/extensions/schema.html
- GDAL, pilote GPKG : https://gdal.org/en/stable/drivers/vector/gpkg.html

## Question de contrôle

Cette décision tient-elle nos six valeurs, et que sommes-nous prêts à payer pour cela ?

## Amendement du 2026-12-23 (mission 338, accepté par Pascal le 2026-12-23 (PR #187))

L'export ajoute à la couche `controles` de sommieR, si la tournée ne les a pas, deux colonnes entières facultatives,
`nb_plants_vivants` et `nb_plants_concurrences` (brief de sommieR du 2026-11-20 : « à vous de les créer dans la couche »).
F2, F3 et la comparaison au modèle les admettent, elles seules, vides sur les lignes du départ ; toute autre modification d'une couche de sommieR
reste refusée. À retirer des exceptions le jour où la tournée d'aller de sommieR les porte.
