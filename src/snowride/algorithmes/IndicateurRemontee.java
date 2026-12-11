package snowride.algorithmes;

import java.util.Objects;

import snowride.modele.Remontee;

/**
 * Indicateur de charge d'une remontée pour un scénario d'affluence.
 *
 * <p>Le taux est le rapport entre la charge affectée et la capacité de la remontée : un taux de
 * {@code 0.9} correspond à 90 % de la capacité. Le statut en découle selon le seuil défini par
 * {@link AnalyseSaturation#SEUIL_TENDU}.</p>
 *
 * @param remontee           remontée observée
 * @param charge             charge affectée, en skieurs par heure
 * @param taux               rapport charge / capacité
 * @param statut             niveau de tension
 * @param dansCoupeMinimale  {@code true} si la remontée appartient à la coupe minimale
 */
public record IndicateurRemontee(Remontee remontee, int charge, double taux, Statut statut,
                                 boolean dansCoupeMinimale) {

    /**
     * Valide un indicateur.
     *
     * @throws IllegalArgumentException si la charge ou le taux est négatif
     */
    public IndicateurRemontee {
        Objects.requireNonNull(remontee, "remontee");
        Objects.requireNonNull(statut, "statut");
        if (charge < 0 || taux < 0) {
            throw new IllegalArgumentException("la charge et le taux doivent être positifs ou nuls");
        }
    }
}
