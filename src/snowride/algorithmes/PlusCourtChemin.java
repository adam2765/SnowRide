package snowride.algorithmes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;
import snowride.modele.Arc;
import snowride.modele.Critere;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;

/**
 * Calcul de plus court chemin dans le graphe du domaine par l'algorithme de Dijkstra.
 *
 * <p>Le calcul respecte un {@link Critere} de pondération (durée ou distance) et un
 * {@link FiltreArcs} qui restreint les arcs utilisables. Le parent de chaque point est mémorisé
 * sous forme d'{@link Arc} : lorsque plusieurs pistes parallèles relient les mêmes points, c'est
 * bien l'arc effectivement retenu qui est conservé.</p>
 */
public final class PlusCourtChemin {

    /**
     * Classe utilitaire : aucune instance n'est créée.
     */
    private PlusCourtChemin() {
    }

    /**
     * Cherche un itinéraire de coût minimal entre deux points.
     *
     * <p>L'algorithme de Dijkstra s'appuie sur une file de priorité de tableaux
     * {@code {point, distance}}. Les entrées périmées sont ignorées (suppression paresseuse) et
     * le calcul s'arrête dès que le point d'arrivée est extrait de la file.</p>
     *
     * @param domaine domaine dans lequel chercher
     * @param depart  indice du point de départ
     * @param arrivee indice du point d'arrivée
     * @param critere critère de pondération des arcs
     * @param filtre  filtre d'arcs à respecter
     * @return un itinéraire optimal, ou un {@link Optional} vide si l'arrivée est inaccessible
     * @throws IllegalArgumentException si un indice est hors du domaine
     */
    public static Optional<Itineraire> chercher(Domaine domaine, int depart, int arrivee,
                                                Critere critere, FiltreArcs filtre) {
        Objects.requireNonNull(domaine, "domaine");
        Objects.requireNonNull(critere, "critere");
        Objects.requireNonNull(filtre, "filtre");
        int n = domaine.nbPoints();
        if (depart < 0 || depart >= n || arrivee < 0 || arrivee >= n) {
            throw new IllegalArgumentException("indice de point hors domaine");
        }

        int[] distance = new int[n];
        Arrays.fill(distance, Integer.MAX_VALUE);
        Arc[] parent = new Arc[n];
        PriorityQueue<int[]> file = new PriorityQueue<>(Comparator.comparingInt(entree -> entree[1]));

        distance[depart] = 0;
        file.add(new int[] {depart, 0});

        while (!file.isEmpty()) {
            int[] courant = file.poll();
            int point = courant[0];
            int cout = courant[1];
            if (cout > distance[point]) {
                continue;
            }
            if (point == arrivee) {
                break;
            }
            for (Arc arc : domaine.successeurs(point)) {
                if (!filtre.accepte(arc)) {
                    continue;
                }
                int suivant = arc.destination();
                int nouveauCout = cout + critere.poids(arc);
                if (nouveauCout < distance[suivant]) {
                    distance[suivant] = nouveauCout;
                    parent[suivant] = arc;
                    file.add(new int[] {suivant, nouveauCout});
                }
            }
        }

        if (distance[arrivee] == Integer.MAX_VALUE) {
            return Optional.empty();
        }

        List<Arc> arcs = new ArrayList<>();
        int point = arrivee;
        while (point != depart) {
            Arc arc = parent[point];
            if (arc == null) {
                return Optional.empty();
            }
            arcs.add(0, arc);
            point = arc.origine();
        }
        return Optional.of(new Itineraire(arcs, distance[arrivee], critere));
    }
}
