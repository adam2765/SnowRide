package snowride.algorithmes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import snowride.modele.Arc;
import snowride.modele.Domaine;
import snowride.modele.TronconPiste;

/**
 * Recherche du parcours de glisse qui maximise le nombre de descentes pour une durée maximale.
 *
 * <p>Une <em>descente</em> commence lorsqu'on emprunte un tronçon de piste juste après autre
 * chose qu'un tronçon : au départ du parcours, ou après une remontée. Enchaîner plusieurs
 * tronçons compte donc pour une seule descente.</p>
 *
 * <p>La recherche est un backtracking avec élagage :</p>
 * <ul>
 *   <li>chaque arc est emprunté au plus {@value #USAGE_MAX} fois ;</li>
 *   <li>la durée accumulée ne peut pas dépasser la durée maximale ;</li>
 *   <li>lorsque le retour au départ est demandé, on élague dès que
 *       {@code durée accumulée + retourMin[point] > durée maximale}, où {@code retourMin} est le
 *       temps minimal de retour au départ calculé par Dijkstra sur le graphe inversé.</li>
 * </ul>
 *
 * <p>Seuls les arcs praticables et acceptés par le filtre sont utilisables.</p>
 */
public final class ParcoursGlisse {

    /**
     * Nombre maximal de passages sur un même arc.
     */
    private static final int USAGE_MAX = 2;

    /**
     * Valeur représentant une distance infinie dans les calculs de plus court chemin.
     */
    private static final int INFINI = Integer.MAX_VALUE / 4;

    /**
     * Résultat d'une recherche de parcours.
     *
     * @param arcs      arcs du parcours retenu
     * @param descentes nombre de descentes réalisées
     * @param duree     durée totale du parcours, en minutes
     */
    public record Resultat(List<Arc> arcs, int descentes, int duree) {

        /**
         * Valide et fige le résultat.
         *
         * @throws IllegalArgumentException si la durée ou le nombre de descentes est négatif
         */
        public Resultat {
            arcs = List.copyOf(arcs);
            if (descentes < 0 || duree < 0) {
                throw new IllegalArgumentException("durée et nombre de descentes doivent être positifs");
            }
        }
    }

    private final Domaine domaine;
    private final int depart;
    private final int dureeMax;
    private final boolean retourAuDepart;
    private final FiltreArcs filtre;
    private final Map<Arc, Integer> indiceArc;
    private final int[] usage;
    private final int[] retourMin;
    private final List<Arc> chemin = new ArrayList<>();

    private int tronconsRestants;
    private List<Arc> meilleurChemin = List.of();
    private int meilleuresDescentes;
    private int meilleureDuree;

    /**
     * Prépare une recherche de parcours.
     *
     * @param domaine        domaine exploré
     * @param depart         indice du point de départ
     * @param dureeMax       durée maximale du parcours, en minutes
     * @param retourAuDepart {@code true} si le parcours doit se terminer au point de départ
     * @param filtre         filtre d'arcs utilisables, en plus de la praticabilité
     * @throws IllegalArgumentException si la durée maximale est négative ou le départ invalide
     */
    private ParcoursGlisse(Domaine domaine, int depart, int dureeMax, boolean retourAuDepart,
                           FiltreArcs filtre) {
        if (dureeMax < 0) {
            throw new IllegalArgumentException("la durée maximale ne peut pas être négative");
        }
        if (depart < 0 || depart >= domaine.nbPoints()) {
            throw new IllegalArgumentException("indice de départ hors domaine");
        }
        this.domaine = domaine;
        this.depart = depart;
        this.dureeMax = dureeMax;
        this.retourAuDepart = retourAuDepart;
        this.filtre = filtre;
        this.indiceArc = new HashMap<>();
        List<Arc> arcs = domaine.tousLesArcs();
        for (int i = 0; i < arcs.size(); i++) {
            indiceArc.put(arcs.get(i), i);
        }
        this.usage = new int[arcs.size()];
        int troncons = 0;
        for (Arc arc : arcs) {
            if (arc instanceof TronconPiste) {
                troncons++;
            }
        }
        this.tronconsRestants = USAGE_MAX * troncons;
        this.retourMin = retourAuDepart ? calculerRetourMin(domaine, depart, filtre)
                : new int[domaine.nbPoints()];
    }

    /**
     * Cherche le meilleur parcours en n'imposant aucun filtre supplémentaire.
     *
     * @param domaine        domaine exploré
     * @param depart         indice du point de départ
     * @param dureeMax       durée maximale du parcours, en minutes
     * @param retourAuDepart {@code true} si le parcours doit se terminer au point de départ
     * @return le meilleur parcours trouvé
     */
    public static Resultat chercher(Domaine domaine, int depart, int dureeMax,
                                    boolean retourAuDepart) {
        return chercher(domaine, depart, dureeMax, retourAuDepart, arc -> true);
    }

    /**
     * Cherche le meilleur parcours en respectant un filtre d'arcs.
     *
     * @param domaine        domaine exploré
     * @param depart         indice du point de départ
     * @param dureeMax       durée maximale du parcours, en minutes
     * @param retourAuDepart {@code true} si le parcours doit se terminer au point de départ
     * @param filtre         filtre d'arcs utilisables, en plus de la praticabilité
     * @return le meilleur parcours trouvé, éventuellement vide
     */
    public static Resultat chercher(Domaine domaine, int depart, int dureeMax,
                                    boolean retourAuDepart, FiltreArcs filtre) {
        Objects.requireNonNull(domaine, "domaine");
        Objects.requireNonNull(filtre, "filtre");
        ParcoursGlisse recherche = new ParcoursGlisse(domaine, depart, dureeMax, retourAuDepart,
                filtre);
        recherche.explorer(depart, 0, 0, false);
        return new Resultat(recherche.meilleurChemin, recherche.meilleuresDescentes,
                recherche.meilleureDuree);
    }

    /**
     * Explore récursivement tous les parcours possibles depuis un point.
     *
     * @param point          point courant
     * @param duree          durée accumulée, en minutes
     * @param descentes      nombre de descentes déjà réalisées
     * @param dernierTroncon {@code true} si le dernier arc emprunté est un tronçon de piste
     */
    private void explorer(int point, int duree, int descentes, boolean dernierTroncon) {
        if ((!retourAuDepart || point == depart) && estMeilleur(descentes, duree)) {
            meilleurChemin = List.copyOf(chemin);
            meilleuresDescentes = descentes;
            meilleureDuree = duree;
        }
        if (duree > dureeMax) {
            return;
        }
        if (retourAuDepart && (long) duree + retourMin[point] > dureeMax) {
            return;
        }
        if (descentes + tronconsRestants <= meilleuresDescentes) {
            return;
        }
        for (Arc arc : domaine.successeurs(point)) {
            if (!arc.estPraticable() || !filtre.accepte(arc)) {
                continue;
            }
            int indice = indiceArc.get(arc);
            if (usage[indice] >= USAGE_MAX) {
                continue;
            }
            int nouvelleDuree = duree + arc.duree();
            if (nouvelleDuree > dureeMax) {
                continue;
            }
            boolean troncon = arc instanceof TronconPiste;
            int nouvellesDescentes = descentes + (troncon && !dernierTroncon ? 1 : 0);
            usage[indice]++;
            if (troncon) {
                tronconsRestants--;
            }
            chemin.add(arc);
            explorer(arc.destination(), nouvelleDuree, nouvellesDescentes, troncon);
            chemin.remove(chemin.size() - 1);
            if (troncon) {
                tronconsRestants++;
            }
            usage[indice]--;
        }
    }

    /**
     * Indique si un parcours candidat est meilleur que le meilleur parcours connu.
     *
     * <p>Le nombre de descentes prime ; à nombre égal, la durée la plus courte est préférée.</p>
     *
     * @param descentes nombre de descentes du candidat
     * @param duree     durée du candidat
     * @return {@code true} si le candidat doit remplacer le meilleur parcours
     */
    private boolean estMeilleur(int descentes, int duree) {
        return descentes > meilleuresDescentes
                || (descentes == meilleuresDescentes && duree < meilleureDuree);
    }

    /**
     * Calcule, pour chaque point, le temps minimal de retour au départ.
     *
     * <p>Le calcul est un Dijkstra exécuté sur le graphe inversé : les prédécesseurs d'un point
     * sont explorés comme s'ils étaient des successeurs.</p>
     *
     * @param domaine domaine analysé
     * @param depart  point de départ
     * @param filtre  filtre d'arcs utilisables
     * @return un tableau indexé par indice de point, contenant le temps minimal de retour
     */
    private static int[] calculerRetourMin(Domaine domaine, int depart, FiltreArcs filtre) {
        int n = domaine.nbPoints();
        int[] distance = new int[n];
        Arrays.fill(distance, INFINI);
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
            for (Arc arc : domaine.predecesseurs(point)) {
                if (!arc.estPraticable() || !filtre.accepte(arc)) {
                    continue;
                }
                int precedent = arc.origine();
                int nouveauCout = cout + arc.duree();
                if (nouveauCout < distance[precedent]) {
                    distance[precedent] = nouveauCout;
                    file.add(new int[] {precedent, nouveauCout});
                }
            }
        }
        return distance;
    }
}
