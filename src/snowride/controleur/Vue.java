package snowride.controleur;

import java.util.List;

import snowride.algorithmes.IndicateurRemontee;
import snowride.algorithmes.ParcoursGlisse;
import snowride.modele.Itineraire;
import snowride.modele.Point;

/**
 * Contrat de la couche vue du modèle MVC.
 *
 * <p>Les contrôleurs ne connaissent que cette interface : ils transmettent des résultats
 * métier sans savoir si l'affichage est une console ou une fenêtre JavaFX.</p>
 */
public interface Vue {

    /**
     * Affiche un itinéraire calculé par un plus court chemin.
     *
     * @param itineraire itinéraire à afficher
     */
    void afficherItineraire(Itineraire itineraire);

    /**
     * Affiche un parcours de glisse.
     *
     * @param resultat résultat du parcours
     */
    void afficherItineraire(ParcoursGlisse.Resultat resultat);

    /**
     * Affiche les points devenus inaccessibles après une fermeture.
     *
     * @param pointsInaccessibles points concernés
     */
    void afficherConsequences(List<Point> pointsInaccessibles);

    /**
     * Affiche les indicateurs de saturation des remontées.
     *
     * @param indicateurs indicateurs à afficher
     */
    void afficherIndicateurs(List<IndicateurRemontee> indicateurs);

    /**
     * Affiche la source d'une interprétation de demande libre.
     *
     * @param description description de la source
     */
    default void afficherSourceInterpretation(String description) {
    }

    /**
     * Affiche un message d'erreur ou d'information.
     *
     * @param message message à afficher
     */
    void afficherErreur(String message);
}
