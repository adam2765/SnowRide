# Résultats des tests — SnowRide

Exécution du **11 décembre 2026** avec `junit-platform-console-standalone` (JUnit 5), depuis la
racine du projet : **56 tests exécutés, 56 réussis, 0 échec**. Deux tests supplémentaires couvrent
l'unité d'affichage (« m » pour DISTANCE) et le prompt LLM (DUREE par défaut). Les tests sont rangés par paquet
dans `tests/snowride/algorithmes`, `tests/snowride/donnees`, `tests/snowride/llm`,
`tests/snowride/controleur` et `tests/snowride/vue`.

Les cas marqués « manuel » ont été vérifiés en console le même jour. Un OK n'est inscrit que si
le test JUnit a réellement tourné vert ou si la vérification manuelle a été effectuée.

| Id | Objectif | Test | Résultat obtenu | Statut |
| --- | --- | --- | --- | --- |
| U-01 | Un tronçon suit l'état de sa piste | `PlanTestsTest#tronconSuitSaPiste` | Les 2 tronçons de la Bleue du Plateau deviennent non praticables après fermeture | OK |
| U-02 | Le graphe garde les pistes parallèles | `PlanTestsTest#pistesParalleles` | 2 arcs distincts du Col vers la Jonction : Noire et Rouge | OK |
| C-01 | Charger un domaine correct | `PlanTestsTest#chargementCorrect` | 5 points, 8 arcs, 4 pistes, aucun avertissement | OK |
| C-02 | Rejeter un fichier faux avec la bonne ligne | `ChargementErreursTest` (2 tests) | 19 fichiers faux rejetés à la ligne attendue ; 4 fichiers d'avertissement chargés | OK |
| A-01 | P1 trouve les deux sortes de points bloqués | `AccessibiliteTest#limitesCulDeSac` | Tête inaccessible ; Vallon sans retour | OK |
| A-02 | P1 après une fermeture | `PlanTestsTest#fermetureRendColInaccessible` | Téléski du Col fermé : le Col devient inaccessible | OK |
| A-03 | P2 choisit entre deux pistes parallèles | `PlusCourtCheminTest#colVersFrontSeptMinutes` | Noire du Col puis Bleue : 7 min, 1 descente | OK |
| A-04 | P2 avec un niveau maximal | `PlusCourtCheminTest#niveauMaxRougeHuitMinutes` | Niveau max ROUGE : Rouge du Col puis Bleue, 8 min | OK |
| A-05 | P3 trouve la meilleure boucle | manuel (console) | Front de neige, 30 min, retour : 2 descentes, 30 min | OK |
| A-06 | P3 respecte la limite de 2 passages | manuel (console) | Front de neige, 60 min, retour : toujours 2 descentes, 30 min | OK |
| K-01 | Calculer le flot maximum | `FlotMaxTest#flotMaxVallees` | 1800 skieurs/h | OK |
| K-02 | Trouver le goulot | `FlotMaxTest#flotMaxVallees` | Coupe minimale : TS3 Plateau seule | OK |
| K-03 | Calculer la charge de chaque remontée | `AnalyseSaturationTest#chargesAttendues` | TC1 1400/58 % NORMALE ; TS2 700/58 % NORMALE ; TS3 2100/117 % SATURÉE ; TSD4 1200/80 % NORMALE ; TK5 900/90 % TENDUE | OK |
| K-04 | Repérer une remontée inutile pour le débit | `StrategieCapaciteTest#ts2Fermee` | TS2 fermée : le flot reste 1800 | OK |
| K-05 | Comparer les améliorations | `StrategieCapaciteTest#comparaisonStrategies` | Aucune 1800/TS3/1 saturée ; TS3 à 2400 → 2400/TS3/0 ; doubler TS3 → 2500/TSD4+TK5/0 ; remplacer → 2400/TS3/0 ; doubler + TK5 1500 → 3000/TSD4+TK5/0 | OK |
| K-06 | Aucun skieur ne peut monter | `AnalyseSaturationTest#remonteeFermee` | TS3 fermée : flot 0, 2100 skieurs/h non servis, aucune exception | OK |
| M-01 | Fermer puis rouvrir une piste | `PlanTestsTest#fermerPuisRouvrir` | Noire fermée : 8 min par la Rouge ; rouverte : 7 min par la Noire | OK |
| M-02 | L'usager voit tout de suite la fermeture | `MvcTest#m02FermeturePisteSansRechargement` + manuel console | Noire fermée : Col → Front par la Rouge, 8 min, sans rechargement | OK |
| L-01 | Aucun itinéraire à cause des critères | `PlanTestsTest#aucunItineraireAvecCriteres` | Niveau BLEU : aucun itinéraire ; sans filtre : 7 min | OK |
| L-02 | Aucun itinéraire du tout | `PlanTestsTest#aucunItineraireDuTout` | Station → Tête : aucun itinéraire ; Tête inaccessible | OK |
| L-03 | Durée trop courte pour une boucle | `PlanTestsTest#dureeTropCourtePourUneBoucle` | 10 et 14 min : aucun parcours ; 15 min : 2 descentes, 15 min | OK |
| I-01 | Du fichier à l'écran | `MvcTest#i01ItineraireParControleur` | La vue reçoit un itinéraire de 2 étapes, 7 min | OK |
| F-01 | Cas UC3, rechercher un itinéraire | `PlanTestsTest#itineraireRefugeVersCol` | Refuge → Col : 4 étapes, 19 min, 1 descente | OK |
| F-02 | Indicateurs de saturation | `MvcTest#f02IndicateursTransmisParGestionnaire` + manuel console | Tableau K-03 transmis ; menu usager sans analyse de saturation | OK |
| P-01 | Temps du parcours de glisse | `PerformanceTest` (2 tests) | Domaine 4 chargé ; boucles de 20 et 30 min en moins de 5 s | OK |

