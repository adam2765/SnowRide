package snowride;

/**
 * Interprète une demande en langage naturel en critères de recherche.
 */
public interface InterpreteurRequete {

    /**
     * Traduit une demande libre en critères.
     *
     * @param texte  demande de l'usager
     * @param domaine domaine permettant de vérifier les points
     * @return la demande interprétée et validée
     * @throws InterpretationException si la demande est incompréhensible ou invalide
     */
    DemandeInterpretee interpreter(String texte, Domaine domaine) throws InterpretationException;
}
