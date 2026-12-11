package snowride.algorithmes;

/**
 * Niveau de tension d'une remontée par rapport à sa capacité.
 */
public enum Statut {

    /** Charge inférieure au seuil de tension. */
    NORMALE,

    /** Charge comprise entre le seuil de tension et la capacité, inclus. */
    TENDUE,

    /** Charge supérieure à la capacité de la remontée. */
    SATUREE
}
