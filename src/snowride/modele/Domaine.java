package snowride.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Domaine skiable modélisé par un graphe orienté pondéré, éventuellement un multigraphe.
 *
 * <p>Les sommets sont des {@link Point} indicés de {@code 0} à {@code n - 1}. Les arcs sont des
 * {@link TronconPiste} (descentes) ou des {@link Remontee} (montées). Le domaine maintient à la
 * fois les listes de successeurs et de prédécesseurs, indexées par l'indice des points, afin de
 * permettre les parcours dans les deux sens.</p>
 *
 * <p>Un domaine est construit par un {@link snowride.donnees.ChargeurDomaine} : les points doivent être ajoutés
 * avant les arcs, et les indices doivent être attribués dans l'ordre.</p>
 */
public final class Domaine {

    private final String nom;
    private final List<Point> points;
    private final List<Arc>[] successeurs;
    private final List<Arc>[] predecesseurs;
    private final List<Arc> tousLesArcs = new ArrayList<>();
    private final Map<String, Integer> indexParId = new HashMap<>();
    private final List<Piste> pistes = new ArrayList<>();
    private final List<Remontee> remontees = new ArrayList<>();
    private final List<Infrastructure> infrastructures = new ArrayList<>();
    private final List<String> avertissements = new ArrayList<>();

    /**
     * Crée un domaine vide pouvant accueillir un nombre fixé de points.
     *
     * @param nom      nom du domaine
     * @param nbPoints nombre de points que le domaine contiendra
     * @throws IllegalArgumentException si {@code nbPoints} est négatif
     */
    @SuppressWarnings("unchecked")
    public Domaine(String nom, int nbPoints) {
        if (nbPoints < 0) {
            throw new IllegalArgumentException("nbPoints doit être positif ou nul");
        }
        this.nom = nom;
        this.points = new ArrayList<>(nbPoints);
        this.successeurs = (List<Arc>[]) new List<?>[nbPoints];
        this.predecesseurs = (List<Arc>[]) new List<?>[nbPoints];
        for (int i = 0; i < nbPoints; i++) {
            successeurs[i] = new ArrayList<>();
            predecesseurs[i] = new ArrayList<>();
        }
    }

    /**
     * Retourne le nom du domaine.
     *
     * @return le nom du domaine
     */
    public String nom() {
        return nom;
    }

    /**
     * Retourne le nombre de points du domaine.
     *
     * @return le nombre de sommets du graphe
     */
    public int nbPoints() {
        return points.size();
    }

    /**
     * Retourne l'indice du point portant l'identifiant donné.
     *
     * @param id identifiant textuel du point
     * @return l'indice du point, ou -1 si aucun point ne porte cet identifiant
     */
    public int indexPoint(String id) {
        return indexParId.getOrDefault(id, -1);
    }

    /**
     * Retourne la liste des points du domaine, dans l'ordre des indices.
     *
     * @return une liste non modifiable de points
     */
    public List<Point> points() {
        return Collections.unmodifiableList(points);
    }

    /**
     * Retourne les arcs sortant d'un point.
     *
     * @param indice indice du point
     * @return la liste non modifiable des arcs dont ce point est l'origine
     * @throws IllegalArgumentException si l'indice ne correspond à aucun point
     */
    public List<Arc> successeurs(int indice) {
        verifierIndice(indice);
        return Collections.unmodifiableList(successeurs[indice]);
    }

    /**
     * Retourne les arcs entrant dans un point.
     *
     * @param indice indice du point
     * @return la liste non modifiable des arcs dont ce point est la destination
     * @throws IllegalArgumentException si l'indice ne correspond à aucun point
     */
    public List<Arc> predecesseurs(int indice) {
        verifierIndice(indice);
        return Collections.unmodifiableList(predecesseurs[indice]);
    }

    /**
     * Retourne tous les arcs du domaine, dans l'ordre de chargement.
     *
     * @return une liste non modifiable de tous les arcs
     */
    public List<Arc> tousLesArcs() {
        return Collections.unmodifiableList(tousLesArcs);
    }

    /**
     * Retourne les pistes du domaine.
     *
     * @return une liste non modifiable de pistes
     */
    public List<Piste> pistes() {
        return Collections.unmodifiableList(pistes);
    }

    /**
     * Retourne les remontées mécaniques du domaine.
     *
     * @return une liste non modifiable de remontées
     */
    public List<Remontee> remontees() {
        return Collections.unmodifiableList(remontees);
    }

    /**
     * Retourne les infrastructures du domaine.
     *
     * @return une liste non modifiable d'infrastructures
     */
    public List<Infrastructure> infrastructures() {
        return Collections.unmodifiableList(infrastructures);
    }

    /**
     * Retourne les avertissements relevés lors du chargement.
     *
     * <p>Un avertissement ne bloque pas le chargement : il signale une anomalie non fatale,
     * comme l'absence de front de neige ou un domaine non fortement connexe.</p>
     *
     * @return une liste non modifiable d'avertissements
     */
    public List<String> avertissements() {
        return Collections.unmodifiableList(avertissements);
    }

    /**
     * Ajoute un point au domaine.
     *
     * <p>Les points doivent être ajoutés dans l'ordre de leurs indices, avant tout arc.</p>
     *
     * @param point point à ajouter
     * @throws IllegalArgumentException si l'indice n'est pas le prochain indice attendu ou si
     *                                  l'identifiant est déjà utilisé
     */
    public void ajouterPoint(Point point) {
        Objects.requireNonNull(point, "point");
        if (point.indice() != points.size()) {
            throw new IllegalArgumentException(
                    "indice de point incohérent : attendu " + points.size() + ", reçu " + point.indice());
        }
        if (indexParId.containsKey(point.id())) {
            throw new IllegalArgumentException("identifiant de point en double : " + point.id());
        }
        points.add(point);
        indexParId.put(point.id(), point.indice());
    }

    /**
     * Ajoute un arc au domaine et met à jour les listes d'adjacence.
     *
     * @param arc arc à ajouter
     * @throws IllegalArgumentException si l'origine ou la destination ne correspond à aucun point
     */
    public void ajouterArc(Arc arc) {
        Objects.requireNonNull(arc, "arc");
        verifierIndice(arc.origine());
        verifierIndice(arc.destination());
        tousLesArcs.add(arc);
        successeurs[arc.origine()].add(arc);
        predecesseurs[arc.destination()].add(arc);
    }

    /**
     * Ajoute une piste au domaine.
     *
     * @param piste piste à ajouter
     */
    public void ajouterPiste(Piste piste) {
        pistes.add(Objects.requireNonNull(piste, "piste"));
    }

    /**
     * Ajoute une remontée mécanique au domaine.
     *
     * @param remontee remontée à ajouter
     */
    public void ajouterRemontee(Remontee remontee) {
        remontees.add(Objects.requireNonNull(remontee, "remontee"));
    }

    /**
     * Ajoute une infrastructure au domaine.
     *
     * @param infrastructure infrastructure à ajouter
     */
    public void ajouterInfrastructure(Infrastructure infrastructure) {
        infrastructures.add(Objects.requireNonNull(infrastructure, "infrastructure"));
    }

    /**
     * Enregistre un avertissement relevé lors du chargement.
     *
     * <p>Méthode réservée au {@link snowride.donnees.ChargeurDomaine}.</p>
     *
     * @param avertissement message d'avertissement
     */
    public void ajouterAvertissement(String avertissement) {
        avertissements.add(Objects.requireNonNull(avertissement, "avertissement"));
    }

    /**
     * Vérifie qu'un indice correspond bien à un point du domaine.
     *
     * @param indice indice à vérifier
     * @throws IllegalArgumentException si l'indice est hors du domaine
     */
    private void verifierIndice(int indice) {
        if (indice < 0 || indice >= points.size()) {
            throw new IllegalArgumentException("indice de point hors domaine : " + indice);
        }
    }

    /**
     * Retourne une description lisible du domaine.
     *
     * @return une chaîne du type {@code "Domaine du Col (5 points, 8 arcs)"}
     */
    @Override
    public String toString() {
        return nom + " (" + nbPoints() + " points, " + tousLesArcs.size() + " arcs)";
    }
}
