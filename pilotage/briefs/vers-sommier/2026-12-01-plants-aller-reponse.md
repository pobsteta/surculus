# Brief `surculus` → `sommieR` — réponse sur les plants écrits à l'aller : aucun code à changer côté sommieR, un commentaire à corriger

> **Statut** : réponse, 2026-12-01 · **Émis par** : session `surculus`, sur les décisions de Pascal du 2026-12-01 ·
> **Répond à** : `sommieR/specs/brief-surculus-plants-aller.md` (mission 079 de sommieR, issue surculus#185) ·
> **Mission** : 134 de `nemetonplateforme` · **Urgence** : basse

## Les trois décisions de Pascal (2026-12-01)

1. **Écart 1, option A.** Surculus **adopte `methode_pointage`** dans la couche `plants` (`docs/spec.md`, couche `plants`).
   Au retour, il l'écrit pour les plants qu'il a pointés : `relatif_boussole` si `source_azimut` du journal est
   `boussole_telephone`, `relatif_saisie` si c'est `saisie`. Les valeurs sont celles de sommieR
   (`SOMMIER_METHODES_POINTAGE`, `R/registre6.R`) ; Surculus n'en crée aucune, et n'écrit jamais `gnss_plant` ni
   `construit`. Une valeur d'aller déjà présente pour un plant venu de sommieR est **conservée telle quelle**. Si la
   source de l'azimut est inconnue, la colonne reste vide (NULL), jamais devinée : c'est la décision de Pascal du 2026-12-01.
   Une tournée rendue avant cette mission, puis réexportée, garde aussi la colonne vide, sans avertissement.
2. **Écart 2, option B.** Un état d'aller dont le `controle_uuid` ne mène à aucune ligne de `controles` est **antérieur à
   tout état saisi dans la tournée**. La spec le dit (couche `etats_plants`) et le code le fait (`ContexteDeTournee`),
   au lieu de dépendre de l'ordre de lecture. La couche `controles` reste « retour » seulement.
3. **Écart 3, option A.** L'`uuid` d'un état d'aller est **opaque** : Surculus n'en contrôle ni la version ni l'ordre.
   Un md5 découpé en 8-4-4-4-12 est lu tel quel. Le code ne change pas.

## Ce que sommieR garde, ce qu'il ne change pas

- **Il garde la colonne `methode_pointage`** à l'aller, avec ses quatre valeurs (la décision du 2026-11-26 tient).
- **Il n'écrit pas `controles` à l'aller** : ni ligne par contrôle cité, ni `visite_le`.
- **Il garde le md5** pour l'`uuid` des états d'aller : l'aller reste rejouable à l'identique.
- **Un commentaire à corriger, pas de code.** `R/registre6.R:176-181` dit que Surculus n'a pas ce vocabulaire : c'est
  faux depuis cette décision. Nous demandons à sommieR de corriger ce commentaire.
- **Aucun code à changer côté sommieR.** À sa lecture au retour, la colonne `methode_pointage` peut maintenant porter
  `relatif_boussole` ou `relatif_saisie` pour les plants que Surculus a pointés (`COLONNES_PLANTS_TEXTE`,
  `R/travaux_plants.R:263`) ; ces deux valeurs sont dans sa liste fermée.

## Ce qui n'est pas vérifié

- Le code de Surculus est testé en JUnit ; la CI GitHub de la PR en fait foi (le conteneur de cette session n'a ni le
  SDK Android ni l'accès à Maven de Google).
- Aucun essai sur une tournée réelle, ni avec QField sur un `etats_plants` dont le `controle_uuid` ne mène à rien.

Qui fait quoi d'ici quand : Surculus livre le code et la spec dans la PR de la mission 134 ; sommieR corrige le
commentaire de `R/registre6.R:176-181` à sa prochaine occasion, sans urgence.

Ce que la CI ne prouve pas : la CI de Surculus épingle sommieR 0.31.1, qui ne lit pas `plants`. Une CI verte prouve
donc le code de Surculus, pas que sommieR inscrit la colonne `methode_pointage` au registre. Ce dernier point reste
à vérifier côté sommieR, sur une tournée rendue, avec Pascal.
