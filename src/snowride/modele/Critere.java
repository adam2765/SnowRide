package snowride.modele;

/**
 * Critère de pondération d'un arc du graphe.
 *
 * <p>Le critère permet de choisir la grandeur utilisée comme poids dans les algorithmes de
 * plus court chemin : la durée ou la distance.</p>
 */
public enum Critere {

    /** Pondération par la durée du parcours, en minutes. */
    DUREE,

    /** Pondération par la distance du parcours, en mètres. */
    DISTANCE;

    /**
     * Retourne le poids de l'arc selon ce critère.
     *
     * @param a arc à pondérer
     * @return la durée ou la distance de l'arc, selon le critère
     */
    public int poids(Arc a) {
        return switch (this) {
            case DUREE -> a.duree();
            case DISTANCE -> a.distance();
        };
    }

    /**
     * Retourne l'unité du coût pour ce critère.
     *
     * @return {@code "min"} pour la durée, {@code "m"} pour la distance
     */
    public String unite() {
        return switch (this) {
            case DUREE -> "min";
            case DISTANCE -> "m";
        };
    }
}
