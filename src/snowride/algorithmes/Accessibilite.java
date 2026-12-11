package snowride.algorithmes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

import snowride.modele.Arc;
import snowride.modele.Domaine;
import snowride.modele.Point;

/**
 * Analyse d'accessibilité du domaine par parcours en largeur.
 *
 * <p>Les deux calculs s'exécutent en {@code O(n + m)} : un parcours en largeur visite chaque
 * point et chaque arc au plus une fois, en suivant les successeurs ou les prédécesseurs selon le
 * cas. Les arcs retenus sont ceux acceptés par le {@link FiltreArcs} fourni.</p>
 */
public final class Accessibilite {

    /**
     * Classe utilitaire : aucune instance n'est créée.
     */
    private Accessibilite() {
    }

    /**
     * Retourne les points non atteignables depuis un front de neige.
     *
     * <p>Le parcours part simultanément de tous les fronts de neige et suit les successeurs
     * acceptés par le filtre. Si le domaine ne possède aucun front de neige, tous les points sont
     * considérés comme inaccessibles.</p>
     *
     * @param domaine domaine à analyser
     * @param filtre  filtre d'arcs autorisés
     * @return les points inaccessibles, dans l'ordre croissant des indices
     */
    public static List<Point> pointsInaccessibles(Domaine domaine, FiltreArcs filtre) {
        Objects.requireNonNull(domaine, "domaine");
        Objects.requireNonNull(filtre, "filtre");
        int n = domaine.nbPoints();
        boolean[] atteints = new boolean[n];
        Deque<Integer> file = new ArrayDeque<>();
        for (Point point : domaine.points()) {
            if (point.frontDeNeige()) {
                atteints[point.indice()] = true;
                file.add(point.indice());
            }
        }
        while (!file.isEmpty()) {
            int point = file.poll();
            for (Arc arc : domaine.successeurs(point)) {
                int suivant = arc.destination();
                if (!atteints[suivant] && filtre.accepte(arc)) {
                    atteints[suivant] = true;
                    file.add(suivant);
                }
            }
        }
        return collecterNonAtteints(domaine, atteints);
    }

    /**
     * Retourne les points depuis lesquels aucun front de neige n'est rejoignable.
     *
     * <p>Le parcours en largeur part de tous les fronts de neige et remonte les prédécesseurs :
     * un point atteint est donc un point d'où l'on peut rejoindre un front en suivant les arcs
     * dans le sens normal. Les points non atteints sont ceux sans retour possible.</p>
     *
     * @param domaine domaine à analyser
     * @param filtre  filtre d'arcs autorisés
     * @return les points sans retour vers un front de neige, dans l'ordre croissant des indices
     */
    public static List<Point> pointsSansRetour(Domaine domaine, FiltreArcs filtre) {
        Objects.requireNonNull(domaine, "domaine");
        Objects.requireNonNull(filtre, "filtre");
        int n = domaine.nbPoints();
        boolean[] atteints = new boolean[n];
        Deque<Integer> file = new ArrayDeque<>();
        for (Point point : domaine.points()) {
            if (point.frontDeNeige()) {
                atteints[point.indice()] = true;
                file.add(point.indice());
            }
        }
        while (!file.isEmpty()) {
            int point = file.poll();
            for (Arc arc : domaine.predecesseurs(point)) {
                int precedent = arc.origine();
                if (!atteints[precedent] && filtre.accepte(arc)) {
                    atteints[precedent] = true;
                    file.add(precedent);
                }
            }
        }
        return collecterNonAtteints(domaine, atteints);
    }

    /**
     * Collecte les points non atteints par un parcours.
     *
     * @param domaine  domaine d'origine
     * @param atteints tableau des points atteints
     * @return la liste des points non atteints, dans l'ordre croissant des indices
     */
    private static List<Point> collecterNonAtteints(Domaine domaine, boolean[] atteints) {
        List<Point> resultat = new ArrayList<>();
        for (Point point : domaine.points()) {
            if (!atteints[point.indice()]) {
                resultat.add(point);
            }
        }
        return resultat;
    }
}
