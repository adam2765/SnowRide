package snowride.modele;

import java.util.List;

/**
 * Itinéraire dans le graphe du domaine, résultat d'un calcul de plus court chemin.
 *
 * <p>Les arcs sont ordonnés du point de départ vers le point d'arrivée et le coût est la somme
 * de leurs poids selon le {@link Critere} utilisé.</p>
 *
 * @param arcs arcs empruntés, dans l'ordre du parcours
 * @param cout coût total de l'itinéraire
 */
public record Itineraire(List<Arc> arcs, int cout) {

    /**
     * Valide et fige l'itinéraire.
     *
     * @throws IllegalArgumentException si le coût est négatif
     */
    public Itineraire {
        arcs = List.copyOf(arcs);
        if (cout < 0) {
            throw new IllegalArgumentException("le coût d'un itinéraire ne peut pas être négatif");
        }
    }
}
