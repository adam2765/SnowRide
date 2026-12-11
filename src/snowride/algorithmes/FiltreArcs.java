package snowride.algorithmes;

import snowride.modele.Arc;


/**
 * Filtre permettant de sélectionner les arcs d'un domaine.
 *
 * <p>Utilisation typique : ne conserver que les arcs praticables, ou seulement les remontées.</p>
 * <pre>{@code
 * FiltreArcs praticables = Arc::estPraticable;
 * FiltreArcs remontees = arc -> arc instanceof Remontee;
 * }</pre>
 */
@FunctionalInterface
public interface FiltreArcs {

    /**
     * Indique si un arc satisfait le filtre.
     *
     * @param a arc à tester
     * @return {@code true} si l'arc est accepté par le filtre
     */
    boolean accepte(Arc a);
}
