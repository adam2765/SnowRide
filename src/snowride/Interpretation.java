package snowride;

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
        if ("LLM".equals(source)) {
            return "interprété par LLM (" + modele + ", "
                    + String.format(Locale.ROOT, "%.1f", dureeSecondes) + " s)";
        }
        return "interprété par mots-clés (repli)";
    }
}
