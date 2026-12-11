package snowride.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Piste du domaine skiable, constituée d'un ou plusieurs {@link TronconPiste}.
 *
 * <p>L'état d'ouverture est porté par la piste et non par ses tronçons : un tronçon consulte
 * toujours l'état courant de sa piste via {@link TronconPiste#estPraticable()}. Une fermeture
 * de piste est donc immédiatement visible sur tous ses tronçons.</p>
 */
public final class Piste {

    private final String nom;
    private final Niveau niveau;
    private boolean ouverte;
    private final List<TronconPiste> troncons = new ArrayList<>();

    /**
     * Crée une piste.
     *
     * @param nom     nom de la piste
     * @param niveau  niveau de difficulté
     * @param ouverte {@code true} si la piste est ouverte
     */
    public Piste(String nom, Niveau niveau, boolean ouverte) {
        this.nom = nom;
        this.niveau = niveau;
        this.ouverte = ouverte;
    }

    /**
     * Retourne le nom de la piste.
     *
     * @return le nom de la piste
     */
    public String nom() {
        return nom;
    }

    /**
     * Retourne le niveau de difficulté de la piste.
     *
     * @return le niveau de la piste
     */
    public Niveau niveau() {
        return niveau;
    }

    /**
     * Indique si la piste est ouverte.
     *
     * @return {@code true} si la piste est ouverte
     */
    public boolean estOuverte() {
        return ouverte;
    }

    /**
     * Modifie l'état d'ouverture de la piste.
     *
     * @param ouverte {@code true} pour ouvrir la piste, {@code false} pour la fermer
     */
    public void setOuverte(boolean ouverte) {
        this.ouverte = ouverte;
    }

    /**
     * Retourne la liste des tronçons de la piste.
     *
     * @return une liste non modifiable de tronçons
     */
    public List<TronconPiste> troncons() {
        return Collections.unmodifiableList(troncons);
    }

    /**
     * Ajoute un tronçon à la piste.
     *
     * @param troncon tronçon à ajouter
     */
    public void ajouterTroncon(TronconPiste troncon) {
        troncons.add(troncon);
    }

    /**
     * Retourne une description lisible de la piste.
     *
     * @return une chaîne du type {@code "Bleue du Plateau (BLEU, ouverte)"}
     */
    @Override
    public String toString() {
        return nom + " (" + niveau + (ouverte ? ", ouverte" : ", fermée") + ")";
    }
}
