package snowride.llm;

import snowride.modele.Domaine;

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

    /**
     * Indique la source de l'interpréteur.
     *
     * @return « LLM » ou « mots-clés »
     */
    default String source() {
        return "mots-clés";
    }

    /**
     * Indique le modèle utilisé, si l'interpréteur est un LLM.
     *
     * @return le nom du modèle, ou une chaîne vide
     */
    default String modele() {
        return "";
    }

    /**
     * Interprète la demande en mesurant la durée et en conservant la source.
     *
     * @param texte  demande de l'usager
     * @param domaine domaine permettant de vérifier les points
     * @return l'interprétation complète
     * @throws InterpretationException si la demande est invalide ou le service indisponible
     */
    default Interpretation interpreterAvecDetails(String texte, Domaine domaine)
            throws InterpretationException {
        long debut = System.nanoTime();
        DemandeInterpretee demande = interpreter(texte, domaine);
        double duree = (System.nanoTime() - debut) / 1_000_000_000.0;
        return new Interpretation(demande, source(), modele(), duree);
    }
}
