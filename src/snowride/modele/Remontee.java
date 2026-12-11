package snowride.modele;

/**
 * Remontée mécanique, c'est-à-dire un arc montant emprunté par les skieurs.
 *
 * <p>Une remontée possède une capacité exprimée en skieurs par heure et un état d'ouverture qui
 * détermine directement sa praticabilité.</p>
 */
public final class Remontee extends Arc {

    private final String nom;
    private final TypeRemontee type;
    private final int capacite;
    private boolean ouverte;

    /**
     * Crée une remontée mécanique.
     *
     * @param nom         nom de la remontée
     * @param type        type de remontée
     * @param origine     indice du point d'origine (en bas)
     * @param destination indice du point de destination (en haut)
     * @param duree       durée de la montée, en minutes
     * @param distance    longueur de la remontée, en mètres
     * @param capacite    capacité, en skieurs par heure
     * @param ouverte     {@code true} si la remontée est ouverte
     */
    public Remontee(String nom, TypeRemontee type, int origine, int destination,
                    int duree, int distance, int capacite, boolean ouverte) {
        super(origine, destination, duree, distance);
        this.nom = nom;
        this.type = type;
        this.capacite = capacite;
        this.ouverte = ouverte;
    }

    /**
     * Retourne le nom de la remontée.
     *
     * @return le nom de la remontée
     */
    public String nom() {
        return nom;
    }

    /**
     * Retourne le type de la remontée.
     *
     * @return le type de remontée
     */
    public TypeRemontee type() {
        return type;
    }

    /**
     * Retourne la capacité de la remontée.
     *
     * @return la capacité, en skieurs par heure
     */
    public int capacite() {
        return capacite;
    }

    /**
     * Indique si la remontée est ouverte.
     *
     * @return {@code true} si la remontée est ouverte
     */
    public boolean estOuverte() {
        return ouverte;
    }

    /**
     * Modifie l'état d'ouverture de la remontée.
     *
     * @param ouverte {@code true} pour ouvrir la remontée, {@code false} pour la fermer
     */
    public void setOuverte(boolean ouverte) {
        this.ouverte = ouverte;
    }

    /**
     * Une remontée est praticable si et seulement si elle est ouverte.
     *
     * @return l'état d'ouverture de la remontée
     */
    @Override
    public boolean estPraticable() {
        return ouverte;
    }

    /**
     * Retourne une description lisible de la remontée.
     *
     * @return une chaîne du type {@code "Telesiege du Front (TELESIEGE) : 0 -> 1 (1500 m, 8 min)"}
     */
    @Override
    public String toString() {
        return nom + " (" + type + ") : " + super.toString();
    }
}
