# Publier : versions, releases, badges

Mission 016. Repris de Marculus, comme l'a arbitré Pascal le 2026-10-16, avec deux décisions
de Pascal le même jour (a et b ci-dessous).

## Versions calendaires et publication sur décision (mission 392, règle de nemeton)

- Numéro `AAAA.M.N` : mois sans zéro, N repart à 1 chaque mois (dernier tag du mois + 1). `v0.9.1` était le dernier classique.
- **Source unique** : `version.properties`. L'application la lit ; le tag est `v` suivi de cette valeur.
- Entre deux versions, le fichier porte `AAAA.M.N.9000` (N = dernière version publiée ; jamais `.9001`).
- **Une fusion ne publie rien** tant que la version porte `.9000`. Publier : une PR qui pose `AAAA.M.N` et l'entrée en
  tête de `CHANGELOG.md`. La CI échoue si les deux diffèrent. Puis une seconde PR remet `.9000`.
- Calculer le prochain numéro : `git tag -l 'v*' | scripts/prochaine-version.sh "$(date -u +%Y-%m-%dT%H:%M:%SZ)"`.
- `versionCode` : numéro du lancement de `release.yml`, strictement croissant. Signature inchangée.

## Ce qui se passe à chaque fusion dans `main`

`release.yml` (« Release ») part quand « CI » ou « Import sommieR » finit avec succès sur un push de `main`, et travaille sur
le commit testé (`head_sha`). Trois jobs, `permissions: {}` au niveau du workflow.

1. **`decider`** (lecture seule) : exige les **deux** workflows verts sur ce commit, puis lit la version
   (`scripts/version_stable.py`). Version `.9000` ou CI pas verte : rien d'autre ne tourne.
2. **`construire`** (lecture seule, une à la fois) : revérifie le tag une fois la file obtenue, puis `versionCode` > 159,
   `.claude/test-command`, contrôle 16 Ko, APK release signé si les secrets sont là, essai de fumée.
3. **`publier`** (`contents: write`, ni checkout ni Gradle) : revérifie le tag, puis crée le tag et la release.

Tag absent : publier. Tag sur ce commit sans release : la créer. Release déjà là : rien. Tag sur un autre commit : rien,
avec un `::warning::`. Ne pas renommer `release.yml` : `versionCode` vient de `run_number`, compté par workflow.
Relancer un ancien lancement garde son ancien `run_number`.

`badges.yml` rejoue les tests de `:core` et `:gpkg` avec JaCoCo et pousse le badge de couverture
sur la branche **`badges`** (jamais sur `main`). `ci.yml` reste en lecture seule.

## Décisions de Pascal (2026-10-16)

**(a) Pas d'APK sans clé.** Si les secrets de signature sont absents, la release part avec ses
notes **mais sans APK**. Les notes de la release et le résumé du job le disent en toutes lettres.
Le repli sur la clé de debug est supprimé pour les releases. Raison : chaque runner GitHub génère
sa propre clé de debug, **différente à chaque exécution**. Deux APK debug successifs n'ont donc
pas la même signature et ne se mettent pas à jour l'un par-dessus l'autre : il faudrait
désinstaller (et perdre les données locales) à chaque version. Mieux vaut pas d'APK qu'un APK qui
piège le forestier. En local, `./gradlew :app:assembleRelease` garde le repli debug, pour les essais.

**(b) Première version `v0.1.0`** : passée ; remplacée le 2026-12-29 par la numérotation calendaire ci-dessus. Les titres
de commit restent conventionnels mais ne fixent plus la version.

## Deux fusions pendant qu'une release tourne

`construire` puis `publier` passent chacun par leur file, et le tag est revérifié dans les deux. GitHub ne garde qu'un
lancement en attente par file : de deux publications en attente, la plus ancienne est annulée.

## Ce que Pascal doit faire pour la clé

Sans les quatre secrets, pas d'APK (décision a).

1. Créer le keystore, hors du dépôt (`*.keystore` est ignoré par le dépôt) :
   `keytool -genkeypair -v -keystore surculus-release.keystore -alias surculus -keyalg RSA -keysize 4096 -validity 10000`
2. Le garder en lieu sûr, avec ses mots de passe : **le perdre interdit toute mise à jour**
   des appareils déjà installés.
3. Créer quatre secrets dans Settings > Secrets and variables > Actions du dépôt :
   - `RELEASE_KEYSTORE_BASE64` : `base64 -w0 surculus-release.keystore` ;
   - `RELEASE_KEYSTORE_PASSWORD` ;
   - `RELEASE_KEY_ALIAS` (`surculus` ci-dessus) ;
   - `RELEASE_KEY_PASSWORD`.

Un des quatre manquant équivaut à l'absence de clé. Décision de fond (conservation de la clé,
distribution) : [ADR 0010](adr/0010-cle-de-signature-et-distribution.md), **proposée**.

En local avec clé : passer `RELEASE_KEYSTORE`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`,
`RELEASE_KEY_PASSWORD` dans l'environnement. Si `RELEASE_KEYSTORE` pointe vers un fichier absent,
Gradle avertit et signe en debug. Aucun secret n'est dans le dépôt.

## Le badge de couverture : qui peut écrire quoi

`badges.yml` a deux jobs. Le premier (lit le dépôt, exécute Gradle) n'a que `contents: read` ;
il dépose le SVG en artefact. Le second (`contents: write`) ne récupère que cet artefact, ne
compile rien, et pousse sans forçage vers `refs/heads/badges`. Le workflow n'a pas d'autre
droit, et sa seule cible d'écriture est cette branche. Les actions du job qui écrit sont
épinglées par SHA (version en commentaire).

La branche `badges` n'existe qu'après le premier passage de `badges.yml` : le badge du README
s'affiche cassé jusque-là. Si une protection de branche couvre toutes les branches, exclure `badges`.

## L'essai de fumée sur émulateur

Ajouté le 2026-10-22. Avant de publier, `.github/workflows/release.yml` (étapes « Activer KVM » puis
« Essai de fumée de l'APK release sur émulateur », vers la l. 115) lance l'application sur un
émulateur x86_64 : elle écrit une tournée de démonstration (sqlite-jdbc, fonctions `ST_*` en Kotlin,
index rtree) puis la relit. Il tourne sur le type de build `fumee`, calqué sur la release, avec
R8 et `proguard-fumee.pro`. **La release ne part pas si l'essai échoue.**

Limites, dites dans le workflow : x86_64 seulement (le chemin ARM n'est jamais exécuté en CI,
Pascal l'essaie sur téléphone) ; `proguard-fumee.pro` garde aussi `:gpkg`, `:core`, `kotlin.**`
et `kotlinx.**`, donc l'essai n'éprouve pas R8 sur ces classes. La décision est dans l'[ADR 0011](adr/0011-ecriture-geopackage-sur-appareil.md) ;
le workflow fait foi pour le détail.
