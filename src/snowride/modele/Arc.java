package snowride.modele;

/**
 * Arc du graphe orienté représentant un déplacement entre deux points du domaine.
 *
 * <p>Un arc est identifié par les indices de son point d'origine et de son point de destination.
 * Il porte une durée et une distance, et sait dire s'il est actuellement praticable. Les deux
 * sous-classes concrètes sont {@link TronconPiste} (descente à ski) et {@link Remontee}.</p>
 */
public abstract class Arc {

    private final int origine;
    private final int destination;
    private final int duree;
    private final int distance;

    /**
     * Crée un arc entre deux points du domaine.
     *
     * @param origine     indice du point d'origine
     * @param destination indice du point de destination
     * @param duree       durée du parcours, en minutes
     * @param distance    longueur de l'arc, en mètres
     */
    protected Arc(int origine, int destination, int duree, int distance) {
        this.origine = origine;
        this.destination = destination;
        this.duree = duree;
        this.distance = distance;
    }

    /**
     * Retourne l'indice du point d'origine.
     *
     * @return l'indice du point d'origine
     */
    public int origine() {
        return origine;
    }

    /**
     * Retourne l'indice du point de destination.
     *
     * @return l'indice du point de destination
     */
    public int destination() {
        return destination;
    }

    /**
     * Retourne la durée du parcours.
     *
     * @return la durée, en minutes
     */
    public int duree() {
        return duree;
    }

    /**
     * Retourne la longueur de l'arc.
     *
     * @return la distance, en mètres
     */
    public int distance() {
        return distance;
    }

    /**
     * Indique si l'arc peut être emprunté actuellement.
     *
     * @return {@code true} si l'arc est praticable
     */
    public abstract boolean estPraticable();

    /**
     * Retourne une description lisible de l'arc.
     *
     * @return une chaîne du type {@code "0 -> 1 (1500 m, 8 min)"}
     */
    @Override
    public String toString() {
        return origine + " -> " + destination + " (" + distance + " m, " + duree + " min)";
    }
}
