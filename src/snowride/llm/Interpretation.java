package snowride.llm;

import java.util.Locale;

/**
 * Résultat d'une interprétation de demande libre, avec sa provenance.
 *
 * @param demande        critères interprétés
 * @param source         source de l'interprétation
 * @param modele         modèle utilisé pour le LLM, ou chaîne vide
 * @param dureeSecondes  durée de l'interprétation en secondes
 */
public record Interpretation(DemandeInterpretee demande, String source, String modele,
                             double dureeSecondes) {

    /**
     * Décrit la provenance pour l'interface.
     *
     * @return « interprété par LLM (modèle X, N s) » ou « interprété par mots-clés (repli) »
     */
    public String description() {
        return description(source, modele, dureeSecondes);
    }

    /**
     * Décrit une provenance d'interprétation sans demande associée.
     *
     * @param source        source de l'interprétation
     * @param modele        modèle utilisé
     * @param dureeSecondes durée en secondes
     * @return la description lisible
     */
    public static String description(String source, String modele, double dureeSecondes) {
        if ("LLM".equals(source)) {
            return "interprété par LLM (" + modele + ", "
                    + String.format(Locale.ROOT, "%.1f", dureeSecondes) + " s)";
        }
        return "interprété par mots-clés (repli)";
    }
}
