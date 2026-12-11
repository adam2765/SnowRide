package snowride.modele;

/**
 * Point remarquable d'un domaine skiable, c'est-à-dire un sommet du graphe orienté.
 *
 * <p>Chaque point possède un indice compris entre {@code 0} et {@code n - 1}, qui sert
 * d'identifiant interne dans les listes d'adjacence du {@link Domaine}, ainsi qu'un identifiant
 * textuel tel qu'il apparaît dans les fichiers de données.</p>
 */
public final class Point {

    private final int indice;
    private final String id;
    private final String nom;
    private final int altitude;
    private final boolean frontDeNeige;
    private final boolean borne;

    /**
     * Crée un point du domaine.
     *
     * @param indice        indice du point, entre 0 et n - 1
     * @param id            identifiant textuel utilisé dans les fichiers de données
     * @param nom           nom lisible du point
     * @param altitude      altitude du point, en mètres
     * @param frontDeNeige  {@code true} si le point est un front de neige
     * @param borne         {@code true} si le point est une borne
     */
    public Point(int indice, String id, String nom, int altitude, boolean frontDeNeige, boolean borne) {
        this.indice = indice;
        this.id = id;
        this.nom = nom;
        this.altitude = altitude;
        this.frontDeNeige = frontDeNeige;
        this.borne = borne;
    }

    /**
     * Retourne l'indice du point dans le domaine.
     *
     * @return l'indice, compris entre 0 et n - 1
     */
    public int indice() {
        return indice;
    }

    /**
     * Retourne l'identifiant textuel du point.
     *
     * @return l'identifiant tel qu'il figure dans le fichier de données
     */
    public String id() {
        return id;
    }

    /**
     * Retourne le nom lisible du point.
     *
     * @return le nom du point
     */
    public String nom() {
        return nom;
    }

    /**
     * Retourne l'altitude du point.
     *
     * @return l'altitude, en mètres
     */
    public int altitude() {
        return altitude;
    }

    /**
     * Indique si le point est un front de neige.
     *
     * @return {@code true} si le point est un front de neige
     */
    public boolean frontDeNeige() {
        return frontDeNeige;
    }

    /**
     * Indique si le point est une borne.
     *
     * @return {@code true} si le point est une borne
     */
    public boolean borne() {
        return borne;
    }

    /**
     * Retourne une description lisible du point.
     *
     * @return une chaîne du type {@code "F (Front de neige, 1650 m)"}
     */
    @Override
    public String toString() {
        return id + " (" + nom + ", " + altitude + " m)";
    }
}
