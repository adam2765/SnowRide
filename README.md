# SnowRide

**SnowRide** est un projet de **théorie des graphes** réalisé en **Java** dans le cadre du
semestre 1 de la 2ᵉ année du cycle ingénieur (**ECE ING2**, 2026-2027).

Le projet modélise un domaine skiable sous forme de graphe orienté pondéré afin d'étudier
les déplacements des skieurs : circulation entre les points du domaine, remontées mécaniques,
capacités, affluence et connexité.

## Équipe

| Membre |
| --- |
| Adam Fatah |
| Ariel Marin |
| Arthur Grand'homme |
| Tommy Zhou |

## Principe de modélisation

Le domaine est représenté par un graphe orienté dont :

- les **sommets** sont les points du domaine (front de neige, plateaux, cols, refuges…) ;
- les **arcs** sont de deux natures :
  - les **tronçons de piste**, parcourus dans le sens de la descente ;
  - les **remontées mécaniques**, parcourues dans le sens de la montée, avec une capacité
    exprimée en skieurs par heure.

Chaque arc porte une distance (en mètres) et une durée (en minutes). Les altitudes des points
permettent de vérifier la cohérence du sens de parcours : un tronçon ne peut pas monter et une
remontée doit monter. Les infrastructures (salle hors-sac, sanitaires, poste de secours) sont
rattachées à un point du domaine.

Les fichiers de données décrivent également un **scénario d'affluence** : des demandes de
déplacement origine → destination exprimées en skieurs par heure, utilisées pour l'étude
des capacités et des flux.

## Contenu du dépôt

```
SnowRide/
├── src/        Code source Java du projet
├── donnees/    Jeux de données du domaine (format texte)
├── docs/       Livrables, archives et documentation
├── tests/      Tests JUnit 5 et ressources de test
└── outils/     Scripts annexes (validation des données)
```

Le code est réparti en sous-paquets : `snowride.modele`, `snowride.donnees`,
`snowride.algorithmes`, `snowride.controleur`, `snowride.vue` et `snowride.llm` ;
`snowride.Main` reste à la racine du paquet.

### Jeux de données (`donnees/`)

| Fichier | Description |
| --- | --- |
| `domaine1_col.txt` | Domaine fictif de 5 points (exemple du livrable 2) |
| `domaine2_vallees.txt` | Domaine de 6 points avec capacités (prototype d'évolution) |
| `domaine3_limites.txt` | Cas limites : remontée fermée, pistes parallèles, cul-de-sac |
| `domaine4_grand.txt` | Grand domaine de 40 points et 124 arcs, pour mesurer les temps de calcul (test P-01) |
| `affluence_vallees_samedi.txt` | Scénario d'affluence associé à `domaine2_vallees.txt` |
| `invalide_exemple.txt` | Fichier volontairement invalide pour tester la validation |
| `erreurs/` | 19 fichiers faux (une seule erreur chacun), 4 fichiers à avertissement et `attendu.txt` (ligne attendue de chaque erreur), pour le test C-02 |

### Format des fichiers

Les fichiers sont en texte UTF-8, une instruction par ligne, champs séparés par `;`.
Les lignes vides et celles commençant par `#` sont ignorées.

```
DOMAINE;nom
POINT;id;nom;altitude(m);frontDeNeige;borne
PISTE;nom;niveau;etat
TRONCON;piste;origine;destination;distance(m);duree(min)
REMONTEE;nom;type;origine;destination;distance(m);duree(min);capacite(skieurs/h);etat
INFRA;nom;type;point;etat
AFFLUENCE;nom
DEMANDE;origine;destination;skieurs/h
```

- **Niveaux de piste** : `VERT`, `BLEU`, `ROUGE`, `NOIR`
- **Types de remontée** : `TELESKI`, `TELESIEGE`, `TELECABINE`, `TELEPHERIQUE`
- **Types d'infrastructure** : `SALLE_HORS_SAC`, `SANITAIRES`, `POSTE_SECOURS`, `AUTRE`
- **États** : `ouverte`, `fermee`

Règles de validation principales : identifiants de points uniques, niveaux et types connus,
distance et durée strictement positives, pas de boucle sur un tronçon, tronçon descendant
(ou plat uniquement sur une piste verte), remontée strictement montante.

## Validation des données

Le script `outils/valider.py` vérifie qu'un fichier de domaine respecte le format et les règles
ci-dessus. Il s'exécute avec Python 3 (commande `py` sous Windows) :

```bash
py outils/valider.py donnees/domaine1_col.txt
```

Plusieurs fichiers peuvent être passés en argument :

```bash
py outils/valider.py donnees/domaine1_col.txt donnees/domaine2_vallees.txt donnees/invalide_exemple.txt
```

Pour chaque fichier, le validateur affiche une ligne de synthèse avec le nombre de points,
d'arcs et d'arcs praticables, puis deux listes :

- les **erreurs**, chacune préfixée par le numéro de la ligne fautive (`ligne 4: ...`) :
  point ou piste inconnue, point en double, niveau ou type inconnu, boucle sur un tronçon,
  distance, durée ou capacité nulle ou négative, tronçon qui monte (ou plat hors piste verte),
  remontée qui ne monte pas, infrastructure invalide, mot-clé inconnu, ligne mal formée ;
- les **avertissements**, qui ne bloquent pas la lecture mais signalent une anomalie :
  aucun front de neige, piste sans tronçon, domaine non fortement connexe (y compris avec les
  arcs praticables lorsque des remontées sont fermées).

Exemple de sortie sur un fichier valide :

```
donnees/domaine1_col.txt points 5 arcs 8 praticables 8 erreurs [] avertissements []
```

Sur `donnees/invalide_exemple.txt`, les erreurs sont listées avec leur ligne, par exemple
`ligne 4: distance ou duree <= 0` ou `ligne 7: mot-cle inconnu`.

## Algorithmes

Le package `snowride` fournit six traitements sur le graphe. Le détail (pseudo-code,
complexités, comparaison avec d'autres approches, sources) est dans le Livrable 3.
Ci-dessous, *n* est le nombre de points, *m* le nombre d'arcs et *d* le nombre de demandes.

| Classe | Rôle | Complexité |
| --- | --- | --- |
| `PlusCourtChemin` | Dijkstra avec file de priorité, filtre d'arcs et critère durée ou distance | O((n + m) log n) |
| `Accessibilite` | Parcours en largeur pour les points inaccessibles et les points sans retour | O(n + m) |
| `FlotMax` | Edmonds-Karp sur les remontées, avec coupe minimale | O(n · m²) |
| `ParcoursGlisse` | Backtracking avec élagage qui maximise le nombre de descentes | exponentiel |
| `AnalyseSaturation` | Un plus court chemin par demande, charge cumulée par remontée, statut NORMALE jusqu'à 85 %, TENDUE jusqu'à 100 %, SATUREE au-delà | O(d · (n + m) log n) |
| `StrategieCapacite` | Compare les améliorations : augmenter, doubler ou remplacer une remontée | selon les scénarios |

### Plus court chemin : `PlusCourtChemin` (Dijkstra)

On fixe les points dans l'ordre de leur distance au départ, à l'aide d'une file de priorité
(`PriorityQueue`, suppression paresseuse des entrées obsolètes). Chaque point garde son arc
parent, ce qui permet de reconstruire l'itinéraire. Les poids sont positifs, ce qui rend
Dijkstra correct. Le critère est la durée ou la distance, et un `FiltreArcs` permet d'ignorer
des arcs (niveau de piste maximal, remontée fermée). Complexité : O((n + m) log n).

### Accessibilité : `Accessibilite` (parcours en largeur)

Un parcours en largeur part de tous les fronts de neige et suit les arcs dans leur sens : les
points jamais atteints sont les **points inaccessibles**. Le même parcours, en remontant les
arcs à l'envers (prédécesseurs), donne les points d'où l'on peut revenir à un front de neige ;
les autres sont les **points sans retour**. Complexité : O(n + m).

### Capacité du réseau : `FlotMax` (Edmonds-Karp)

Seules les remontées praticables forment le réseau, chacune avec sa capacité en skieurs/h. Une
super-source est reliée aux fronts de neige et un super-puits aux points où arrive une remontée
sans qu'aucune n'en reparte. Edmonds-Karp cherche à chaque étape le chemin augmentant le plus
court (en nombre d'arcs) par un parcours en largeur dans le graphe résiduel, puis y pousse le
maximum possible. Quand il n'y a plus de chemin, le flot est maximal. Les remontées saturées qui
séparent les points atteignables depuis la source des autres forment la **coupe minimale**, c'est-à-dire
le goulot d'étranglement du domaine (par exemple `TS3 Plateau` sur `domaine2_vallees.txt`, flot de
1800 skieurs/h). Complexité : O(n · m²).

### Parcours de glisse : `ParcoursGlisse` (backtracking avec élagage)

On cherche le parcours qui maximise le nombre de descentes dans une durée donnée, avec ou sans
retour au point de départ. Le problème n'a pas d'algorithme polynomial connu, donc on explore
tous les parcours possibles de façon récursive, en abandonnant les branches inutiles :

- chaque arc est emprunté au plus 2 fois ;
- la durée accumulée ne dépasse jamais la durée maximale ;
- avec retour au départ, on coupe la branche dès que *durée accumulée + temps minimal de retour*
  dépasse la durée maximale (le temps minimal de retour vient d'un Dijkstra sur le graphe inversé).

Complexité exponentielle dans le pire cas ; l'élagage rend la recherche utilisable sur des
domaines de taille réaliste.

### Saturation : `AnalyseSaturation`

Pour chaque demande du scénario, on calcule le plus court chemin en durée, puis on ajoute les
skieurs par heure à la charge de chaque remontée du chemin. Si plusieurs remontées relient les
mêmes points, la charge est répartie au prorata de leurs capacités. Chaque remontée reçoit un
statut : **NORMALE** jusqu'à 85 %, **TENDUE** jusqu'à 100 %, **SATUREE** au-delà. Une demande
sans chemin praticable est signalée comme non servie.

### Stratégies : `StrategieCapacite`

Les stratégies travaillent sur une copie du domaine, jamais sur l'original : augmenter la
capacité d'une remontée, la doubler (arc parallèle) ou la remplacer (nouvelle capacité et
nouvelle durée). `comparer` renvoie pour chaque scénario le flot maximum, le goulot, le taux
maximal et le nombre de remontées saturées.

## Interface JavaFX

- **Profil usager** : plan du domaine, choix du départ, de l'arrivée et du critère, itinéraire détaillé et parcours de glisse.
- **Profil gestionnaire** : chargement d'un scénario d'affluence, analyse de capacité (charge, taux, statut, goulot) et fermeture ou réouverture des pistes et remontées.
- **Comparaison** : bouton « Comparer les améliorations » (augmenter, doubler ou remplacer une remontée), avec flot maximum, goulot, taux maximum et remontées saturées.

## Architecture MVC

- **Modèle** (`snowride.modele`) : `Domaine` et ses classes (`Point`, `Arc`, `Piste`, `Remontee`) ; il ne dépend d'aucun autre paquet.
- **Données** (`snowride.donnees`) : `ChargeurDomaine`, `ChargeurAffluence` et `FormatDomaineException`.
- **Algorithmes** (`snowride.algorithmes`) : plus court chemin, accessibilité, parcours de glisse, flot maximal, saturation et stratégies.
- **Vue** : interface `snowride.controleur.Vue`, implémentée par `snowride.vue.VueJavaFX` et `snowride.vue.VueConsole`.
- **Contrôleurs** (`snowride.controleur`) : `ControleurUsager` (itinéraire, parcours de glisse) et `ControleurGestionnaire` (fermetures, conséquences, saturation, stratégies).
- **LLM** (`snowride.llm`) : interprétation des demandes libres et repli par mots-clés.
- **Lancement** : `snowride.Main` démarre la console ; la fenêtre JavaFX passe par les mêmes contrôleurs.

## Extension E2 : demande en langage naturel

L'extension E2 permet de saisir une demande libre (console : menu usager « d » ; JavaFX : champ
« Demande libre »). Le LLM ne calcule jamais d'itinéraire : il traduit seulement la demande en
critères, puis les algorithmes habituels font le calcul.

Variables d'environnement :

| Variable | Rôle |
| --- | --- |
| `SNOWRIDE_API_KEY` | clé d'API, obligatoire pour le LLM, jamais versionnée |
| `SNOWRIDE_API_URL` | URL de l'API, défaut `https://openrouter.ai/api/v1/chat/completions` |
| `SNOWRIDE_MODEL` | modèle, défaut `anthropic/claude-haiku-5.5` |

Les valeurs par défaut visent OpenRouter. Tout fournisseur compatible OpenAI (OpenRouter,
DeepSeek, Google, OpenAI) fonctionne en changeant `SNOWRIDE_API_URL` et `SNOWRIDE_MODEL`.
Après une demande libre, l'interface affiche la source de l'interprétation et reporte le niveau
maximal reconnu dans le menu « Niveau maximal ».

Sans clé, le repli local `InterpreteurMotsCles` fonctionne hors ligne (noms de points,
« pas de noire », « au plus rouge/bleu/vert », « distance », « boucle de N min », « retour »).

Lancement en console sous PowerShell :

```powershell
$env:SNOWRIDE_API_KEY = "<votre-cle>"
java -cp out snowride.Main donnees/domaine1_col.txt
```

Dans IntelliJ : **Run → Edit Configurations → SnowRide JavaFX → Environment variables**, ajouter
`SNOWRIDE_API_KEY=<votre-cle>` (et éventuellement `SNOWRIDE_API_URL` et `SNOWRIDE_MODEL`).

## Captures

### Domaine du Col

![Onglet Usager, domaine du Col](docs/captures/col-usager.png)

![Onglet Gestionnaire, domaine du Col](docs/captures/col-gestionnaire.png)

### Domaine des Vallées

![Onglet Usager, domaine des Vallées](docs/captures/vallees-usager.png)

![Onglet Gestionnaire, domaine des Vallées](docs/captures/vallees-gestionnaire.png)

### Gestionnaire avec scénario et analyse

![Analyse de capacité, domaine des Vallées](docs/captures/vallees-gestionnaire-analyse.png)

## Livrables

| Livrable | Sujet | Emplacement |
| --- | --- | --- |
| Livrable 1 | Analyse des besoins | `docs/rendu1/SnowRide – Livrable 1 analyse des besoins.pdf` |
| Livrable 2 | Modèle conceptuel | `docs/rendu2/SnowRide – Livrable 2 modèle conceptuel.pdf` |
| Livrable 3 | Représentation, modèle d'implémentation et algorithmes | `docs/rendu3/Fatah_Grandhomme_Marin_Zhou_Livrable3.pdf` |
| Livrable 4 | Jeu de données et plan de tests | `docs/rendu4/Fatah_Grandhomme_Marin_Zhou_Livrable4.pdf` |

La documentation est organisée par rendu dans `docs/` (`rendu1/`, `rendu2/`, `rendu3/`,
`rendu4/`, `rendu_final/`).

Les archives des rendus disponibles sont dans [`docs/rendus/`](docs/rendus/).

## Pour les correcteurs

```
SnowRide/
├── src/       code Java (sous-paquets de snowride)
├── tests/     tests JUnit 5 (sous-paquets de snowride)
├── donnees/   domaines et scénarios d'affluence
├── docs/      livrables PDF, archives ZIP et captures
└── outils/    valider.py (contrôle du format des domaines)
```

Compilation de toute la source, depuis la racine (SDK JavaFX 25 requis) :

```powershell
javac --module-path "C:\Users\adamf\javafx-sdk-25\lib" --add-modules javafx.controls -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
```

Lancement de la console :

```powershell
java -cp out snowride.Main donnees/domaine1_col.txt
```

Lancement de l'interface JavaFX :

```powershell
java --module-path "C:\Users\adamf\javafx-sdk-25\lib" --add-modules javafx.controls --enable-native-access=javafx.graphics -cp out snowride.vue.VueJavaFX
```

Tests (56 attendus, JUnit 5 autonome) :

```powershell
javac -encoding UTF-8 -cp "out;junit-platform-console-standalone.jar" -d out/test (Get-ChildItem -Recurse tests -Filter *.java).FullName
java -jar junit-platform-console-standalone.jar --class-path "out;out/test" --select-package snowride
```

Livrables : PDF dans `docs/rendu1/` à `docs/rendu4/` et `docs/rendu_final/`, archives ZIP
dans [`docs/rendus/`](docs/rendus/).

## Prérequis

| Outil | Version | Utilisation |
| --- | --- | --- |
| JDK | 25 ou supérieur ([jdk.java.net](https://jdk.java.net/25/) ou [Adoptium](https://adoptium.net/)) | compilation et exécution |
| JUnit 5 | `junit-platform-console-standalone` ([Maven Central](https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/)) | tests unitaires, jar à placer à la racine du projet |
| JavaFX SDK | 25, distinct du JDK ([gluonhq.com/products/javafx](https://gluonhq.com/products/javafx/)) | interface graphique uniquement |
| Python 3 | 3.8 ou supérieur | script `outils/valider.py` uniquement (aucun paquet à installer) |

Le projet n'a aucune autre dépendance : pas de Maven ni de Gradle, tout se compile avec `javac`.
Vérifier l'installation avec `java -version` et `javac -version` (version 25 attendue).

## Compilation et exécution

Voir les prérequis ci-dessus. Le code source est dans `src/snowride/`, réparti entre les
paquets `modele`, `donnees`, `algorithmes`, `controleur`, `vue` et `llm` ; `snowride.Main`
reste à la racine.

```bash
javac --module-path "/chemin/vers/javafx-sdk-25/lib" --add-modules javafx.controls -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out snowride.Main donnees/domaine1_col.txt
```

Sous Windows (PowerShell) :

```powershell
javac --module-path "C:\Users\adamf\javafx-sdk-25\lib" --add-modules javafx.controls -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out snowride.Main donnees/domaine1_col.txt
```

`Main` lance la vue console : menus usager et gestionnaire, avec chargement optionnel d'un
scénario d'affluence. Une erreur de format est signalée avec son numéro de ligne et le
programme se termine avec le code 1.

## Lancer la console

Depuis la racine du projet, après compilation :

```bash
java -cp out snowride.Main donnees/domaine1_col.txt
java -cp out snowride.Main donnees/domaine2_vallees.txt donnees/affluence_vallees_samedi.txt
```

Le premier argument est le fichier de domaine ; le second, optionnel, est le scénario
d'affluence (ou `--scenario <fichier>`).

## Lancer l'interface

L'interface nécessite le SDK JavaFX 25 en plus du JDK. Depuis la racine du projet :

```powershell
javac --module-path "C:\Users\adamf\javafx-sdk-25\lib" --add-modules javafx.controls -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java --module-path "C:\Users\adamf\javafx-sdk-25\lib" --add-modules javafx.controls --enable-native-access=javafx.graphics -cp out snowride.vue.VueJavaFX
```

Le répertoire de travail doit rester la racine du projet pour que `donnees/` soit trouvé.

## IntelliJ IDEA

1. Ouvrir le dossier `SnowRide` comme projet.
2. Choisir le SDK JDK 25 et le niveau de langage 25.
3. Marquer `src` en Sources et `tests` en Tests.
4. Ajouter les bibliothèques JavaFX 25 (portée Provided) et JUnit 5 (portée Test).
5. Définir le répertoire de travail des configurations sur la racine du projet.

## Tests

**56 tests JUnit 5** dans `tests/snowride/` (sous-paquets `algorithmes`, `donnees`, `llm`,
`controleur` et `vue`), répartis en familles :

- algorithmes de graphe : `PlusCourtCheminTest`, `AccessibiliteTest`, `FlotMaxTest`, `ParcoursGlisseTest` ;
- capacité et scénarios : `ChargeurAffluenceTest`, `AnalyseSaturationTest`, `StrategieCapaciteTest` ;
- architecture MVC : `MvcTest` (I-01, M-02, F-02) ;
- extension E2 : `InterpreteurLLMTest` (serveur local, 9 tests) et `InterpreteurMotsClesTest` (4 tests) ;
- affichage : `VueConsoleTest` (unité « m » pour le critère DISTANCE) ;
- plan de tests du livrable 4 : `PlanTestsTest` (U-01, U-02, C-01, A-02, M-01, L-01, L-02, L-03, F-01) ;
- données et robustesse : `ChargementErreursTest` (C-02, dossier `donnees/erreurs/`) et `PerformanceTest` (P-01, domaine 4).

Les résultats détaillés des 25 cas du plan sont dans [`docs/resultats_tests.md`](docs/resultats_tests.md).

Après compilation du code, avec la console JUnit 5 autonome :

```bash
javac -encoding UTF-8 -cp "out:junit-platform-console-standalone.jar" -d out/test $(find tests -name "*.java")
java -jar junit-platform-console-standalone.jar --class-path "out:out/test" --select-package snowride
```

Sous Windows, utiliser `;` au lieu de `:` comme séparateur de chemins de classe.

## Licence

Projet académique — ECE ING2, 2026-2027.

