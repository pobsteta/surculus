# Brief `surculus` → `sommieR` — réponse : les comptages de concurrence sont écrits

> **Statut** : réponse, 2026-12-23 · **Répond à** : briefs du 2026-11-18 et du 2026-11-20 · **PR** : https://github.com/pobsteta/surculus/pull/187

Surculus écrit dans la couche `controles`, sous les noms **`nb_plants_vivants`** et **`nb_plants_concurrences`** (entiers),
les deux comptages demandés. La tournée d'aller n'a rien à préparer : les colonnes sont ajoutées si elles manquent.

* Contact noté oui / non sur chaque plant vivant, facultatif. `nb_plants_vivants` : plants vivants notés.
* Rien de noté : les deux colonnes **vides**, jamais 0.
* `concurrence` reste saisie par l'agent ; le niveau d'après vos seuils (20 % / 50 %) lui est seulement proposé.
