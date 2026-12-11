package snowride.modele;

/**
 * Demande de déplacement issue d'un scénario d'affluence.
 *
 * <p>Une demande exprime un nombre de skieurs par heure souhaitant rejoindre une destination
 * depuis un point du domaine. Les points sont désignés par leur indice.</p>
 *
 * @param origine          indice du point de départ
 * @param destination      indice du point d'arrivée
 * @param skieursParHeure  nombre de skieurs par heure
 */
public record Demande(int origine, int destination, int skieursParHeure) {

    /**
     * Valide une demande.
     *
     * @throws IllegalArgumentException si un indice est négatif ou si le nombre de skieurs
     *                                  n'est pas strictement positif
     */
    public Demande {
        if (origine < 0 || destination < 0) {
            throw new IllegalArgumentException("les indices de points doivent être positifs ou nuls");
        }
        if (skieursParHeure <= 0) {
            throw new IllegalArgumentException("le nombre de skieurs doit être strictement positif");
        }
    }
}
