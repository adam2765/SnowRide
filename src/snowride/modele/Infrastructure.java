package snowride.modele;

/**
 * Infrastructure d'accueil rattachée à un point du domaine skiable.
 *
 * <p>Une infrastructure ne participe pas au graphe : elle est simplement localisée sur un point
 * (par exemple une salle hors-sac ou un poste de secours).</p>
 */
public final class Infrastructure {

    private final String nom;
    private final TypeInfrastructure type;
    private final Point point;
    private boolean ouverte;

    /**
     * Crée une infrastructure rattachée à un point.
     *
     * @param nom     nom de l'infrastructure
     * @param type    type d'infrastructure
     * @param point   point du domaine où se trouve l'infrastructure
     * @param ouverte {@code true} si l'infrastructure est ouverte
     */
    public Infrastructure(String nom, TypeInfrastructure type, Point point, boolean ouverte) {
        this.nom = nom;
        this.type = type;
        this.point = point;
        this.ouverte = ouverte;
    }

    /**
     * Retourne le nom de l'infrastructure.
     *
     * @return le nom de l'infrastructure
     */
    public String nom() {
        return nom;
    }

    /**
     * Retourne le type de l'infrastructure.
     *
     * @return le type d'infrastructure
     */
    public TypeInfrastructure type() {
        return type;
    }

    /**
     * Retourne le point où se trouve l'infrastructure.
     *
     * @return le point d'implantation
     */
    public Point point() {
        return point;
    }

    /**
     * Indique si l'infrastructure est ouverte.
     *
     * @return {@code true} si l'infrastructure est ouverte
     */
    public boolean estOuverte() {
        return ouverte;
    }

    /**
     * Modifie l'état d'ouverture de l'infrastructure.
     *
     * @param ouverte {@code true} pour ouvrir l'infrastructure, {@code false} pour la fermer
     */
    public void setOuverte(boolean ouverte) {
        this.ouverte = ouverte;
    }

    /**
     * Retourne une description lisible de l'infrastructure.
     *
     * @return une chaîne du type {@code "Salle hors-sac du Refuge (SALLE_HORS_SAC, R)"}
     */
    @Override
    public String toString() {
        return nom + " (" + type + ", " + point.id() + (ouverte ? ", ouverte" : ", fermée") + ")";
    }
}
