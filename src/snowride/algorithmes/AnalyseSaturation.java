package snowride.algorithmes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import snowride.modele.Arc;
import snowride.modele.Critere;
import snowride.modele.Demande;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;
import snowride.modele.Remontee;

/**
 * Analyse de la saturation des remontées pour un scénario d'affluence.
 *
 * <p>L'analyse applique l'hypothèse H18 : chaque skieur emprunte le plus court chemin en durée
 * entre son origine et sa destination. La charge de chaque demande est ajoutée aux remontées de
 * ce chemin. Lorsque plusieurs remontées praticables relient les mêmes points (remontées
 * doublées), la charge est répartie au prorata de leurs capacités.</p>
 *
 * <p>Une demande sans chemin praticable n'est pas servie : elle est signalée dans le résultat
 * détaillé et n'ajoute aucune charge.</p>
 */
public final class AnalyseSaturation {

    /**
     * Seuil de tension : une remontée chargée à 85 % ou plus est considérée comme tendue.
     */
    public static final double SEUIL_TENDU = 0.85;

    /**
     * Résultat détaillé d'une analyse de saturation.
     *
     * @param indicateurs         indicateurs de charge, une entrée par remontée du domaine
     * @param demandesNonServies  demandes sans chemin praticable
     */
    public record Resultat(List<IndicateurRemontee> indicateurs, List<Demande> demandesNonServies) {

        /**
         * Fige le résultat.
         */
        public Resultat {
            indicateurs = List.copyOf(indicateurs);
            demandesNonServies = List.copyOf(demandesNonServies);
        }
    }

    /**
     * Classe utilitaire : aucune instance n'est créée.
     */
    private AnalyseSaturation() {
    }

    /**
     * Analyse la charge de chaque remontée.
     *
     * @param domaine  domaine analysé
     * @param demandes demandes du scénario
     * @return un indicateur par remontée, dans l'ordre du domaine
     */
    public static List<IndicateurRemontee> analyser(Domaine domaine, List<Demande> demandes) {
        return analyserAvecDetail(domaine, demandes).indicateurs();
    }

    /**
     * Analyse la charge de chaque remontée en conservant la liste des demandes non servies.
     *
     * @param domaine  domaine analysé
     * @param demandes demandes du scénario
     * @return les indicateurs et les demandes sans chemin
     */
    public static Resultat analyserAvecDetail(Domaine domaine, List<Demande> demandes) {
        Objects.requireNonNull(domaine, "domaine");
        Objects.requireNonNull(demandes, "demandes");

        Map<Remontee, Double> charges = new LinkedHashMap<>();
        for (Remontee remontee : domaine.remontees()) {
            charges.put(remontee, 0.0);
        }

        FlotMax.Resultat flot = FlotMax.calculer(domaine);
        Set<Remontee> coupe = new HashSet<>(flot.coupeMinimale());
        List<Demande> nonServies = new ArrayList<>();

        for (Demande demande : demandes) {
            Optional<Itineraire> chemin = PlusCourtChemin.chercher(domaine, demande.origine(),
                    demande.destination(), Critere.DUREE, Arc::estPraticable);
            if (chemin.isEmpty()) {
                nonServies.add(demande);
                continue;
            }
            for (Arc arc : chemin.orElseThrow().arcs()) {
                if (arc instanceof Remontee remontee) {
                    repartir(domaine, remontee, demande.skieursParHeure(), charges);
                }
            }
        }

        List<IndicateurRemontee> indicateurs = new ArrayList<>();
        for (Remontee remontee : domaine.remontees()) {
            int charge = (int) Math.round(charges.getOrDefault(remontee, 0.0));
            double taux = remontee.capacite() > 0
                    ? (double) charge / remontee.capacite()
                    : 0.0;
            indicateurs.add(new IndicateurRemontee(remontee, charge, taux, statut(taux),
                    coupe.contains(remontee)));
        }
        return new Resultat(indicateurs, nonServies);
    }

    /**
     * Répartit une charge entre les remontées parallèles praticables, au prorata des capacités.
     *
     * @param domaine   domaine analysé
     * @param remontee  remontée empruntée par le plus court chemin
     * @param skieurs   charge de la demande, en skieurs par heure
     * @param charges   charges cumulées, mises à jour
     */
    private static void repartir(Domaine domaine, Remontee remontee, int skieurs,
                                 Map<Remontee, Double> charges) {
        List<Remontee> paralleles = new ArrayList<>();
        int capaciteTotale = 0;
        for (Remontee candidate : domaine.remontees()) {
            if (candidate.estPraticable()
                    && candidate.origine() == remontee.origine()
                    && candidate.destination() == remontee.destination()) {
                paralleles.add(candidate);
                capaciteTotale += candidate.capacite();
            }
        }
        if (capaciteTotale <= 0) {
            return;
        }
        for (Remontee candidate : paralleles) {
            charges.merge(candidate,
                    (double) skieurs * candidate.capacite() / capaciteTotale,
                    Double::sum);
        }
    }

    /**
     * Détermine le statut correspondant à un taux de charge.
     *
     * @param taux rapport charge / capacité
     * @return {@link Statut#NORMALE} sous 85 %, {@link Statut#TENDUE} de 85 % à 100 % inclus,
     *         {@link Statut#SATUREE} au-delà
     */
    public static Statut statut(double taux) {
        if (taux < SEUIL_TENDU) {
            return Statut.NORMALE;
        }
        if (taux <= 1.0) {
            return Statut.TENDUE;
        }
        return Statut.SATUREE;
    }
}
