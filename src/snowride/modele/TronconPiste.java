package snowride.modele;

/**
 * Tronçon d'une piste, c'est-à-dire un arc descendant emprunté à ski.
 *
 * <p>La praticabilité du tronçon est celle de sa piste : l'état n'est jamais recopié dans le
 * tronçon, ce qui garantit que la fermeture d'une piste s'applique immédiatement à tous ses
 * tronçons.</p>
 */
public final class TronconPiste extends Arc {

    private final Piste piste;

    /**
     * Crée un tronçon rattaché à une piste.
     *
     * @param piste       piste à laquelle appartient le tronçon
     * @param origine     indice du point d'origine
     * @param destination indice du point de destination
     * @param duree       durée du parcours, en minutes
     * @param distance    longueur du tronçon, en mètres
     */
    public TronconPiste(Piste piste, int origine, int destination, int duree, int distance) {
        super(origine, destination, duree, distance);
        this.piste = piste;
    }

    /**
     * Retourne la piste à laquelle appartient le tronçon.
     *
     * @return la piste du tronçon
     */
    public Piste piste() {
        return piste;
    }

    /**
     * Un tronçon est praticable si et seulement si sa piste est ouverte.
     *
     * @return l'état d'ouverture de la piste
     */
    @Override
    public boolean estPraticable() {
        return piste.estOuverte();
    }

    /**
     * Retourne une description lisible du tronçon.
     *
     * @return une chaîne du type {@code "Bleue du Plateau : 1 -> 2 (900 m, 4 min)"}
     */
    @Override
    public String toString() {
        return piste.nom() + " : " + super.toString();
    }
}
