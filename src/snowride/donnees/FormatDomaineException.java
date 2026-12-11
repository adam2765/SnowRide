package snowride.donnees;

/**
 * Exception levée lorsqu'un fichier de domaine ne respecte pas le format attendu.
 *
 * <p>L'exception porte le numéro de la ligne fautive, ce qui permet de localiser précisément
 * l'erreur dans le fichier. Le numéro vaut {@code 0} lorsque l'erreur ne concerne pas une ligne
 * précise (fichier illisible, absence totale de points).</p>
 */
public class FormatDomaineException extends Exception {

    private static final long serialVersionUID = 1L;

    /** Numéro de la ligne fautive, ou 0 si l'erreur ne concerne pas une ligne précise. */
    private final int ligne;

    /**
     * Crée une exception rattachée à une ligne du fichier.
     *
     * @param ligne   numéro de la ligne fautive, ou 0 si l'erreur est globale
     * @param message description de l'erreur
     */
    public FormatDomaineException(int ligne, String message) {
        super(message);
        this.ligne = ligne;
    }

    /**
     * Crée une exception rattachée à une ligne, en conservant la cause d'origine.
     *
     * @param ligne   numéro de la ligne fautive, ou 0 si l'erreur est globale
     * @param message description de l'erreur
     * @param cause   exception à l'origine de l'erreur
     */
    public FormatDomaineException(int ligne, String message, Throwable cause) {
        super(message, cause);
        this.ligne = ligne;
    }

    /**
     * Retourne le numéro de la ligne fautive.
     *
     * @return le numéro de ligne, ou 0 si l'erreur est globale
     */
    public int getLigne() {
        return ligne;
    }

    /**
     * Retourne le message d'erreur, préfixé par le numéro de ligne lorsqu'il est connu.
     *
     * @return le message complet de l'exception
     */
    @Override
    public String getMessage() {
        String message = super.getMessage();
        return ligne > 0 ? "ligne " + ligne + " : " + message : message;
    }
}
