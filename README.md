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
├── docs/       Livrables et documentation
└── tests/      Tests du projet
```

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

Le script `tests/valider.py` vérifie qu'un fichier de domaine respecte le format et les règles
ci-dessus. Il s'exécute avec Python 3 (commande `py` sous Windows) :

```bash
py tests/valider.py donnees/domaine1_col.txt
```

Plusieurs fichiers peuvent être passés en argument :

```bash
py tests/valider.py donnees/domaine1_col.txt donnees/domaine2_vallees.txt donnees/invalide_exemple.txt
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

Le package `snowride` fournit quatre traitements sur le graphe :

| Classe | Rôle |
| --- | --- |
| `PlusCourtChemin` | Dijkstra avec file de priorité, filtre d'arcs et critère durée ou distance |
| `Accessibilite` | Parcours en largeur pour les points inaccessibles et les points sans retour |
| `FlotMax` | Edmonds-Karp sur les remontées, avec coupe minimale |
| `ParcoursGlisse` | Backtracking avec élagage qui maximise le nombre de descentes |

## Livrables

| Livrable | Sujet | Emplacement |
| --- | --- | --- |
| Livrable 1 | Analyse des besoins | `docs/rendu1/SnowRide – Livrable 1 analyse des besoins.pdf` |
| Livrable 2 | Modèle conceptuel | `docs/rendu2/SnowRide – Livrable 2 modèle conceptuel.pdf` |
| Livrable 3 | Données, validation et prototype | `docs/rendu3/Fatah_Grandhomme_Marin_Zhou_Livrable3.pdf` |
| Livrable 4 | — | `docs/rendu4/Fatah_Grandhomme_Marin_Zhou_Livrable4.pdf` |

La documentation est organisée par rendu dans `docs/` (`rendu1/`, `rendu2/`, `rendu3/`,
`rendu4/`, `rendu_final/`).

## Compilation et exécution

Prérequis : un JDK 25 ou supérieur. Le code source est dans le package `snowride`
(`src/snowride/`).

```bash
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out snowride.Main donnees/domaine1_col.txt
```

Sous Windows (PowerShell) :

```powershell
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out snowride.Main donnees/domaine1_col.txt
```

`Main` affiche le nombre de points et le nombre d'arcs du domaine chargé, ainsi que les
avertissements éventuels. Une erreur de format est signalée avec son numéro de ligne et le
programme se termine avec le code 1.

## Tests

Les tests JUnit 5 sont dans `tests/snowride/`. Ils vérifient notamment le plus court chemin sur
`donnees/domaine1_col.txt` (Col vers Front de neige en 7 minutes, 8 minutes avec un niveau maximal
ROUGE) et le flot maximum de `donnees/domaine2_vallees.txt` (1800, coupe minimale `TS3 Plateau`).

Après compilation du code, avec la console JUnit 5 autonome :

```bash
javac -encoding UTF-8 -cp "out:junit-platform-console-standalone.jar" -d out/test tests/snowride/*.java
java -jar junit-platform-console-standalone.jar --class-path "out:out/test" --select-package snowride
```

Sous Windows, utiliser `;` au lieu de `:` comme séparateur de chemins de classe.

## Licence

Projet académique — ECE ING2, 2026-2027.
