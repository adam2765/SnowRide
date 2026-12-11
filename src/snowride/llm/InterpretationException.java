package snowride.llm;

/**
 * Exception levée lorsqu'une demande en langage naturel ne peut pas être interprétée.
 *
 * <p>Le message est destiné à l'usager ; il ne contient jamais de clé d'API.</p>
 */
public class InterpretationException extends Exception {

    private static final long serialVersionUID = 1L;

    /** Message lorsque les critères sont incohérents ou invalides. */
    public static final String MESSAGE_REJET =
            "critères rejetés, reformulez ou utilisez la saisie classique";

    /** Message lorsque le service LLM est indisponible. */
    public static final String MESSAGE_INDISPONIBLE =
            "service indisponible, utilisez la saisie classique des critères";

    /**
     * Crée une exception d'interprétation.
     *
     * @param message message lisible par l'usager
     */
    public InterpretationException(String message) {
        super(message);
    }

    /**
     * Crée un rejet de critères avec une raison précise.
     *
     * @param raison raison du rejet (point, niveau, critère…)
     * @return l'exception correspondante
     */
    public static InterpretationException rejet(String raison) {
        return new InterpretationException(MESSAGE_REJET + " (" + raison + ")");
    }
}
