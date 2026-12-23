# Surculus v1 — spécification

> **Proposée le 15 octobre 2026 par l'orchestrateur, à valider par Pascal** (seconde
> moitié de la porte n° 1). Elle découle de `docs/brief.md` (validé), de
> `docs/adr/0001-application-dediee-plutot-que-qfield.md` (acceptée) et des référentiels
> de `docs/referentiels/`. Elle ne recopie ni le brief ni les référentiels : elle y
> renvoie. Les choix techniques encore ouverts sont signalés **[ADR à venir]** ; les
> propositions de l'orchestrateur, **[proposé]**.
>
> Établie à partir de sommieR 0.31.1 (`main`, `fd92078`), Marculus (`87f5720`), Groma
> (`af551dc`) et nemetonshiny (`9144139`).

> **Version couverte (ajout du 2026-11-09, mission 105) : v0.7.126.** Cette spec est écrite pour la tranche 1 ; ce qui est
> livré se lit dans `pilotage/kanban.md` (colonne « Terminé » et rubrique « Livraisons »), sans copie ici. De la 084
> à la 103 (journal du 2026-11-09), la spec **décrit** : contrôle sans position (§ 4.3, missions 085, 087, 089), `.sursync`
> v2 (§ 4.8, 088), rendu de la tournée depuis le téléphone (§ 4.8, 090), besoin et concurrence exigés à « Terminer » et plant
> sans état refusé (§ 4.3, 091 et 095), `referentiel_source` (§ 3, 094) et hôtes Centipède (référentiel, 097 à 099).
> Elle **ne décrit pas, et c'est la fiche de mission qui fait foi** (décision de Pascal, 2026-11-09) : le refus de lecture d'une tournée en français (084), un
> contrôle par placette et par jour, double appui et création atomique (100 et 101), les libellés des 15 codes à « Terminer »
> (102), la placette introuvable en français (103). **Rien de cela n'est vérifié en forêt** (journal, 2026-11-09).

## 1. Objet

Surculus est l'application Android de la **tournée travaux** (ADR 0001). Elle suit plant
par plant ce qui a repris sur les placettes fixes, mesure la reprise d'une plantation
par un constat en cheminement, relève les interventions faites et installe les
placettes, puis rend à sommieR un dossier qu'il importe sans changement.

| Application | Geste métier | Ce qu'elle produit | Qui le relit |
|---|---|---|---|
| Marculus | Marteler l'arbre à couper | Feuille de martelage, journal des tiges | nemeton, export CSV |
| Groma | Mesurer la placette d'inventaire par vidéo | Arbres provisoires puis définitifs | nemeton, nemetonshiny |
| **Surculus** | **Suivre ce qui est planté et entretenu** | **Plants, constats de reprise, vides, interventions, placettes** | **sommieR, registre 6** |

## 2. Avec qui elle échange

* **sommieR, destination unique.** Il prépare la tournée
  (`sommier_projet_qfield_travaux()`) et la relit (`sommier_importer_qfield_travaux()`).
  Il tient les **codes travaux** (couche `codes` ; Surculus n'en embarque aucun,
  `CLAUDE.md`) et décide au bureau si une perte est **indépendante de l'entreprise**
  (fascicule 34). Surculus n'écrit jamais dans la base de sommieR.
* **nemetonshiny** (le prévu) : **hors tranche 1** (brief). Ses actions viendront par
  sommieR (brief `vers-nemetonshiny`).
* **nemeton n'est pas sur le chemin.**

## 3. Matériel et conditions

* Smartphone ou tablette Android 8+ (minSdk 26), à une main, gants possibles : boutons
  de volume et dictée pour tout ce qui se répète, vibration et synthèse vocale en retour.
* GNSS : récepteur RTK u-blox ZED-F9P en Bluetooth (SPP), corrections NTRIP Centipède
  quand le réseau passe ; repli sur le GNSS du téléphone, précision affichée et
  enregistrée. ([ADR 0003](adr/0003-gnss-et-reperes.md))
* Pointage d'un plant sans RTK fixe : **distance horizontale tapée** (ruban ou télémètre, au
  choix de l'agent) et **azimut lu par la boussole du téléphone** (capteur magnétique, nord
  magnétique), depuis le piquet ; décision de Pascal du 2026-10-27, amendement du 2026-10-28
  (mission 012-B2). L'écran montre la précision du capteur, demande l'étalonnage quand elle est
  faible (« dessinez un 8 ») et prévient quand le champ magnétique est perturbé, sans bloquer.
  Un azimut tapé au clavier reste possible **en secours**, dans l'unité choisie à côté du champ
  (degrés ou grades, mémorisée par tournée). La source de l'azimut (`boussole_telephone` ou
  `saisie`) est enregistrée dans chaque pointage. **À confirmer par un essai en forêt contre une
  boussole de visée** (§ 10, question 1).
* **Affichage** (amendement du brief, 2026-10-22) : style commun avec Marculus et Groma,
  tiré de la bibliothèque `terrain` ([ADR 0008](adr/0008-bibliotheques-communes.md),
  acceptée le 2026-10-23) ; **choix du thème Système / Clair / Sombre** dans
  Paramètres, en liste déroulante, « Système » par défaut, comme Marculus (amendé le
  2026-10-27, missions 051 et 056, ADR 0008 amendée ; *remplace* « thème clair forcé ») ;
  contraste du texte d'au moins **4,5:1** (WCAG 2.2, 1.4.3) vérifié par un test (amendé le
  2026-10-27, décision de Pascal « 1 oui » ; *remplace* « 7:1, 4,5:1 pour le grand texte »
  (1.4.6), règle commune abandonnée par l'ADR 0008 le 2026-10-24 au soir) ; couleurs des
  pastilles des placettes (mission 033, PR #65) inchangées. **Thème sombre** (amendé le
  2026-10-27, décision de Pascal sur le plan de la mission 063 ; *remplace* « à revoir avec la
  lisibilité en thème sombre » et la plaque blanche de la mission 051) : thème clair inchangé ;
  en sombre, **aucun texte en couleur d'état** : le texte d'état est en `onSurface`, les erreurs et
  refus en `colorScheme.error`, et l'état est porté par une **pastille cernée d'un filet blanc**
  (carte, liste Placettes, légende, radar, écran d'essai GNSS) ; plus de plaque blanche ; aucune
  couleur d'état nouvelle (l'option E de l'ADR 0008 ne s'applique pas à la palette d'état) ;
  contraste vérifié par un test, en clair et en sombre : texte >= 4,5:1, pastille >= 3:1 (WCAG 2.2,
  1.4.11). La « légende en noir à côté de sa pastille » devient `onSurface` en sombre (noir en
  clair). **Essai au soleil** : par Pascal sur la release installée après la fusion (plus de
  variante fumée), noté au journal ; un échec rouvre la mission.
* **Hors ligne de bout en bout** : carte (couches de la tournée, position, badge du fix),
  guidage, dictée, contrôles, alertes, et l'**Ortho chantier** quand la tournée porte un
  fichier tuilé (`ortho.mbtiles` ou `ortho.gpkg` en EPSG:3857, ADR 0009). **Amendé le
  2026-10-27** (décision de Pascal, « (b) exactement comme marculus », ADR 0009 amendée) : les
  fonds Plan IGN, Ortho IGN, OpenStreetMap et le Cadastre IGN se chargent **en ligne**, au fur
  et à mesure, comme dans Marculus ; sans réseau, seules les zones déjà vues restent.
  *Remplace* « carte, ortho […] hors ligne » par préchargement de l'ortho IGN (option (d) de
  l'ADR 0009, décision du 2026-10-21).
* **Périmètre géographique : France métropolitaine et Corse** (décision de Pascal du
  2026-10-21, ADR 0009). sommieR code EPSG:2154 en dur ; les DOM ne passent pas.

### Repères et unités (règle commune, `CLAUDE.md`)

| Grandeur | Repère, unité |
|---|---|
| Points du GeoPackage | Lambert-93, ordre (x = E, y = N), mètres ; **EPSG:2154** (contrat sommieR 0.31.1) tant que sommieR n'est pas passé à **EPSG:9794** (RGF93 v2b / Lambert-93), cible de toute la tournée (ADR 0003) |
| Position GNSS brute | référentiel **de la source** : **RGF93** (ETRS89) si RTK corrigé par Centipède, dont les bases diffusent des coordonnées RGF93 ; **WGS 84** (EPSG:4326) si autonome. Ordre (latitude, longitude) en degrés décimaux. Convertie en EPSG:2154 avant écriture ; la source et le référentiel sont enregistrés (`referentiel_source` : `RGF93` seulement pour un RTK flottant ou fixe dont Surculus voit le flux NTRIP Centipède, d'au plus 30 s ; `WGS84` pour le téléphone et un récepteur autonome ; `null` quand on ne sait pas : tout DGPS, RTK sans flux vu, corrections trop vieilles ou d'âge inconnu ; décisions de Pascal du 2026-11-06, mission 094, `docs/formats/journal-valeurs-v3.md`) |
| Azimut saisi | lu à la boussole du téléphone (degrés) ou tapé au clavier en secours, dans l'unité choisie (degrés ou grades) ; donc **magnétique** ; converti en degrés ; la déclinaison est ajoutée **une seule fois**, par la session de contrôle (jamais par le capteur ni par la boussole du téléphone) |
| Azimut géographique | azimut magnétique **+ déclinaison** au point et à la date, par un modèle géomagnétique embarqué (WMM2025, valable jusqu'à fin 2029, puis son successeur, ou IGRF) ; déclinaison enregistrée |
| Azimut dans le quadrillage | azimut géographique **− convergence des méridiens** au point, calculée par la projection Lambert-93 (environ −5° à Brest, +3° à Strasbourg) ; c'est cet azimut qui place le plant en EPSG:2154 ; convergence enregistrée |
| Numérotation des plants | par l'azimut **géographique** depuis le piquet, sens horaire, [0, 360[ |
| Distance | mètres, **horizontale**. Une distance mesurée dans la pente est ramenée à l'horizontale si la pente est saisie |
| Surface | ares pour les vides, hectares pour les interventions (aire calculée en EPSG:2154) |
| Position dans l'EXIF d'une photo | le **repère réel de la source**, sans transformation : `GPSMapDatum` = « ETRS89 » si RTK corrigé par Centipède, « WGS-84 » si GNSS autonome (la norme laisse ce choix au récepteur et recommande d'écrire la balise, d'après awaresystems et ExifTool, texte de CIPA DC-008 non lu ; l'écart ETRS89 / ITRF approcherait le mètre en 2026, dérive d'environ 2,6 cm par an, chiffres d'un résumé de recherche : la présentation GÉOPOS de l'IGN au CNIG du 2026-03-26 est **non lue** (403), voir `docs/referentiels/referentiel-centipede.md`, à relire par Pascal) ; latitude et longitude en degrés positifs avec leurs références `N`/`S` et `E`/`W`, et aucune position si le fix tombe hors de France ; heure UTC du fix (`GPSDateStamp`, `GPSTimeStamp`) ; précision (`GPSHPositioningError`) ; azimut de visée magnétique (`GPSImgDirection`, `GPSImgDirectionRef` = `M`) (amendé le 2026-10-28) |

Des tests vérifient qu'une placette française tombe en France métropolitaine (Corse comprise), qu'une inversion (x, y)
ou (lat, lon) est détectée, et que la chaîne déclinaison puis convergence donne le bon
point à Brest et à Strasbourg.

## 4. Fonctions, dans l'ordre d'une tournée

### 4.1 Ouvrir une tournée

* Importer le dossier de `sommier_projet_qfield_travaux()` (`travaux.gpkg`, `DCIM/`,
  ortho éventuelle), en dossier ou en `.zip`, depuis Téléchargements ou le partage
  Android.
  L'« ortho éventuelle » n'est lue par Surculus que si c'est un fichier tuilé
  (`ortho.mbtiles` ou `ortho.gpkg` en EPSG:3857, l'Ortho chantier) ; sommieR livre
  aujourd'hui un `ortho.tif`, que Surculus ne lit pas. **Tant que sommieR ne livre pas ce
  fichier tuilé (ADR 0009, cible (f)), aucune ortho ne s'affiche en forêt sans réseau**
  (amendé le 2026-10-27, décision de Pascal « 4 oui » ; brief vers sommieR).
* Surculus travaille sur **sa propre copie**, dans son stockage privé. La compatibilité
  avec QField est une compatibilité **de format** (ADR 0001 : pas de repli plant par
  plant hors Surculus, risque accepté).
* Liste des tournées : forêt, opérateur, date de préparation, nombre de saisies, état
  (ouverte, rendue). Une tournée n'est jamais écrasée. C'est elle qui répond aux travaux
  de plusieurs projets du brief : un projet est une tournée (décision de Pascal du
  2026-10-22) ; on choisit une tournée, puis on voit ses placettes (choix (a) de Pascal,
  2026-10-22 ; pas d'écran prévu qui réunit les placettes de plusieurs tournées).
* **Liste du départ** (amendement du brief, 2026-10-22) : une tournée ouverte liste ses
  placettes avec leur `etat_suivi`, chacune dans sa tournée (critère (d) de la tranche 1 :
  deux tournées ne sont jamais fusionnées). `a_programmer` dit un besoin de travaux à
  programmer, pas une placette due ; `etat_suivi` est figé à la préparation par
  sommieR. Tests exigés avant tout tri « à faire » : placette contrôlée le matin, deux
  tournées des mêmes placettes, placette `a_jour` ancienne, plantation plus âgée que
  l'itinéraire. Les travaux à faire (prévu) : après la tranche 1, quand sommieR aura livré le
  [lot 3](../pilotage/briefs/vers-sommier/2026-10-15-travaux-3-programme.md).

### 4.2 Se repérer

* Carte : `foret`, `ug`, `parcelles`, position et badge du fix (RTK fixe, flottant,
  autonome). Comme Marculus (amendé le 2026-10-27, missions 055 et 057 ; *remplace* « ortho
  hors ligne » et « couches à cocher avec leur nombre d'objets ») : bandeau avec flèche de
  retour et menu « Couches » ; « Fond de carte » : Plan IGN, Ortho IGN, OpenStreetMap (en
  ligne), Ortho chantier (hors ligne, proposée quand le fichier existe, ouverte par défaut
  dans ce cas, sauf si l'utilisateur a choisi un autre fond **dans cette tournée**, qui
  l'emporte : le fond est mémorisé tournée par tournée ; décisions de Pascal du 2026-10-27).
  La source et la date de l'Ortho chantier s'affichent sous la carte (Licence Ouverte,
  mission 059) ; « Couches affichées » : Cadastre IGN (en
  ligne) et couches de la tournée, à cocher ; boutons zoom avant, zoom arrière, recentrer
  (jamais sur un fix hors de France).
  **Les boutons en une seule colonne** (six avec une placette choisie, cinq sinon ; `EcranCarte.kt`) à droite, debout comme couché, sur toute la hauteur sous
  la barre de titre, comme Groma (amendé le 2026-10-30, mission 078, PR #137, décisions de Pascal
  du 2026-10-30, *remplace* « Oui, deux colonnes » du 2026-10-28, mission 064) : 48 dp quand
  ils tiennent, sinon la plus grande taille qui tient, **jusqu'à 32 dp** au plus bas ;
  écart de 8 dp et marge de 12 dp ; les textes du haut et du bas raccourcissent avant la
  colonne, aucun texte n'est caché. Sous 32 dp, les derniers boutons sont écrasés (fiche
  `pilotage/missions/078-boutons-carte-une-colonne.md`, reprise 1/3).
* **Distances montrées** (amendé le 2026-10-30, mission 074, PR #131, fusionnée le 2026-10-30 ;
  décisions de Pascal du 2026-10-29, « garde U+202F » (068) et « km dès 1 000 m », puis du
  2026-10-30, « Reprise de la 074 ») : une seule façon d'écrire une distance de navigation, au guidage, sur
  la carte et au contrôle : **mètres entiers arrondis** (« 850 m »), **kilomètres à une
  décimale, virgule française, dès 1 000 m** (« 1,3 km », « 10,0 km » ; 999,5 m s'écrit
  « 1,0 km »). Un nombre de mètres à quatre chiffres, s'il en apparaissait,
  séparerait les milliers par U+202F. Exception voulue : le **pointage d'un
  plant** et l'alerte « hors rayon » s'écrivent **au décimètre**, virgule française (« Plant à
  7,9 m du piquet, au-delà du rayon de la placette (5,6 m + 1,0 m) : confirmer le pointage. »).
* Placettes colorées selon `etat_suivi` ; travaux tracés selon leur code ; vides relevés.
* **Guidage** : distance et azimut jusqu'à une placette, signal sonore qui s'accélère à
  l'approche, puis le cercle de la placette à moins de 30 m. Dans la placette, guidage
  **de plant en plant** dans l'ordre des numéros.

### 4.3 Contrôler une placette fixe — cœur de l'application

* **Arrivée** : la placette est retrouvée par le guidage ; le contrôle porte sa position
  et `placette_uuid`. La position est **moyennée** quelques secondes et comparée à la
  placette la plus proche (règle des 15 m, reprise de l'import 0.31.1, qui ne l'applique qu'aux contrôles sans
  `placette_uuid` : ADR 0003, correction du 2026-11-02). Si le GNSS la place hors
  des 15 m mais que l'agent **confirme l'identité** par le code lu sur le piquet, le
  contrôle prend la **position stockée du piquet** et la position mesurée est gardée à
  part, avec le drapeau « rattaché par identité » (ADR 0003).
  Au-delà de 15 m, le message demande de lire le code sur le piquet, de le saisir dans le champ
  « Code lu sur le piquet », « puis cliquez sur le bouton « Rattacher » » (décision de Pascal du
  2026-10-30, mission 077, PR #136, fusionnée le 2026-10-30 ; le bouton « Recommencer » et le
  message sans motif technique sont ceux de la mission 068, décision du 2026-10-29).
* **Arrivée sans position** (décisions de Pascal du 2026-11-02, ADR 0003, « Amendement du 2026-11-02 », dont le texte
  fait foi, même numérotation de 1 à 10 ; points 3, 6 et 10 précisés le 2026-11-02 après la relecture de la PR #150 ;
  mission 085, codé par la 087 ; motif `code_requis` décidé par Pascal le 2026-11-03) :
  1. **Sans aucun fix** reçu pendant **30 s** (**provisoire**, mesurée à l'essai en forêt), récepteur actif,
     localisation et permission accordées, Surculus propose « Ouvrir sans position ». Localisation coupée ou
     permission refusée : il demande de l'activer, pas d'ouverture sans position.
  2. Le contrôle s'ouvre seulement avec un **code lu** sur le piquet qui existe dans la tournée ; **sans code, rien
     ne s'ouvre**.
  3. **Code présent dans plusieurs UG** (le code n'est unique que dans une UG, § 6) : **la position tranche** : si une
     seule des placettes de ce code est à 15 m au plus de la position mesurée, c'est elle ; sinon (sans position,
     aucune à 15 m au plus, ou plus d'une, borne de 15 m incluse : décision de Pascal du 2026-11-02, reprise 2/3), l'agent
     **choisit l'UG** (« P01 : UG 12 ou UG 14 ? »). Jamais le premier trouvé (aujourd'hui `firstOrNull`, `Controle.kt`
     l. 55).
  4. Avant d'ouvrir sans position, Surculus **affiche la placette à confirmer** (« P35-01 · UG 12 · parcelle 4 ·
     25 plants pointés : ouvrir sans position ? »).
  5. Le contrôle **garde la position de la placette créée par sommieR** ; pas de position mesurée.
  6. Un fix reçu, **même unique, médiocre ou simulé**, reste une position et suit la règle ci-dessus (15 m, ou code
     lu qui l'emporte). **Hors de France : refusé**, avec une phrase qui dit quoi faire (« position aberrante :
     couper puis rallumer la localisation »), le refus écrit au **journal technique** (`JournalTechnique`), pas au
     journal des saisies (liste des types de ligne inchangée).
  7. Export : § 5, `positions_controles`.
  8. Journal des saisies : format v2 (`docs/formats/journal-valeurs-v2.md`), qui relit le v1 ; sauvegarde `.sursync`
     dans la version suivante de son format, refusée avec un message par un Surculus ancien (§ 4.8).
  9. L'**installation d'une placette** exige toujours une position (§ 4.7, inchangé).
  10. **Fix reçu après une ouverture sans position** : la position est fixée à l'arrivée ; le contrôle reste « sans
      position mesurée » jusqu'à la fin, et « Terminer » le reprend tel quel.

  Le jour civil d'un contrôle sans fix se calcule sur l'heure du téléphone (§ 5, « Journal des saisies », règle
  inchangée).
* **Premier passage** : chaque plant est pointé **relativement au piquet** : distance
  horizontale et azimut magnétique bruts, observation primaire ; ses coordonnées sont
  dérivées (§ 3, ADR 0003). Le RTK sert au piquet, pas aux plants. Il reçoit un UUID et un numéro, donné par
  l'azimut depuis le nord géographique, sens horaire (numérotation de Groma). Beaucoup de
  plantations ONF jalonnent déjà chaque plant (ITTS, `docs/referentiels/protocole-constat-reprise.md`).
* **Passages suivants** : les plants pointés s'affichent sur le plan de la placette ; on
  ne fait que dire leur état. Un plant pointé que l'agent ne retrouve pas (végétation,
  piquet arraché) est **« non observé »** : ce n'est pas un état, il sort des totaux de
  ce contrôle et reste à chercher au passage suivant (arbitrage de Pascal). *Absent* est
  réservé au plant manquant constaté. Un regarni s'ajoute comme nouveau plant, marqué
  regarni et **lié au plant mort ou absent qu'il remplace** : le plant remplacé sort des
  totaux des contrôles suivants.
* **États** (nomenclature du DSF, `docs/referentiels/etats-plants.yaml`) : **sain,
  atteint, mort, absent**. Pour un plant atteint ou mort : **cause** facultative parmi les
  **quatre groupes** du DSF (entomologique, pathologique, animaux, abiotique ou complexe
  ou indéterminé), détail facultatif (abroutissement, frottis, hylobe, gel, sécheresse,
  concurrence…) ; sur un plant sain, seul le détail « abroutissement » est permis. Un plant **abrouti** est un plant sain ou atteint dont le détail porte
  l'abroutissement ; un plant mort d'abroutissement n'est pas compté dans `nb_abroutis`. Hauteur facultative en cm. L'agent **ne dit jamais** « hors
  entreprise » : c'est sommieR qui le décide au bureau.
* **Contact avec la végétation** (mission 338, briefs de sommieR du 2026-11-18 et du 2026-11-20) : sur **tout plant
  vivant** (sain ou atteint, sain compris), l'agent peut noter « au contact de la végétation » **oui / non**, à l'écran.
  C'est distinct du détail de cause « concurrence » d'un plant atteint ou mort. La réponse est facultative : un plant non
  noté n'est ni « oui » ni « non ». Toucher de nouveau la réponse choisie l'efface ; un plant redit mort, absent ou non
  observé la perd.
* **Saisie sans regarder l'écran** : vibration et synthèse vocale annoncent le numéro du
  plant et l'état enregistré (« numéro 7, sain. Suivant, 8. » ; sans voix française, bandeau
  « Pas de voix française : regardez l'écran » et annonce écrite ; décisions de Pascal du
  2026-10-28, mission 012-C, fiche `pilotage/missions/012c-volume-poche.md`, Q2 et Q8).
  **Boutons de volume, livrés** (mission 012-C1, fusionnée le 2026-10-28, PR #113 ; amendé le
  2026-10-30 par la mission 079, qui *remplace* la table « [proposé] » du 2026-10-15 : l'appui
  long sur volume bas « ouvre la dictée » devient « écoute tant que la touche est tenue »,
  voir plus bas) :

  | Geste (mode poche seulement) | En placette |
  |---|---|
  | volume haut, appui court (moins de 0,5 s) | sain, puis plant suivant |
  | volume bas, appui court | mort, puis plant suivant (écrit après 0,35 s, le temps d'un double appui) |
  | volume haut, appui long (de 0,5 s à moins de 3 s, au relâchement) | atteint, plant gardé, cause vide (ajoutée à l'écran ou à la dictée ; 012-C Q7, 2026-10-28) |
  | volume haut, appui de 3 s ou plus | sortie du mode poche, rien n'est écrit |
  | volume bas, appui long (0,5 s) **tenu** | le micro écoute tant que la touche est tenue (« tenir pour parler ») |
  | volume bas, double appui court | annule la dernière saisie |

  Sources : plan `pilotage/missions/012c-plan.md` § 3 (6c46a8e) et réponses de Pascal du
  2026-10-28 (Q1 gestes **en mode poche seulement**, hors du mode le volume règle le son ; Q3
  0,35 s ; Q5 seuils « tels quels, à essayer » : long 0,5 s, sortie 3 s, double 0,35 s, rebond
  40 ms) ; « volume bas tenu seulement » (décision de Pascal du 2026-10-28, journal, ligne
  `012-D2 · cap`, fiche `pilotage/missions/012d2-micro.md`, décision 1). **En cheminement**, la
  table d'origine reste **[proposé]** et non livrée (hors de la 012, journal du 2026-10-27) :
  volume haut court = sain, volume bas court = mort, volume haut long = atteint, volume bas
  long = absent, double appui bas = annule. Les deux touches ensemble sont évitées (raccourci
  d'accessibilité d'Android).

  **Mode poche** (décisions de Pascal du 2026-10-27, journal, mission 012, puis du 2026-10-28,
  012-C Q4) : entrée par un bouton à l'écran ; l'écran reste allumé, l'application au premier
  plan, le toucher et le retour système sont ignorés, l'orientation est verrouillée (012-D2,
  PR #121, Q4 du 2026-10-28) ; **cinq sorties** (`RaisonSortie`, `ModePoche.kt`) : appui de 3 s sur volume haut, « Terminer »,
  15 min sans geste (012-C Q4, 2026-10-28), sortie quand l'application quitte l'écran
  (bouton marche, autre application ; un appel seulement s'il la fait quitter l'écran : seul
  `onStop` fait sortir, `MainActivity.kt` l. 255-258) ; gardée par Pascal le 2026-10-30, après
  l'explication de l'orchestrateur du 2026-10-29 (journal l. 681) ; et sortie de la vue Plant. Rappel vocal à 5 min : « mode poche actif,
  3 secondes sur volume haut pour sortir ».
  Après « Terminer », la saisie reste permise avec l'alerte « placette déjà terminée » à chaque
  geste (012-C Q6). Cette section précise l'ADR 0004 sans l'amender (décision de Pascal, 2026-10-30).

  **Micro.** Hors du mode poche, un bouton micro **tenu pour parler**, comme Marculus (décision
  de Pascal du 2026-10-28, 012-D2 décision 2) : icône du micro de Marculus, texte en description
  d'accessibilité (mission 072, PR #123, fusionnée le 2026-10-29) ; rond de 112 dp, rouge à
  l'écoute, barré mais actif si le micro ou le modèle manquent, hors de la zone qui défile
  (pied fixe debout, colonne de 128 dp à droite couché) (mission 075, réponses de Pascal Q1 à Q5
  du 2026-10-29, PR #130 fusionnée le 2026-10-30 ; 96 dp à décider après l'essai ganté). En
  mode poche il n'y a pas de bouton. La permission `RECORD_AUDIO` est demandée à l'appui sur
  « Mode poche » ou sur le micro, l'écran sous les yeux, jamais en poche (012-D2 Q6).
  **Bandeau d'écoute** « J'ÉCOUTE » : il s'affiche pendant l'écoute, puis reste **6 s** avec
  ce qui a été entendu et compris ou refusé, et **s'efface** seul, pour que « Mode poche »
  réapparaisse (décision de Pascal du 2026-10-30, mission 076, PR #132, fusionnée le
  2026-10-30 ; 6 s est plus long que l'attente du résultat final de Vosk, 5 s, pour que le
  bandeau ne revienne jamais). Il ne couvre jamais « Plant précédent » ni le numéro du plant,
  et un appui sur lui ne fait rien (décisions de Pascal du 2026-11-02, mission 083, PR #148,
  fusionnée le 2026-11-02) : debout, il part du pied, à gauche du micro, sur « Mode poche », et
  déborde vers le haut sur le bas de la zone sans rien pousser (« ÉCOUTE FERMÉE » sur deux
  lignes) ; zone défilée jusqu'en bas, pendant l'écoute et les 6 s, il peut couvrir en partie,
  jusqu'à presque entier avec une longue commande, « + Pointer », « Annuler » ou « Installer la
  dictée » (bornes figées par un test) ; couché, il est en haut de la zone, par-dessus « Mode
  poche », sur toute la largeur (colonne du micro comprise), « entendu » et « compris » en deux
  colonnes. Une glissade qui commence sur le bandeau ne fait pas défiler la zone. Les tailles en
  dp sont provisoires jusqu'à l'essai ganté.

  Dictée hors ligne à **grammaire fermée** : « sain », « atteint », « mort », « absent »,
  « non observé », « insectes », « champignon », « animaux », « climat »,
  « indéterminé », « mangé », « hauteur quarante-cinq », « suivant », « remplace »,
  « vide », « fin du vide », « annule ».
  « climat », « mangé » et « remplace » remplacent « abiotique », « abrouti » et « regarni »,
  absents du vocabulaire de `vosk-model-small-fr-0.22` (décision de Pascal du 2026-10-21,
  mission 025). « climat » et « indéterminé » mènent au même groupe DSF ; « mangé » porte
  le détail « abroutissement » sur un plant sain, atteint ou mort. Une phrase porte une
  seule commande ; « hauteur » va de 1 à 400 cm. « hauteur » dite sur un plant qui n'a pas
  encore d'état est refusée, et la voix demande l'état d'abord ; elle est acceptée sur un
  plant mort (décisions de Pascal, 2026-10-24).
  Le modèle importé n'est accepté que si sa somme SHA-256 est celle de
  `docs/dependances.md`, comparée **sans tenir compte de la casse** (décision 13 de Pascal,
  2026-10-21 ; cas DI-303).
  ([ADR 0004](adr/0004-stack-kotlin-compose-vosk.md))
* **Totaux déduits des plants** et écrits dans `controles` pour l'import 0.31.1 :
  `nb_total` (sains + atteints + morts + absents, **hors non observés et hors plants
  remplacés**), `nb_vivants` (sains + atteints : un plant atteint compte vivant, arbitrage
  de Pascal), `nb_abroutis` (vivants abroutis), `h_moy_cm`.
* **Comptages de contact** écrits dans `controles`, hors plants remplacés : `nb_plants_vivants` (plants vivants dont le
  contact est noté, au plus `nb_vivants`) et `nb_plants_concurrences` (parmi eux, ceux au contact). Rien de noté : **les
  deux colonnes vides, jamais 0**. À « Terminer », l'application **propose** un niveau d'après ces comptages : faible sous
  20 %, moyenne de 20 % à moins de 50 %, forte à partir de 50 %. Ces seuils sont une **convention de sommieR**, sans
  source publiée pour trois niveaux (critère binaire par plant : guide « Réussir la plantation forestière », 2014, p. 52),
  **à confirmer sur le terrain**. La proposition ne coche rien et ne remplace jamais le niveau saisi.
* **« Terminer » exige un état pour chaque plant actif** (décision de Pascal du 2026-11-06, mission 095) : tout plant
  de la placette, ancien ou pointé ce jour, sauf un plant remplacé par un regarni, doit avoir reçu un état (sain,
  atteint, mort, absent) ou « non observé ». Sinon « Terminer » est grisé, rien n'est écrit, et la phrase nomme les
  plants : « Plant n° 2 sans état : dire son état ou « non observé ». ». Ainsi aucun plant ne sort des totaux sans que
  l'agent l'ait décidé. Le besoin et la concurrence sont exigés de la même façon (mission 091).
* Un contrôle par placette et par jour ; on corrige le premier tant que la tournée n'est
  pas rendue.
* **Photos** (amendé le 2026-10-28, décisions de Pascal du même jour, après critique du
  `contradicteur`) : elles servent **d'abord l'agent au passage suivant**, pour retrouver la
  placette et le plant ; le gestionnaire les reçoit aussi dans sommieR.
  * **Photo de la placette** : **proposée à chaque contrôle, jamais obligatoire**. Prise à
    **5 m au sud du piquet, en visant le nord, le piquet au centre de l'image**, d'un contrôle à
    l'autre depuis le même point (convention du suivi par photo : F. C. Hall, *Photo Point
    Monitoring Handbook, Part A*, USDA Forest Service, PNW-GTR-526, 2002, p. 1 et p. 9, citées
    par le `contradicteur` ; pages à confirmer sur le PDF). Le
    viseur montre une **flèche vers le nord géographique** (comme la numérotation des plants),
    sans jamais bloquer le déclencheur, et la **photo précédente en surimpression** quand elle
    est disponible.
  * **Photo d'un plant**, facultative, quand il est difficile à retrouver : **vue plongeante,
    haut de l'image au nord**, le plant au centre avec ses voisins ; rattachée à ce plant.
  * **Retour au terrain** : tant que sommieR ne verse pas les photos dans la tournée d'aller,
    Surculus reprend celles de la tournée rendue précédente, rattachées par `placette_uuid` et
    `plant_uuid`, comme il reprend les plants (ADR 0007). Ces photos d'avant sont **en lecture
    seule** : elles servent à l'écran et ne sont **jamais réexportées** ; les lignes de
    `photos` versées par sommieR à l'aller restent telles quelles dans l'export.
  * **Fichier** : JPEG seulement, **réduit à la prise** à 2048 px de côté long, qualité 85
    (sommieR ne modifie jamais un fichier) ; nom sans nom d'agent ni de propriétaire
    (ADR 0005) : sur l'appareil `Pictures/Surculus/<code-tournée>/<photo_uuid>.jpg` (ADR 0005),
    dans l'export `DCIM/<photo_uuid>.jpg`, unique à la fusion de plusieurs opérateurs.
  * **EXIF** (repères ci-dessous) : position et heure UTC du **fix en cours** de Surculus
    (récepteur RTK s'il est branché, sinon GNSS du téléphone) seulement si ce fix a **au plus
    5 s** (règle de `visite_le`, § 5) et n'est pas une position simulée (ADR 0003, ligne « Fix ») ; sinon la photo est prise sans
    position et l'écran le dit. `DateTimeOriginal` à l'heure de Paris avec
    `OffsetTimeOriginal` (sommieR lit `DateTimeOriginal`) ; jamais `Artist` ni `Copyright`.
  * **Azimut de visée** : cap brut de la boussole du téléphone, **magnétique**, comme
    observation primaire (ADR 0003) ; la déclinaison et le modèle sont enregistrés à part. Le
    téléphone est vertical, l'axe est celui de l'objectif arrière (le calcul du pointage, à
    plat, ne vaut pas ici) ; loin de la canne et du récepteur RTK.
  * **Ordre d'écriture** : capture, réduction, EXIF, empreinte SHA-256, publication dans le
    stockage partagé ; l'empreinte entre au journal (ligne `photo`, § 5). Une photo annulée
    n'est jamais exportée.
  * **Annuler** une photo **efface son fichier** de l'appareil ; le journal garde l'empreinte et
    l'annulation. **Exception** à la règle « annuler une annulation refait » (§ 5, journal),
    conséquence de cette décision : annuler l'annulation d'une photo ne rend pas le fichier, la
    photo est signalée comme perdue.
  * **Hors du mode poche** : prendre une photo demande l'écran. Sur l'écran de prise de vue,
    **n'importe quelle touche de volume déclenche** (gants), le bouton reste à l'écran.
  * **Vie privée** : le dossier des photos de Surculus porte un fichier `.nomedia`, pour
    qu'aucune galerie ne les indexe ni ne les sauvegarde dans un nuage (ADR 0005). La consigne
    « personne dans le champ » s'affiche à la première ouverture de la prise de vue. Les photos
    entrent dans l'information des salariés que l'ADR 0005 confie à Pascal.
  * Les photos d'intervention et de vide relèvent de la tranche 3 (§ 4.6).
  Décisions de Pascal du 2026-10-28, sur les propositions de l'orchestrateur après relecture :
  point hors emprise gardé et signalé, touche de volume, fichier effacé, `.nomedia`, consigne.
* **Pas d'alerte de reprise sur une placette seule** : 10 plants donnent un taux à
  ±25 points (`protocole-constat-reprise.md`). La placette sert le suivi dans le temps et
  la localisation des pertes ; le taux de la plantation vient du § 4.4.

### 4.4 Constat de reprise en cheminement

Le constat sert d'abord **la décision de regarni du gestionnaire** (arbitrage de
Pascal) ; il ne remplace pas la réception contractuelle du chantier. Protocole détaillé :
**ADR 0002** (cemagref à deux départs par zone, trois états d'alerte).

| Type de plantation | Méthode |
|---|---|
| **À densité définitive** (peupliers, noyers, hautes tiges) ou **N ≤ 600 plants** | **Comptage en plein** de tous les plants (fascicule 34, guide 2014) : pas de marge |
| **En lignes** | **Cheminement cemagref** (diagonale, un plant sur deux, décalage d'une ligne par segment), taux de sondage **max(grille cemagref, 300/N)**, **deux départs tirés au sort dans chacune de H zones** |
| **En plein, sans lignes lisibles** | **placeaux entiers** comptés comme grappes ; sinon placettes à surface fixe et **densité de vivants à l'hectare** ; à défaut, comptage en plein |

* **Taux** : `taux = Nv × 100 / (Nv + Nm − nm)` (guide 2014), où `nm` (pertes hors
  entreprise) vaut **0 sur le téléphone** : il n'est connu qu'après la décision du
  gestionnaire dans sommieR. Le taux du téléphone est un taux brut, minorant.
* **Marge** : intervalle de confiance à **90 %**, rapport des sommes, variance entre les
  deux départs de chaque zone (environ H degrés de liberté), jamais plus étroite que la
  marge binomiale ; affichée à partir de 6 zones complètes (ADR 0002). Le taux est
  **toujours affiché avec son effectif et sa marge**.
* **Données nécessaires** : contour de la plantation, nombre de plants, écartement et
  orientation des lignes, essence par ligne si mélange, date de réception,
  cloisonnements. La tournée de sommieR 0.31.1 ne les porte pas : en tranche 2, l'agent
  les saisit (contour tracé, lignes numérotées depuis une lisière) ; à terme, sommieR
  les met dans la tournée (§ 10).
* **Calendrier** : Surculus propose le constat à partir du 1er octobre qui suit d'au
  moins 90 jours la réception (guide 2014) si la date est connue, et le signale sinon,
  sans bloquer.
* **Geste** : le cheminement est guidé à la voix (segment, ligne, plant) ; l'agent dit
  l'état de chaque plant compté aux boutons ou à la voix, sans pointer chaque plant.

### 4.5 Alertes et vides

Règles du brief (arbitrages de Pascal ; sources dans `docs/referentiels/seuils-densites.csv`) :

* **Reprise** : seuil de **80 %**, **90 %** pour les peupliers et hautes tiges
  (fascicule 34), source affichée. **Trois états** (ADR 0002) : **« sous le seuil »**
  (borne haute de l'intervalle à 90 % sous le seuil), **« au-dessus »** (borne basse
  au-dessus), **« indéterminé »** sinon, qui propose un **comptage en plein**. Un
  comptage en plein compare directement le taux au seuil.
* **Vides** : alerte si des plants morts ou absents **groupés couvrent 10 ares ou plus**,
  même si le taux moyen est bon (ITTS de l'ONF). Un sondage en lignes ne localise pas un
  vide de 10 ares (deux lignes comptées peuvent être à 30-40 m) : le vide est donc
  **tracé par l'agent** quand il le voit (« vide » ouvre le contour au GNSS, « fin du
  vide » le ferme), en cheminement comme en placette. Sur les placettes, Surculus peut
  aussi le **proposer** à partir des plants pointés morts ou absents. L'aire est calculée
  en EPSG:2154. Écrit dans la couche `vides`.
* Une alerte propose un besoin (regarni, dégagement, protection) ; elle ne décide rien.
* **Densité de vivants par essence objectif** : sortie dérivée, à l'hectare, comparable
  aux densités minimales de l'aide (`seuils-densites.csv`) ; calculée sur la surface
  plantée, hors cloisonnements si la tournée les porte.

### 4.6 Relever une intervention

1. Choisir le code dans la couche `codes` de la tournée. Le code impose la forme :
   surface, ligne ou point.
2. Tracer : marche du contour au RTK, ou dessin sur la carte ; point pour un regarni
   localisé.
3. La quantité est proposée depuis la géométrie (aire en ha, longueur en m) ; l'unité
   par défaut est la première du code.
4. Renseigner : prévu / reporté / non prévu (et `motif_ecart` hors prévu), exécution,
   intervenant, essence objectif, nombre de plants, date de réception, montant
   **facultatif** s'il est connu sur le terrain (Surculus ne calcule rien, arbitrage de
   Pascal), observations, photos.
5. Enregistrer dans `travaux_surf`, `travaux_lin` ou `travaux_pt`.

### 4.7 Installer une placette

* Point au piquet, exigé en **RTK fixe** (sinon l'application le dit et enregistre la
  précision obtenue).
* Rattachement à un suivi de son UG (`suivis`), code proposé (« P35-04 »), rayon 3,99 m
  (50 m²) par défaut, matérialisation. Ajout dans `placettes`.

### 4.8 Sauvegarder et rendre la tournée

* **Sauvegarde hors de l'appareil** (ADR 0005) : à chaque fin de placette, de constat,
  de vide ou d'intervention, et au moins toutes les N saisies ou M minutes, Surculus
  écrit un `.sursync` dans le stockage partagé et le fait sortir de l'appareil par trois
  voies automatiques : carte SD ou clé USB, téléphone du binôme, envoi quand le réseau
  passe (serveur WebDAV de l'employeur). Les photos sont écrites dès la prise. À
  l'ouverture d'une journée, Surculus signale, sans bloquer, les saisies jamais sorties.
* Vérification complète (§ 6) ; la liste des fautes renvoie à la saisie.
* Fusion des tournées de plusieurs opérateurs : `<code-tournée>-<appareil>-<horodatage>.sursync` (sans nom de propriétaire ni d'agent, ADR 0005),
  **union sur l'UUID**, idempotente, comme les `.marsync` de Marculus.
* **Format `.sursync` v2** (amendé le 2026-10-28, décision de Pascal) : ajoute le type de ligne
  `photo` et relit la v1 ; les photos ne sont pas dans le `.sursync`, elles sortent par
  l'« archive du jour » (ADR 0005). Après une restauration, une photo absente est retirée de
  l'export et signalée, sans bloquer. Le document `docs/formats/sursync-v2.md`, son schéma et ses
  fixtures sont à écrire par la mission de code ; le critère F3 de la CI compte sept couches
  ajoutées dès que l'export écrit `photos_terrain` (ADR 0007, même règle).
* **Version suivante du `.sursync` pour les contrôles sans position** (décision de Pascal du 2026-11-02, mission 085,
  « nouvelle version ») : dès que le journal écrit des valeurs v2 (`docs/formats/journal-valeurs-v2.md`), la
  sauvegarde passe à la version suivante de son format ; un Surculus ancien la refuse (`version_future`, « mettre
  l'application à jour ») au lieu de perdre sans le dire un contrôle sans position ; un Surculus à jour lit toujours
  la version précédente. **Une seule v2, partagée** (décision de Pascal du 2026-11-02, reprise 2/3, « v2 partagée ») : la même v2 porte le type `photo`
  ci-dessus et les contrôles sans position. La mission 088 a créé la v2 ([`docs/formats/sursync-v2.md`](formats/sursync-v2.md), schéma,
  fixtures) ; la partie photos reste à coder plus tard, dans le même format. Voir la fiche
  `pilotage/missions/085-ouvrir-sans-position-adr-et-spec.md`, « Reprise ».
* Export `<tournée>.zip` : `travaux.gpkg` complété, `DCIM/`. La tournée passe *rendue*
  et reste consultable. ([format d'échange](formats/sursync-v2.md), qui relit la [v1](formats/sursync-v1.md) ; la fusion relève de l'ADR 0006, réservée et non écrite, voir [l'index](adr/README.md))

## 5. Modèle de données

Le contrat est le `travaux.gpkg` de sommieR 0.31.1, en EPSG:2154. Surculus n'en renomme
rien.

| Couche | Sens | Champs utilisés |
|---|---|---|
| `foret`, `ug`, `parcelles` | aller | `nom` ; `numero` ; `reference`, `designation` |
| `codes` | aller | `code`, `libelle`, `unites`, `formes` |
| `suivis` | aller | `id`, `libelle`, `ug` |
| `placettes` | aller, retour en ajout | `uuid`, `code_placette`, `travaux_id`, `rayon_m`, `materialisation`, `ug`, `etat_suivi`, `dernier_controle`, `dernier_besoin` |
| `travaux_surf`, `travaux_lin`, `travaux_pt` | retour | `uuid`, `code_travaux`, `nature_travaux`, `annee`, `quantite`, `unite`, `nb_plants`, `montant_eur`, `modalite`, `essence_objectif`, `execution`, `intervenant`, `prevu`, `motif_ecart`, `date_reception`, `visite_le`, `operateur`, `precision_m`, `source_gnss`, `observations` |
| `controles` | retour | `uuid`, `placette_uuid`, `nb_total`, `nb_vivants`, `h_moy_cm`, `nb_abroutis`, `nb_plants_vivants`, `nb_plants_concurrences`, `concurrence`, `besoin`, `visite_le`, `operateur`, `observations` |
| `photos` + `DCIM/` | retour | `uuid`, `constat_uuid`, `fichier`, `prise_le` ; une photo de placette ou de plant a pour `constat_uuid` l'`uuid` du contrôle (`controles`), que l'import 0.31.1 relie à ses photos (`R/travaux_qfield.R`, `controler_photos_constat` et `deposer_photos_constat` de `R/qfield.R`). Pour les lignes **ajoutées par Surculus**, l'export n'écrit **jamais** une ligne sans `constat_uuid`, ni une photo dont le contrôle n'est pas exporté ou qui est annulée : une ligne orpheline fait refuser toute la tournée, une photo d'un contrôle absent est perdue sans message ; les lignes d'aller ne sont jamais retirées (critère F2, ADR 0007) (amendé le 2026-10-28) |

**Couches ajoutées par Surculus**, écrites dès la tranche 1 et **ignorées par l'import
0.31.1** tant que sommieR ne les lit pas (briefs `vers-sommier` à mettre à jour) :

| Couche | Géométrie | Champs |
|---|---|---|
| `plants` | POINT (dérivé) | `uuid`, `placette_uuid`, `numero`, `essence` (code ONF, `essences.csv`), `regarni` (bool), `remplace_uuid`, `pointe_le`, `distance_m` (horizontale), `azimut_mag` et `unite_azimut` (deg, gr) bruts, `declinaison_deg`, `convergence_deg`, `azimut_geo_deg`, `modele_geomagnetique`, `methode_pointage` (texte, valeurs **de sommieR** : `relatif_boussole`, `relatif_saisie`, `gnss_plant`, `construit` ; l'export écrit `relatif_boussole` quand `source_azimut` du journal est `boussole_telephone`, `relatif_saisie` quand il est `saisie`, et rien (NULL) si la source est inconnue (décision de Pascal du 2026-12-01 : on ne devine pas) ; il n'écrit jamais `gnss_plant` ni `construit` ; une valeur déjà présente dans le fichier pour un plant venu de l'aller est conservée telle quelle) (amendé le 2026-12-01) |
| `positions_controles` | POINT, ou **NULL** pour un contrôle sans position mesurée (jamais un POINT EMPTY) | **une ligne par contrôle** ; `controle_uuid`, position GNSS **mesurée** (moyennée), `precision_m` (**NULL** sans position mesurée, jamais 0), `source_gnss`, `referentiel_source`, `simulee` (bool), `rattache_par_identite` (bool : le code lu a désigné la placette, la position mesurée ne l'a pas fait ; vrai au-delà de 15 m et vrai sans position mesurée), `sans_position_mesuree` (bool, ajouté le 2026-11-02 : vrai quand aucun fix n'a été reçu et que le contrôle a été ouvert sur le code lu ; la ligne de `controles` porte alors la position du piquet ; `source_gnss`, `referentiel_source` et `simulee` d'une ligne sans position mesurée : **NULL**, `sans_position_mesuree` porte seul l'information : choix de format du `relecteur` de la PR #150, non tranché par Pascal). Écart : le scénario Couchey de la CI d'import n'écrit aujourd'hui aucune ligne pour P35-02 « sans mesure » (ADR 0003, amendement du 2026-11-02, à reprendre par la 086). Tranché le 2026-11-02 par Pascal (« en faire le cas sans position ») et codé par la 087 : P35-02 a sa ligne à géométrie NULL, vérifiée par F4 (ADR 0007). Décisions de Pascal du 2026-11-02, sources (Darwin Core, QField, GeoPackage 1.3) : ADR 0003, amendement du 2026-11-02 |
| `etats_plants` | — | `uuid`, `controle_uuid`, `plant_uuid`, `etat` (sain, atteint, mort, absent, ou `non_observe` : absence de mesure, hors totaux), `cause_groupe` (entomologique, pathologique, animaux, abiotique_complexe_indetermine), `cause_detail`, `hauteur_cm`. **Un état d'aller** (écrit par sommieR : son `controle_uuid` ne mène à aucune ligne de `controles`, couche « retour » seulement) est **antérieur à tout état saisi dans la tournée**, quel que soit l'ordre des lignes ; l'`uuid` d'un état d'aller est **opaque** : dérivé (md5), il n'est ni ordonné ni contrôlé comme un v7, sa forme n'est pas contrôlée à la lecture (amendé le 2026-12-01) |
| `constats_reprise` | POLYGON (surface constatée) | `uuid`, `methode` (plein, cemagref, grappes), `pas_lignes`, `departs` (les deux départs tirés), `essence`, `nb_plants_chantier`, `nb_sains`, `nb_atteints`, `nb_morts`, `nb_absents`, `taux_brut_pct`, `ic_bas_pct`, `ic_haut_pct`, `seuil_pct`, `seuil_source`, `alerte` (bool), `visite_le`, `operateur` |
| `vides` | POLYGON | `uuid`, `constat_uuid` ou `placette_uuid`, `surface_are`, `origine` (trace, propose), `visite_le`, `operateur` |
| `projet` | — | `nom`, `foret`, `operateur`, `prepare_le`, `version_sommier`, `version_surculus` |
| `photos_terrain` | POINT, dans le repère de la tournée lu dans `gpkg_spatial_ref_sys` (EPSG:2154 aujourd'hui, ADR 0007), converti comme les autres points (§ 3) (position du fix, s'il a au plus 5 s, n'est pas simulé et tombe en France ; sinon pas de point) | `photo_uuid` (= `photos.uuid`), `sujet` (`placette`, `plant`), `placette_uuid`, `plant_uuid` (sujet `plant`), `azimut_visee_mag_deg`, `declinaison_deg`, `modele_geomagnetique`, `precision_m`, `source_gnss`, `referentiel_source` (`RGF93`, `WGS84`, comme `positions_controles`), `age_fix_ms`, `simulee` (bool), `sha256` (amendé le 2026-10-28) |

> **Note du 2026-12-01 — plants écrits à l'aller par sommieR** (mission 134 de `nemetonplateforme`, brief traité
> `sommieR/specs/brief-surculus-plants-aller.md`, mission 079 de sommieR, issue surculus#185). Trois décisions de Pascal, du 2026-12-01 :
> 1. **`methode_pointage`** est adoptée dans `plants` (option A), avec les quatre valeurs de sommieR (`SOMMIER_METHODES_POINTAGE`) ; Surculus n'en crée pas d'autre et n'écrit que `relatif_boussole` et `relatif_saisie`.
> 2. **Un état d'aller sans contrôle** dans `controles` est antérieur à tout état saisi dans la tournée (option B) ; `controles` reste « retour » seulement. Le code ne dépend plus de l'ordre de lecture.
> 3. **L'`uuid` d'un état d'aller est opaque** (option A) : sommieR le dérive d'un md5, Surculus n'en contrôle ni la version ni l'ordre.
>
> Aucun code à changer côté sommieR, un commentaire à corriger (`R/registre6.R:176-181`) : réponse dans `pilotage/briefs/vers-sommier/2026-12-01-plants-aller-reponse.md`.
>
> Limites dites franchement :
> - La règle de l'état d'aller le plus ancien est une **garde** : elle ne change le résultat que pour un contrôle de tournée sans `visite_le`. Elle n'a pas été éprouvée sur un vrai fichier de sommieR (Pascal, 2026-12-01 : la garde suffit pour l'instant).
> - Une tournée rendue avant cette mission, puis réexportée, garde `methode_pointage` vide, sans avertissement : la valeur n'est pas reconstituée après coup (décision de Pascal, 2026-12-01).

En aller, la tournée 0.31.1 ne porte ni le contour des plantations à constater, ni leur
nombre de plants, leurs lignes, leur date de réception ou leurs cloisonnements
(`travaux_surf` est en retour seulement) : voir § 4.4 et § 10.

Les totaux de `controles` restent écrits : un import 0.31.1 relit la tournée comme
aujourd'hui. `nb_plants_vivants` et `nb_plants_concurrences` (entiers, facultatifs ; lus par sommieR 2026.11.2) sont
ajoutés à la couche `controles` si la tournée ne les a pas : une tournée sans ces colonnes reste lisible.

### Écriture de l'export (mission 006, ADR 0007 et 0011)

Décisions de Pascal du 2026-10-17 (plan de la mission 006, ADR 0011 et relecture de la PR n° 34),
reportées dans `pilotage/briefs/vers-sommier/2026-10-15-travaux-2-plants.md` : les types, `departs`,
`modele_geomagnetique`, `projet`, le zip à plat, la double règle du jour et `visite_le`.
Les choix **techniques du `dev`** (non tranchés par Pascal, à relire) sont signalés « (choix du
`dev`) » : valeurs permises, liste des refus, déterminisme, rejouabilité.

- **Types** des couches ajoutées, par anticipation sur sommieR : `TEXT` (identifiants, codes,
  textes), `INTEGER` (numéros, effectifs, hauteurs), `REAL` (mesures en mètres, degrés,
  pourcents, ares), `BOOLEAN` (0 ou 1), `DATETIME` (ISO 8601 en UTC, millisecondes, « Z », comme
  GDAL). Clé primaire `fid INTEGER PRIMARY KEY AUTOINCREMENT`, géométrie dans `geom`, repère
  du fichier. Tout identifiant est un UUID **en minuscules** (décision de Pascal : l'import de sommieR teste
  `MOTIF_UUID` sur la valeur brute, `R/travaux_qfield.R` l. 350, 382 et 401).
- **`departs`** : un tableau JSON dans un `TEXT` (le contenu des éléments reste à fixer avec le
  protocole du constat de reprise, § 4.4 et ADR 0002).
- **`modele_geomagnetique`** : `WMM2025`, écrit avec chaque plant.
- **`projet`** : une seule ligne, qui porte la **version unique** du fichier. Les champs que
  sommieR doit écrire (`nom`, `foret`, `prepare_le`, `version_sommier`) sont **laissés vides**
  par Surculus tant que la tournée 0.31.1 ne les porte pas, et ne sont jamais écrasés ensuite ;
  Surculus écrit `operateur` et `version_surculus` (la version unique). Un lecteur lit par nom
  de colonne : un fichier plus récent, qui a des champs en plus, se lit en les ignorant.
- **Valeurs permises** (choix du `dev`) (`etat`, `cause_groupe`, `unite_azimut`, `methode`, `origine`) : extension
  Schema de GeoPackage (`gpkg_data_columns`, `gpkg_data_column_constraints`, type `enum`),
  tirées des enums de `:core` et de `docs/referentiels/etats-plants.yaml`, jamais recopiées.
- **Repère** (décision de Pascal, ADR 0003 et 0011) : lu dans `gpkg_spatial_ref_sys` (code EPSG de `organization_coordsys_id`), pour
  `gpkg_contents` comme pour `gpkg_geometry_columns` ; un fichier qui mêle 2154 et 9794 est
  refusé, et un plant dérivé dans l'autre repère que le fichier aussi.
- **Tout ou rien** (choix du `dev`) : un export refusé n'écrit aucun fichier. Les motifs sont des codes
  stables, les mêmes dans le code, la spec et `fixtures/acceptation-export/` (choix du `dev`) : `uuid_invalide`,
  `uuid_en_double`, `melange_reperes`, `hors_france`, `hors_referentiel`, `controle_en_double`, `jour_incoherent`.
  Sont des **décisions de Pascal du 2026-10-17** (journal, PR n° 37) : `uuid_invalide` (UUID refusé tel quel,
  majuscules et espaces compris, sans normalisation), `controle_en_double`, `jour_incoherent` et `hors_referentiel`
  (état, cause ou essence hors référentiel, **et code travaux absent de la couche `codes` de la tournée**). Refus : point hors de France (avec
  signalement d'axes inversés), hors de l'emprise de la forêt, placette inconnue, totaux qui ne
  concordent pas avec les états, UUID en double ou en majuscules, numéro de plant déjà pris,
  essence absente de `essences.csv`, deux contrôles d'une même placette le même jour.
- **Un contrôle par placette et par jour, deux fois** (décision de Pascal) : le jour civil
  Europe/Paris (ADR 0005) **et** le jour UTC, parce que `sommier_importer_qfield_travaux()` lit `visite_le` en UTC et
  refuse la tournée entière si deux contrôles d'une même placette tombent le même jour UTC.
  Entre minuit et 2 h du matin à Paris, les deux jours diffèrent : l'export refuse plutôt que
  de laisser l'import refuser toute la tournée au bureau. La règle UTC tombera quand sommieR
  alignera son import sur le jour civil (demande au brief vers sommieR). Le jour civil est
  **calculé par le journal** (mission 008) et fourni par l'appelant (`ControleSaisi.jour`) :
  l'export le reprend sans le recalculer ; les contrôles déjà présents dans la tournée sont
  confrontés aux deux jours.
- **`visite_le`** (décision de Pascal) : l'instant du journal, soit l'heure GNSS si le fix a au
  plus 5 s, sinon l'heure du téléphone. L'export l'écrit tel quel.
- **Déterministe** (choix du `dev`) : à état égal, deux exports ont le même contenu (lignes rangées par
  identifiant, jamais par ordre de saisie ; horloge injectée dans `gpkg_contents.last_change`).
  Les tests comparent par le contenu, jamais par empreinte du fichier (ADR 0011).
- **Rejouable** (choix du `dev`) : exporter à partir d'un export déjà fait ignore les lignes présentes à
  l'identique ; un même UUID avec un contenu différent est refusé.

### Journal des saisies (sur l'appareil, ADR 0005)

Chaque geste est une ligne ajoutée au journal, jamais modifiée (arbitrage de Pascal du
2026-10-17, plan de la mission 008) :

**Tournée de la ligne** (décision de Pascal, 2026-10-21, mission 031) : chaque ligne porte `code_tournee`, le code de
la tournée à laquelle appartient la saisie (le même code que celui du fichier de la tournée). La valeur `''` désigne
une ligne **non rattachée** : celles qui existaient avant la version 3 de la base. Elles restent au journal, sans
perte, ne sont rattachées à aucune tournée par supposition et n'entrent dans aucune sauvegarde. Une ligne reçue dont
l'`uuid` existe déjà avec une autre tournée est un contenu différent (`uuid_contenu_different`). **État par tournée** (décision de Pascal, 2026-10-21, mission 032) : la clé de projection est (`code_tournee`, `objet_uuid`, `type`).
L'état courant d'un plant se calcule par tournée ; chaque tournée part de ce que sommieR livre dans son `travaux.gpkg`
(le journal ne porte que les saisies), et le journal d'une autre tournée n'influe jamais. Une saisie ou une annulation dont
`remplace_uuid` désigne une ligne d'une autre tournée ne remplace ni n'annule rien : elle est gardée, tête de sa propre clé,
avec l'anomalie `remplace_autre_tournee`. Les lignes non rattachées (`''`) forment leur propre état. **Tournée obligatoire** :
`saisir` refuse un code de tournée vide (`recevoir` garde les lignes anciennes). La sauvegarde et la restauration (§ 4.8) ne portent que sur une
tournée. Dans le fichier `.sursync`, la tournée n'est écrite qu'une fois, dans l'en-tête ; les saisies n'en portent pas (`docs/formats/sursync-v1.md`).

| `type` | Objet (`objet_uuid`) | Ce que porte `valeur` |
|---|---|---|
| `controle` | le contrôle | placette, jour civil, opérateur ; positions du contrôle et mesurée, rattachement par identité. Format des valeurs : `docs/formats/journal-valeurs-v1.md`, et **v2** (`docs/formats/journal-valeurs-v2.md`, 2026-11-02) qui admet l'absence de position mesurée quand `sans_position_mesuree` est vrai ; Surculus relit toujours le v1 |
| `pointage` | le plant | observation brute (distance horizontale, azimut saisi et unité) et termes dérivés (déclinaison, convergence, position, EPSG) |
| `etat` | la ligne de `etats_plants` | contrôle, plant, état, cause, détail, hauteur |
| `photo` | la photo | contrôle, sujet (placette ou plant), plant, fichier, empreinte SHA-256 du fichier publié, heure de prise, position et précision du fix (ou son absence), source GNSS, âge du fix, azimut de visée magnétique, déclinaison. Type ajouté par le format **`.sursync` v2**, qui relit la v1 (amendé le 2026-10-28) |
| `annulation` | l'objet de la ligne annulée | rien ; `remplace_uuid` désigne la ligne annulée |
| `saut_horloge` | l'appareil | écart mesuré, heure avant et après |

- L'état courant d'un (objet, type) suit le lien `remplace_uuid`, pas l'heure : deux têtes
  actives sont **signalées comme conflit**.
- Annuler, c'est défaire : la valeur remplacée redevient courante ; annuler une annulation
  refait.
- L'heure brute n'est jamais réécrite. Un saut d'horloge de plus de 60 s, mesuré sur
  l'horloge monotone dans un même démarrage, est noté. Le jour civil d'un contrôle se
  calcule sur l'heure GNSS quand le fix a au plus 5 s au moment de la saisie (âge mesuré sur
  l'horloge monotone, enregistré avec la ligne), sinon sur l'heure du téléphone.
- Une annulation agit sur la clé (objet, type) de la ligne annulée.
- Un `remplace_uuid` inconnu : la ligne est gardée comme tête, avec une anomalie signalée.
- En conflit, la valeur montrée est la dernière selon l'ordre total, avec le drapeau
  « conflit » et la liste des têtes ; un conflit se résout en annulant l'une des têtes.
- Une ligne reçue deux fois à l'identique est ignorée ; le même `uuid` avec deux contenus
  différents : **les deux versions sont refusées** et l'anomalie est signalée, pour que le
  résultat ne dépende pas de l'ordre d'arrivée.
- Un saut d'horloge est noté au-delà de 60 s **strictement**, dans les deux sens, entre deux
  lignes consécutives (rangées par `sequence`) d'un même appareil et d'un même démarrage ;
  `saut_horloge` note l'heure brute de la ligne précédente et de la ligne courante.
- Un fix GNSS d'âge négatif (postérieur à la saisie) est ignoré : le jour civil se calcule
  alors sur l'heure du téléphone.
- Une saisie dont `remplace_uuid` désigne une ligne d'un **autre objet** ne la remplace pas : la
  ligne désignée garde sa valeur, la saisie devient tête de sa propre clé, et l'anomalie
  `remplace_autre_objet` est rattachée à cette clé (même traitement qu'un remplacement inconnu).
  Une annulation dont l'objet diffère de celui de la ligne qu'elle désigne n'annule rien : la ligne
  désignée garde sa valeur, et l'anomalie `remplace_autre_objet` est rattachée à la clé (objet
  déclaré, `annulation`). Quand l'objet et le type diffèrent tous les deux, seule
  `remplace_autre_objet` est signalée.
- Une saisie de type X dont `remplace_uuid` désigne une ligne de type Y du même objet ne la
  remplace pas : la clé Y garde sa valeur, la saisie est tête de (objet, X), et l'anomalie
  `remplace_autre_type` est rattachée à cette clé.
- Une saisie ou une annulation dont `remplace_uuid` désigne une ligne d'une **autre tournée** ne
  remplace ni n'annule rien : la ligne désignée garde sa valeur, la saisie est tête de sa propre
  clé (tournée, objet, type), et l'anomalie `remplace_autre_tournee` lui est rattachée.
- Quand plusieurs différences coexistent entre la saisie et la ligne désignée, **une seule**
  anomalie est signalée, dans l'ordre : `remplace_autre_objet`, puis `remplace_autre_tournee`,
  puis `remplace_autre_type` (décision de Pascal, 2026-10-21).
- Les lignes sans tournée (`code_tournee = ''`) forment leur **propre état**, séparé de toutes
  les tournées : elles ne contaminent aucune tournée et aucune tournée ne les modifie
  (décision de Pascal, 2026-10-21).
- Une anomalie de remplacement (`remplace_autre_objet`, `remplace_autre_tournee`,
  `remplace_autre_type`, `remplace_inconnu`) disparaît quand la saisie anormale est corrigée par une correction normale : la nouvelle tête
  ne porte plus d'anomalie, et l'erreur reste tracée au journal.
- Annuler une racine, c'est-à-dire la seule saisie d'une clé, ne laisse aucune valeur
  courante (confirmé par Pascal).

(Arbitrages de Pascal du 2026-10-17, mission 019, et décisions de Pascal du 2026-10-17 sur
`remplace_autre_objet`, `remplace_autre_type` et la disparition des anomalies corrigées, relecture de la PR n° 35 ; décisions de format de l'orchestrateur.)

## 6. Règles vérifiées sur le téléphone

Chaque règle a un cas dans `fixtures/regles/`, rejoué en R dans sommieR et en Kotlin
dans Surculus.

| Règle | Origine | Tranche |
|---|---|---|
| Contrôle rattaché à une placette à 15 m au plus, borne incluse (`distances <= 15`, `R/travaux_qfield.R` l. 303 ; l'import ne l'applique qu'aux contrôles sans `placette_uuid`, l. 296-305 : ADR 0003, correction du 2026-11-02) ; code de piquet confirmé mais inconnu de la tournée refusé | sommieR 0.31.0 | 1 |
| Un contrôle par placette et par jour | sommieR 0.28.0 | 1 |
| `nb_vivants` ≤ `nb_total`, `nb_abroutis` ≤ `nb_vivants` | sommieR 0.28.0 | 1 |
| Totaux du contrôle = décompte des états des plants (vivants = sains + atteints ; non observés et plants remplacés exclus) | Surculus | 1 |
| Un regarni remplace exactement un plant mort ou absent de la même placette (`remplace_uuid` obligatoire) ; le plant remplacé compte dans le contrôle où il est vu mort ou absent, puis sort des contrôles suivants | Surculus | 1 |
| Un plant appartient à une seule placette et garde son UUID ; un UUID de plant en double est refusé | Surculus | 1 |
| Numérotation de Groma sans masquage (les plants n'ont pas de diamètre) ; un plant pointé après coup prend le numéro suivant le plus grand déjà donné, sans renuméroter ; pente ≥ 90° refusée ; date hors validité du WMM2025 (après le 31/12/2029) refusée | Surculus | 1 |
| États et causes uniquement ceux de `etats-plants.yaml` ; une cause sur un plant sain ou absent est refusée | Surculus | 1 |
| Une photo prise dans la tournée est rattachée à un contrôle exporté de la tournée ; une photo de plant, à un plant de la même placette ; JPEG ; son fichier existe et son empreinte SHA-256 est celle du journal, sinon (photo perdue après une restauration) elle est **retirée de l'export et signalée, sans bloquer** (ADR 0005) ; la position relue dans l'EXIF par un lecteur indépendant de l'écrivain tombe en France, références `E`/`W` comprises (Brest), et une inversion (lat, lon) est détectée (placette en Somalie) (amendé le 2026-10-28) | Surculus ; fichier présent : sommieR 0.31.1 (`controler_photos_constat`) | 1 |
| `h_moy_cm` = moyenne des hauteurs des plants vivants (sains + atteints) mesurés, arrondie à l'entier le plus proche, **demi vers le haut** (42,5 → 43 ; en R, `floor(x + 0.5)`, pas `round()`) (sommieR exige un entier, `R/registre6.R` l. 174) ; absent si aucune hauteur ; `hauteur_cm` entier strictement positif | Surculus | 1 |
| `cause_detail` libre, seule constante reconnue « abroutissement » ; détail refusé sur un plant absent ou non observé, permis seul (sans cause) sur un atteint ou un mort ; sur un plant sain, seul « abroutissement » est permis (arbitrage de Pascal du 2026-10-16, mission 002 ; dictée : décision 4 du 2026-10-21) | Surculus | 1 |
| Un plant « non observé » ne porte aucune mesure (hauteur, cause, détail) ; hauteur refusée sur un plant absent ; un seul état par plant dans un contrôle ; numéro déjà pris dans la placette refusé (comme `sommier_pointer_plant`) | Surculus | 1 |
| Plant pointé au-delà du rayon de sa placette (+ 0,10 m) : alerte et confirmation de l'agent, non refusé | Surculus | 1 |
| Numéros provisoires pendant le premier contrôle, figés à sa clôture ; « un contrôle par jour » = (placette, jour civil Europe/Paris) dans une tournée ; le code lu l'emporte sur le GNSS, « rattaché par identité » seulement au-delà de 15 m, ou sans position mesurée (2026-11-02) | Surculus | 1 |
| **Ouvrir sans position** (décisions de Pascal du 2026-11-02, ADR 0003, amendement du 2026-11-02, § 4.3) : proposé seulement après **30 s** sans aucun fix (**provisoire**), récepteur actif, localisation et permission accordées ; localisation coupée ou permission refusée : demande de l'activer, pas d'ouverture ; **code lu connu de la tournée exigé**, sans code rien ne s'ouvre (refus `code_requis`, bouton grisé, décision de Pascal du 2026-11-03) ; placette affichée à confirmer avant d'ouvrir ; position du contrôle = position du piquet créée par sommieR, aucune position mesurée ; un fix reçu, même unique, médiocre ou simulé, suit la règle des 15 m ; fix hors de France refusé (« position aberrante : couper puis rallumer la localisation »), refus écrit au journal technique, pas au journal des saisies ; fix reçu après l'ouverture sans position : ignoré, le contrôle reste sans position mesurée jusqu'à « Terminer » ; installation d'une placette sans position refusée | Surculus | 1 |
| **Code présent dans plusieurs UG** : la position tranche (une seule placette de ce code à 15 m au plus : c'est elle) ; sinon, ou sans position, l'agent choisit l'UG ; jamais le premier trouvé (décisions de Pascal du 2026-11-02) | Surculus | 1 |
| Export d'un contrôle sans position mesurée : une ligne de `positions_controles`, géométrie **NULL** (pas un POINT EMPTY), `precision_m` NULL, `sans_position_mesuree` vrai, `rattache_par_identite` vrai ; `controles` à la position du piquet ; `source_gnss`, `referentiel_source`, `simulee` NULL (choix de format) ; journal v2 relu après redémarrage, v1 toujours relu ; `.sursync` de la version suivante refusé par un lecteur ancien, version précédente toujours lue (décisions de Pascal du 2026-11-02) | Surculus | 1 |
| Pente acceptée dans ]−90°, 90°[ ; pas de correction du facteur d'échelle Lambert-93 (erreur < 3 cm à 30 m) | Surculus | 1 |
| Unités de la boussole (degrés ou grades) et de la pente (% ou degrés) déclarées à l'ouverture de la tournée ; azimut saisi refusé hors [0, 360[ ou [0, 400[ avant normalisation | ADR 0003 | 1 |
| Tout point écrit tombe dans l'emprise de la forêt et en France ; azimut dans [0, 360[ ; déclinaison et convergence enregistrées. Exception (amendé le 2026-10-28) : un point de `photos_terrain` hors de l'emprise de la forêt est gardé et signalé (le fix du téléphone peut errer de plusieurs dizaines de mètres sous couvert, ADR 0003) ; hors de France, aucun point n'est écrit et la photo est signalée | `CLAUDE.md` | 1 |
| L'export refuse (`uuid_invalide`) tout identifiant (contrôle, plant, placette, travail) qui n'est pas un UUID en minuscules, **tel quel** : majuscules ou espaces autour sont refusés, jamais normalisés (l'import de sommieR teste la valeur brute) | décision de Pascal du 2026-10-17 | 1 |
| L'export refuse (`hors_referentiel`) une saisie dont le `code_travaux` est absent de la couche `codes` de la tournée ; il n'embarque aucune liste de codes | décision de Pascal du 2026-10-17 | 1 |
| L'export refuse (`jour_incoherent`) un contrôle dont le jour civil fourni par le journal contredit le jour de Paris de `visite_le` ; il ne corrige pas en silence | décision de Pascal du 2026-10-17 | 1 |
| L'export ne fusionne jamais deux contrôles : deux contrôles d'une même placette qui partagent le jour de Paris **ou** le jour UTC sont refusés (`controle_en_double`) ; la correction d'un contrôle du même jour se fait en amont, dans le journal et le domaine | décision de Pascal du 2026-10-17 | 1 |
| Alerte de reprise quand le seuil (80 % ou 90 % selon l'essence) est au-dessus de l'intervalle de confiance | brief | 2 |
| Vide ≥ 10 ares signalé | brief | 2 |
| Le code admet la forme tracée ; l'unité est l'une de celles du code | sommieR 0.28.0 | 3 |
| `motif_ecart` obligatoire si non prévu | sommieR 0.28.0 | 3 |
| Une placette suit des travaux connus de son UG ; code unique dans l'UG | sommieR 0.28.0 | 4 |

## 7. Tranches et critères d'acceptation

| # | Contenu | Critère d'acceptation |
|---|---|---|
| 0 | Socle : squelette, CI, APK de debug, `.claude/test-command` | CI verte sur un squelette ; un test « placette en France » vert |
| 1 | Ouvrir une tournée, carte, guidage, **contrôle de placette fixe** complet (plants pointés, états et causes, non observé, regarnis, boutons de volume, dictée, totaux, refus), sauvegarde du journal, export `.zip`. Comprend l'extraction du transport Bluetooth et du service RTK de l'application Groma (absents de `groma-core`) | (a) la tournée rendue passe `sommier_importer_qfield_travaux()` (sommieR 0.31.1, démo Couchey) sans faute — **CI** ; (b) les règles du § 6 ont chacune un cas de `fixtures/regles/` vert — **CI**, cas écrits par le **`testeur`** ; (c) **signe du brief** : placette déjà pointée contrôlée en **moins de 10 minutes**, médiane sur au moins 10 placettes, mesurée par l'horodatage de l'application depuis l'entrée dans le cercle de 30 m ; le premier passage est chronométré sans cible — **Pascal** ; (d) **essai terrain, automne 2026** : deux opérateurs, mêmes placettes, même jour, **deux tournées séparées, jamais fusionnées** ; plants pointés qui coïncident **à 0,5 m près** et taux égaux entre eux et au comptage de Pascal — **Pascal**. Risque de **retard** : la tranche 0 n'existe pas encore et la notation d'automne finit en novembre ; Pascal maintient l'automne 2026, avec **repli sur un essai réduit** (une placette, un opérateur) si l'écran de contrôle n'est prêt qu'à la fin de la saison |
| 2 | **Constat en cheminement** (plein, cemagref, grappes), alertes de reprise et de vides, densité par essence | sur une plantation réelle, le taux de Surculus **± sa marge** contient le taux d'un **comptage en plein** de la même plantation — **Pascal** ; un vide de 10 ares tracé est signalé — **`testeur`** ; dépend des **codes des essences** (§ 9) |
| 3 | Relevé des interventions (tracé RTK, quantité, prévu / motif) | une plantation tracée s'importe avec sa surface ; un écart sans motif est refusé sur le téléphone |
| 4 | Installation de placette, fusion multi-opérateurs `.sursync` | deux opérateurs sur la même tournée : fusion idempotente, import sans doublon |
| 5 | Plants, constats et vides lus par sommieR (après ses briefs) ; suivi d'un passage à l'autre | printemps 2027 : les plants d'une placette contrôlée deux fois gardent leur UUID et leur numéro |

## 8. Hors périmètre

La programmation des travaux et le chantier (fiche, déclaration, facturation), les
calculs du bilan (dans sommieR), la décision « hors entreprise » (dans sommieR), le
choix de la nomenclature des codes travaux (dans sommieR), le martelage (Marculus),
l'inventaire (Groma), le prévu de nemetonshiny (après la tranche 1). Surculus n'écrit
jamais dans la base de sommieR.

## 9. Besoins en référentiels

| Besoin | État | Qui |
|---|---|---|
| États et causes des plants | acquis : `etats-plants.yaml` | — |
| Protocoles de constat de reprise | acquis : `protocole-constat-reprise.md` | — |
| Seuils et densités minimales | acquis : `seuils-densites.csv` ; **pages du fascicule 34 à revérifier** | Pascal |
| Table de correspondance des codes travaux | proposée : `operations-plantation.csv`, `codes-taches-onf.csv`, `codes-teck-onf.csv` ; **à porter dans sommieR** | Pascal |
| Codes des essences | acquis : `essences.csv`, **codes ONF à 3 caractères** (arbitrage de Pascal), correspondance IGN ; seuil à **90 %** pour tous les peupliers et pour toute plantation marquée **« haute tige »** (case de l'agent ou de la tournée), 80 % sinon, noyers compris | — |
| Modèle géomagnétique hors ligne (déclinaison) | acquis : `modele-geomagnetique.md` ; **`WMM.COF` de NCEI** (domaine public selon NCEI), `Declinaison.kt` **copié de Groma** dans `:core` (arbitrage de Pascal du 2026-10-16, mission 005), coefficients identiques à l'archive NCEI, 100 valeurs de test officielles, dates hors validité refusées (arbitrage de Pascal) ; mise à jour avant fin 2029 | — |
| Référentiel des positions Centipède (version de RGF93) | `referentiel-centipede.md` : RGF93, version non écrite (Centipède recommande EPSG:4171, v1) ; **question à poser à Centipède** et contrôle sur une borne géodésique à fiche publiée | Pascal |

## 10. Questions ouvertes

1. **Matériel de pointage** des plants sans RTK fixe (Pascal). *Tranchée le 2026-10-27 : boussole du
   téléphone, distance tapée, clavier en secours ; essai en forêt contre une boussole de visée à faire.*
2. **Plantation d'essai** pour l'automne 2026 (Pascal) et **successeur** (Pascal).
3. **Coût** : surfaces plantées par an, prix d'un regarni, temps de ressaisie (Pascal).
4. **Plantations à constater** : sommieR met-il dans la tournée leur contour, leur nombre
   de plants, leurs lignes (écartement, orientation, essence), leur date de réception et
   leurs cloisonnements ? À ajouter au brief `vers-sommier`.
5. **Bibliothèques communes** : forme et calendrier de l'extraction (Marculus et Groma
   sont sous GPL-3.0-or-later). *Ajouté le 2026-10-22 : le style commun est traité par l'[ADR 0008](adr/0008-bibliotheques-communes.md) (acceptée le 2026-10-23) ; les autres briques attendent une ADR ultérieure, après l'essai d'automne.*
6. **Identifiant d'application** : `io.github.pobsteta.surculus` ou `fr.nemeton.surculus`.
   *Ajouté le 2026-10-22 : tranchée par l'[ADR 0004](adr/0004-stack-kotlin-compose-vosk.md) (`io.github.pobsteta.surculus`).*
7. **Briefs vers sommieR** à mettre à jour : nouvelles couches (`etats_plants` avec
   états du DSF et `non_observe`, `constats_reprise`, `vides`), décision « hors
   entreprise », table de correspondance des codes, `montant_eur` facultatif.
8. **Unité des boussoles** (degrés ou grades) et **temps réel de pointage** d'un plant :
   à mesurer au premier essai.
9. **Emprise de la France** : le test « placette en France » utilise le rectangle du domaine d'usage EPSG:2154 ; un contour officiel (ADMIN-EXPRESS de l'IGN) serait un nouveau référentiel, à décider (Pascal).
10. **Photos** (2026-10-28) : relire la présentation GÉOPOS de l'IGN (écart ETRS89 / ITRF) et
   les p. 1 et 9 de PNW-GTR-526 ; chercher un protocole français publié de photo de placette
   (DSF, INRAE, ONF) ; mesurer sur appareil l'axe de la boussole tenu vertical, le masquage de
   la position par MediaStore (`ACCESS_MEDIA_LOCATION`), le poids réel des photos, et le
   `.nomedia` face au stockage MediaStore de l'ADR 0005 (création sous le stockage limité,
   relecture après réinstallation, effacement d'une photo annulée).
