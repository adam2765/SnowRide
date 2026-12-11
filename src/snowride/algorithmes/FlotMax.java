package snowride.algorithmes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

import snowride.modele.Domaine;
import snowride.modele.Point;
import snowride.modele.Remontee;

/**
 * Calcul du flot maximum dans le réseau des remontées mécaniques par l'algorithme d'Edmonds-Karp.
 *
 * <p>Seules les remontées praticables participent au réseau. Une super-source est reliée à tous
 * les fronts de neige, et un super-puits est relié aux sommets du réseau, c'est-à-dire aux points
 * où arrive au moins une remontée et d'où ne part aucune remontée. Les arcs piste ne sont pas
 * pris en compte : ils ne limitent pas le débit des remontées.</p>
 *
 * <p>Edmonds-Karp recherche à chaque étape un chemin augmentant par parcours en largeur dans le
 * graphe résiduel, ce qui garantit une complexité en {@code O(n * m^2)} avec des capacités
 * entières. La coupe minimale est obtenue en parcourant le graphe résiduel depuis la
 * super-source une fois le flot maximal atteint.</p>
 */
public final class FlotMax {

    /**
     * Résultat d'un calcul de flot maximum.
     *
     * @param flotMax       valeur du flot maximum
     * @param coupeMinimale remontées saturées traversant la coupe minimale
     */
    public record Resultat(int flotMax, List<Remontee> coupeMinimale) {

        /**
         * Valide et fige le résultat.
         *
         * @throws IllegalArgumentException si le flot est négatif
         */
        public Resultat {
            coupeMinimale = List.copyOf(coupeMinimale);
            if (flotMax < 0) {
                throw new IllegalArgumentException("le flot maximum ne peut pas être négatif");
            }
        }
    }

    /**
     * Arête du réseau résiduel, avec sa capacité résiduelle courante.
     */
    private static final class Arete {

        private final int vers;
        private final int inverse;
        private final Remontee remontee;
        private int capacite;

        /**
         * Crée une arête du réseau résiduel.
         *
         * @param vers      indice du sommet d'arrivée
         * @param capacite  capacité initiale
         * @param inverse   indice de l'arête inverse dans la liste du sommet d'arrivée
         * @param remontee  remontée associée, ou {@code null} pour une arête artificielle
         */
        private Arete(int vers, int capacite, int inverse, Remontee remontee) {
            this.vers = vers;
            this.capacite = capacite;
            this.inverse = inverse;
            this.remontee = remontee;
        }
    }

    /**
     * Classe utilitaire : aucune instance n'est créée.
     */
    private FlotMax() {
    }

    /**
     * Calcule le flot maximum et la coupe minimale du réseau de remontées.
     *
     * @param domaine domaine à analyser
     * @return le flot maximum et les remontées de la coupe minimale
     */
    @SuppressWarnings("unchecked")
    public static Resultat calculer(Domaine domaine) {
        Objects.requireNonNull(domaine, "domaine");
        int n = domaine.nbPoints();
        int source = n;
        int puits = n + 1;
        int taille = n + 2;

        List<Arete>[] reseau = (List<Arete>[]) new List<?>[taille];
        for (int i = 0; i < taille; i++) {
            reseau[i] = new ArrayList<>();
        }

        int capaciteTotale = 0;
        for (Remontee remontee : domaine.remontees()) {
            if (remontee.estPraticable() && remontee.capacite() > 0) {
                capaciteTotale += remontee.capacite();
            }
        }
        int infini = Math.max(1, capaciteTotale);

        for (Point point : domaine.points()) {
            if (point.frontDeNeige()) {
                ajouterArete(reseau, source, point.indice(), infini, null);
            }
        }

        boolean[] aUneEntrante = new boolean[n];
        boolean[] aUneSortante = new boolean[n];
        for (Remontee remontee : domaine.remontees()) {
            // Le super-puits est défini sur la structure du réseau : une remontée fermée compte
            // comme une sortie existante, sinon son point d'arrivée deviendrait un puits artificiel.
            aUneEntrante[remontee.destination()] = true;
            aUneSortante[remontee.origine()] = true;
            if (!remontee.estPraticable() || remontee.capacite() <= 0) {
                continue;
            }
            ajouterArete(reseau, remontee.origine(), remontee.destination(),
                    remontee.capacite(), remontee);
        }
        for (int point = 0; point < n; point++) {
            if (aUneEntrante[point] && !aUneSortante[point]) {
                ajouterArete(reseau, point, puits, infini, null);
            }
        }

        int flot = 0;
        int[] parent = new int[taille];
        int[] areteParent = new int[taille];
        while (true) {
            Arrays.fill(parent, -1);
            parent[source] = source;
            Deque<Integer> file = new ArrayDeque<>();
            file.add(source);
            while (!file.isEmpty() && parent[puits] == -1) {
                int point = file.poll();
                List<Arete> aretes = reseau[point];
                for (int i = 0; i < aretes.size(); i++) {
                    Arete arete = aretes.get(i);
                    if (arete.capacite > 0 && parent[arete.vers] == -1) {
                        parent[arete.vers] = point;
                        areteParent[arete.vers] = i;
                        file.add(arete.vers);
                    }
                }
            }
            if (parent[puits] == -1) {
                break;
            }
            int debit = Integer.MAX_VALUE;
            for (int point = puits; point != source; point = parent[point]) {
                Arete arete = reseau[parent[point]].get(areteParent[point]);
                debit = Math.min(debit, arete.capacite);
            }
            for (int point = puits; point != source; point = parent[point]) {
                Arete arete = reseau[parent[point]].get(areteParent[point]);
                arete.capacite -= debit;
                reseau[arete.vers].get(arete.inverse).capacite += debit;
            }
            flot += debit;
        }

        boolean[] atteignable = new boolean[taille];
        Deque<Integer> file = new ArrayDeque<>();
        atteignable[source] = true;
        file.add(source);
        while (!file.isEmpty()) {
            int point = file.poll();
            for (Arete arete : reseau[point]) {
                if (arete.capacite > 0 && !atteignable[arete.vers]) {
                    atteignable[arete.vers] = true;
                    file.add(arete.vers);
                }
            }
        }

        List<Remontee> coupe = new ArrayList<>();
        for (Remontee remontee : domaine.remontees()) {
            if (remontee.estPraticable() && remontee.capacite() > 0
                    && atteignable[remontee.origine()] && !atteignable[remontee.destination()]) {
                coupe.add(remontee);
            }
        }
        return new Resultat(flot, coupe);
    }

    /**
     * Ajoute une arête et son arête inverse dans le réseau résiduel.
     *
     * @param reseau    réseau résiduel
     * @param de        sommet de départ
     * @param vers      sommet d'arrivée
     * @param capacite  capacité de l'arête
     * @param remontee  remontée associée, ou {@code null} pour une arête artificielle
     */
    private static void ajouterArete(List<Arete>[] reseau, int de, int vers, int capacite,
                                     Remontee remontee) {
        int indiceAller = reseau[de].size();
        int indiceRetour = reseau[vers].size();
        reseau[de].add(new Arete(vers, capacite, indiceRetour, remontee));
        reseau[vers].add(new Arete(de, 0, indiceAller, null));
    }
}
