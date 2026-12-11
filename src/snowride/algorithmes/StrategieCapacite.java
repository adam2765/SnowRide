package snowride.algorithmes;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import snowride.modele.Arc;
import snowride.modele.Demande;
import snowride.modele.Domaine;
import snowride.modele.Infrastructure;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Remontee;
import snowride.modele.TronconPiste;

/**
 * Stratégies de modification de capacité et comparaison de scénarios.
 *
 * <p>Toutes les méthodes de modification renvoient un <strong>nouveau</strong> {@link Domaine} :
 * le domaine d'origine n'est jamais modifié. Les copies partagent les points, qui sont
 * immuables, mais dupliquent les pistes, les tronçons, les remontées et les infrastructures.</p>
 *
 * <p>La comparaison produite par {@link #comparer(Domaine, List)} évalue le domaine de référence
 * puis le doublement de chaque remontée, en indiquant à chaque fois le flot maximum, le goulot
 * (remontées de la coupe minimale), le taux de charge maximal et le nombre de remontées
 * saturées.</p>
 */
public final class StrategieCapacite {

    /**
     * Bilan d'une stratégie de capacité.
     *
     * @param strategie          nom de la stratégie
     * @param flotMax            flot maximum du domaine modifié, en skieurs par heure
     * @param goulot             remontées de la coupe minimale, séparées par {@code " + "}
     * @param tauxMax            taux de charge maximal observé, rapport charge / capacité
     * @param remonteesSaturees  nombre de remontées au statut {@link Statut#SATUREE}
     */
    public record Bilan(String strategie, int flotMax, String goulot, double tauxMax,
                        int remonteesSaturees) {

        /**
         * Valide un bilan.
         *
         * @throws IllegalArgumentException si une valeur numérique est négative
         */
        public Bilan {
            Objects.requireNonNull(strategie, "strategie");
            Objects.requireNonNull(goulot, "goulot");
            if (flotMax < 0 || tauxMax < 0 || remonteesSaturees < 0) {
                throw new IllegalArgumentException("les valeurs du bilan doivent être positives ou nulles");
            }
        }
    }

    /**
     * Classe utilitaire : aucune instance n'est créée.
     */
    private StrategieCapacite() {
    }

    /**
     * Compare le domaine de référence et le doublement de chacune de ses remontées.
     *
     * @param domaine  domaine de référence
     * @param demandes demandes du scénario
     * @return un bilan par stratégie : {@code "Aucune"} puis {@code "Doubler <nom>"}
     */
    public static List<Bilan> comparer(Domaine domaine, List<Demande> demandes) {
        Objects.requireNonNull(domaine, "domaine");
        List<Bilan> bilans = new ArrayList<>();
        bilans.add(evaluer("Aucune", domaine, demandes));
        for (Remontee remontee : domaine.remontees()) {
            bilans.add(evaluer("Doubler " + remontee.nom(), doubler(domaine, remontee), demandes));
        }
        return bilans;
    }

    /**
     * Évalue une stratégie sur un domaine donné.
     *
     * @param nom      nom de la stratégie
     * @param domaine  domaine modifié à évaluer
     * @param demandes demandes du scénario
     * @return le bilan de la stratégie
     */
    public static Bilan evaluer(String nom, Domaine domaine, List<Demande> demandes) {
        FlotMax.Resultat flot = FlotMax.calculer(domaine);
        List<IndicateurRemontee> indicateurs = AnalyseSaturation.analyser(domaine, demandes);
        double tauxMax = indicateurs.stream()
                .mapToDouble(IndicateurRemontee::taux)
                .max()
                .orElse(0.0);
        int saturees = (int) indicateurs.stream()
                .filter(indicateur -> indicateur.statut() == Statut.SATUREE)
                .count();
        String goulot = flot.coupeMinimale().isEmpty()
                ? "aucun"
                : flot.coupeMinimale().stream().map(Remontee::nom)
                        .collect(Collectors.joining(" + "));
        return new Bilan(nom, flot.flotMax(), goulot, tauxMax, saturees);
    }

    /**
     * Copie intégrale d'un domaine, sans partager les objets mutables.
     *
     * @param source domaine à copier
     * @return un nouveau domaine indépendant
     */
    public static Domaine copier(Domaine source) {
        return construire(source, StrategieCapacite::copieRemontee);
    }

    /**
     * Copie le domaine en portant la capacité d'une remontée à une nouvelle valeur.
     *
     * @param source   domaine d'origine
     * @param cible    remontée à modifier, appartenant au domaine d'origine
     * @param capacite nouvelle capacité, en skieurs par heure
     * @return un nouveau domaine modifié
     * @throws IllegalArgumentException si la remontée n'appartient pas au domaine
     */
    public static Domaine porterCapacite(Domaine source, Remontee cible, int capacite) {
        verifierPresente(source, cible);
        return construire(source, remontee -> remontee == cible
                ? new Remontee(remontee.nom(), remontee.type(), remontee.origine(),
                        remontee.destination(), remontee.duree(), remontee.distance(),
                        capacite, remontee.estOuverte())
                : copieRemontee(remontee));
    }

    /**
     * Copie le domaine en remplaçant une remontée par une remontée de capacité et de durée
     * différentes.
     *
     * @param source   domaine d'origine
     * @param cible    remontée à remplacer, appartenant au domaine d'origine
     * @param capacite nouvelle capacité, en skieurs par heure
     * @param duree    nouvelle durée, en minutes
     * @return un nouveau domaine modifié
     * @throws IllegalArgumentException si la remontée n'appartient pas au domaine
     */
    public static Domaine remplacer(Domaine source, Remontee cible, int capacite, int duree) {
        verifierPresente(source, cible);
        return construire(source, remontee -> remontee == cible
                ? new Remontee(remontee.nom(), remontee.type(), remontee.origine(),
                        remontee.destination(), duree, remontee.distance(), capacite,
                        remontee.estOuverte())
                : copieRemontee(remontee));
    }

    /**
     * Copie le domaine en ajoutant une remontée parallèle identique.
     *
     * @param source domaine d'origine
     * @param cible  remontée à doubler, appartenant au domaine d'origine
     * @return un nouveau domaine contenant une remontée supplémentaire
     * @throws IllegalArgumentException si la remontée n'appartient pas au domaine
     */
    public static Domaine doubler(Domaine source, Remontee cible) {
        Domaine copie = copier(source);
        Remontee originale = remonteeCopie(source, copie, cible);
        Remontee clone = copieRemontee(originale);
        copie.ajouterRemontee(clone);
        copie.ajouterArc(clone);
        return copie;
    }

    /**
     * Copie le domaine en fermant une remontée.
     *
     * @param source domaine d'origine
     * @param cible  remontée à fermer, appartenant au domaine d'origine
     * @return un nouveau domaine où la remontée est fermée
     * @throws IllegalArgumentException si la remontée n'appartient pas au domaine
     */
    public static Domaine fermer(Domaine source, Remontee cible) {
        Domaine copie = copier(source);
        remonteeCopie(source, copie, cible).setOuverte(false);
        return copie;
    }

    /**
     * Construit une copie du domaine en transformant chaque remontée.
     *
     * @param source         domaine d'origine
     * @param transformation fabrique de la remontée copiée
     * @return un nouveau domaine indépendant
     */
    private static Domaine construire(Domaine source,
                                      Function<Remontee, Remontee> transformation) {
        Objects.requireNonNull(source, "source");
        Domaine copie = new Domaine(source.nom(), source.nbPoints());
        for (Point point : source.points()) {
            copie.ajouterPoint(point);
        }

        Map<Piste, Piste> pistes = new IdentityHashMap<>();
        for (Piste piste : source.pistes()) {
            Piste copiePiste = new Piste(piste.nom(), piste.niveau(), piste.estOuverte());
            pistes.put(piste, copiePiste);
            copie.ajouterPiste(copiePiste);
        }

        for (Arc arc : source.tousLesArcs()) {
            if (arc instanceof TronconPiste troncon) {
                Piste copiePiste = pistes.get(troncon.piste());
                TronconPiste copieTroncon = new TronconPiste(copiePiste, troncon.origine(),
                        troncon.destination(), troncon.duree(), troncon.distance());
                copiePiste.ajouterTroncon(copieTroncon);
                copie.ajouterArc(copieTroncon);
            } else if (arc instanceof Remontee remontee) {
                Remontee copieRemontee = transformation.apply(remontee);
                copie.ajouterRemontee(copieRemontee);
                copie.ajouterArc(copieRemontee);
            }
        }

        for (Infrastructure infrastructure : source.infrastructures()) {
            Point point = copie.points().get(infrastructure.point().indice());
            copie.ajouterInfrastructure(new Infrastructure(infrastructure.nom(),
                    infrastructure.type(), point, infrastructure.estOuverte()));
        }
        for (String avertissement : source.avertissements()) {
            copie.ajouterAvertissement(avertissement);
        }
        return copie;
    }

    /**
     * Crée une copie indépendante d'une remontée.
     *
     * @param remontee remontée à copier
     * @return la copie
     */
    private static Remontee copieRemontee(Remontee remontee) {
        return new Remontee(remontee.nom(), remontee.type(), remontee.origine(),
                remontee.destination(), remontee.duree(), remontee.distance(),
                remontee.capacite(), remontee.estOuverte());
    }

    /**
     * Retrouve la copie d'une remontée dans un domaine copié.
     *
     * <p>Les copies conservent l'ordre des arcs du domaine d'origine, ce qui permet de retrouver
     * la remontée par son indice.</p>
     *
     * @param source domaine d'origine
     * @param copie  domaine copié
     * @param cible  remontée du domaine d'origine
     * @return la remontée correspondante dans la copie
     * @throws IllegalArgumentException si la remontée n'appartient pas au domaine
     */
    private static Remontee remonteeCopie(Domaine source, Domaine copie, Remontee cible) {
        int indice = source.tousLesArcs().indexOf(cible);
        if (indice < 0 || !(copie.tousLesArcs().get(indice) instanceof Remontee remontee)) {
            throw new IllegalArgumentException("remontée absente du domaine : " + cible);
        }
        return remontee;
    }

    /**
     * Vérifie qu'une remontée appartient bien au domaine.
     *
     * @param source domaine de référence
     * @param cible  remontée à vérifier
     * @throws IllegalArgumentException si la remontée est absente
     */
    private static void verifierPresente(Domaine source, Remontee cible) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(cible, "cible");
        if (!source.tousLesArcs().contains(cible)) {
            throw new IllegalArgumentException("remontée absente du domaine : " + cible);
        }
    }
}
