package snowride.llm;

import java.util.Objects;
import snowride.modele.Critere;
import snowride.modele.Domaine;
import snowride.modele.Niveau;

/**
 * Demande de l'usager traduite en critères exploitables par les algorithmes.
 *
 * <p>Les points sont désignés par leur identifiant textuel. L'arrivée et la durée maximale sont
 * optionnelles selon le type de demande.</p>
 *
 * @param type      type de demande
 * @param depart    identifiant du point de départ
 * @param arrivee   identifiant du point d'arrivée, ou {@code null} pour un parcours
 * @param critere   critère durée ou distance
 * @param niveauMax niveau maximal optionnel
 * @param dureeMax  durée maximale en minutes pour un parcours, sinon {@code null}
 * @param retour    {@code true} si le parcours doit revenir au départ
 */
public record DemandeInterpretee(TypeDemande type, String depart, String arrivee,
                                 Critere critere, Niveau niveauMax, Integer dureeMax,
                                 boolean retour) {

    /**
     * Valide les champs indispensables.
     */
    public DemandeInterpretee {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(critere, "critere");
        if (depart == null || depart.isBlank()) {
            throw new IllegalArgumentException("départ manquant");
        }
    }

    /**
     * Vérifie la cohérence de la demande avec le domaine.
     *
     * @param domaine domaine utilisé pour résoudre les identifiants
     * @throws InterpretationException si un point est inconnu ou si le type est incohérent
     */
    public void valider(Domaine domaine) throws InterpretationException {
        if (domaine.indexPoint(depart) < 0) {
            throw InterpretationException.rejet("point inconnu : " + depart);
        }
        if (type == TypeDemande.ITINERAIRE) {
            if (arrivee == null || arrivee.isBlank()) {
                throw InterpretationException.rejet("arrivée manquante");
            }
            if (domaine.indexPoint(arrivee) < 0) {
                throw InterpretationException.rejet("point inconnu : " + arrivee);
            }
            if (dureeMax != null) {
                throw InterpretationException.rejet("durée incohérente pour un itinéraire");
            }
        } else {
            if (arrivee != null && !arrivee.isBlank()) {
                throw InterpretationException.rejet("arrivée incohérente pour un parcours");
            }
            if (dureeMax == null) {
                throw InterpretationException.rejet("durée manquante");
            }
            if (dureeMax <= 0) {
                throw InterpretationException.rejet("durée invalide");
            }
        }
    }
}
