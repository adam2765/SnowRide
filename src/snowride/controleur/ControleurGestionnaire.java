package snowride.controleur;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import snowride.algorithmes.Accessibilite;
import snowride.algorithmes.AnalyseSaturation;
import snowride.algorithmes.IndicateurRemontee;
import snowride.algorithmes.StrategieCapacite;
import snowride.donnees.ChargeurAffluence;
import snowride.donnees.FormatDomaineException;
import snowride.modele.Arc;
import snowride.modele.Demande;
import snowride.modele.Domaine;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Remontee;

/**
 * Contrôleur des actions du profil gestionnaire.
 *
 * <p>Il modifie l'état des pistes et remontées, étudie les conséquences d'une fermeture et
 * analyse la saturation à partir d'un scénario d'affluence.</p>
 */
public final class ControleurGestionnaire {

    private final Domaine domaine;
    private final Vue vue;
    private List<Demande> demandes = List.of();
    private Path scenario;
    private AnalyseSaturation.Resultat dernierResultat;

    /**
     * Crée un contrôleur gestionnaire.
     *
     * @param domaine domaine géré
     * @param vue     vue à notifier
     */
    public ControleurGestionnaire(Domaine domaine, Vue vue) {
        this.domaine = domaine;
        this.vue = vue;
    }

    /**
     * Ferme une piste.
     *
     * @param nom nom de la piste
     * @return {@code true} si la piste a été trouvée
     */
    public boolean fermerPiste(String nom) {
        return changerPiste(nom, false);
    }

    /**
     * Ouvre une piste.
     *
     * @param nom nom de la piste
     * @return {@code true} si la piste a été trouvée
     */
    public boolean ouvrirPiste(String nom) {
        return changerPiste(nom, true);
    }

    /**
     * Ferme une remontée.
     *
     * @param nom nom de la remontée
     * @return {@code true} si la remontée a été trouvée
     */
    public boolean fermerRemontee(String nom) {
        return changerRemontee(nom, false);
    }

    /**
     * Ouvre une remontée.
     *
     * @param nom nom de la remontée
     * @return {@code true} si la remontée a été trouvée
     */
    public boolean ouvrirRemontee(String nom) {
        return changerRemontee(nom, true);
    }

    /**
     * Ferme une piste et affiche les points devenus inaccessibles.
     *
     * @param nomPiste nom de la piste à fermer
     * @return les points devenus inaccessibles
     */
    public List<Point> etudierFermeture(String nomPiste) {
        Piste piste = trouverPiste(nomPiste);
        if (piste == null) {
            vue.afficherErreur("Piste inconnue : " + nomPiste);
            return List.of();
        }
        List<Point> avant = Accessibilite.pointsInaccessibles(domaine, Arc::estPraticable);
        piste.setOuverte(false);
        List<Point> apres = Accessibilite.pointsInaccessibles(domaine, Arc::estPraticable);
        List<Point> nouveaux = new ArrayList<>();
        for (Point point : apres) {
            boolean dejaInaccessible = avant.stream()
                    .anyMatch(ancien -> ancien.indice() == point.indice());
            if (!dejaInaccessible) {
                nouveaux.add(point);
            }
        }
        vue.afficherConsequences(nouveaux);
        return nouveaux;
    }

    /**
     * Charge un scénario d'affluence.
     *
     * @param fichier fichier de scénario
     * @throws FormatDomaineException si le fichier est invalide
     */
    public void chargerScenario(Path fichier) throws FormatDomaineException {
        demandes = ChargeurAffluence.charger(fichier, domaine);
        scenario = fichier;
        dernierResultat = null;
    }

    /**
     * Charge un scénario puis analyse la saturation.
     *
     * @param fichier fichier de scénario
     * @return les indicateurs calculés
     * @throws FormatDomaineException si le fichier est invalide
     */
    public List<IndicateurRemontee> analyserSaturation(Path fichier)
            throws FormatDomaineException {
        chargerScenario(fichier);
        return analyserSaturation();
    }

    /**
     * Analyse la saturation du scénario déjà chargé.
     *
     * @return les indicateurs calculés, ou une liste vide sans scénario
     */
    public List<IndicateurRemontee> analyserSaturation() {
        if (demandes.isEmpty()) {
            vue.afficherErreur("Chargez d'abord un scénario d'affluence.");
            return List.of();
        }
        dernierResultat = AnalyseSaturation.analyserAvecDetail(domaine, demandes);
        vue.afficherIndicateurs(dernierResultat.indicateurs());
        return dernierResultat.indicateurs();
    }

    /**
     * Compare les stratégies d'amélioration.
     *
     * @return les bilans, ou une liste vide sans scénario
     */
    public List<StrategieCapacite.Bilan> comparerStrategies() {
        if (demandes.isEmpty()) {
            vue.afficherErreur("Chargez d'abord un scénario d'affluence.");
            return List.of();
        }
        return StrategieCapacite.comparer(domaine, demandes);
    }

    /**
     * Indique si un scénario est chargé.
     *
     * @return {@code true} si un scénario est chargé
     */
    public boolean aUnScenario() {
        return !demandes.isEmpty();
    }

    /**
     * Retourne le dernier résultat détaillé d'analyse.
     *
     * @return le dernier résultat, ou {@code null}
     */
    public AnalyseSaturation.Resultat dernierResultat() {
        return dernierResultat;
    }

    /**
     * Retourne le scénario chargé.
     *
     * @return le chemin du scénario, ou {@code null}
     */
    public Path scenario() {
        return scenario;
    }

    /**
     * Change l'état d'une piste.
     *
     * @param nom     nom de la piste
     * @param ouverte nouvel état
     * @return {@code true} si la piste a été trouvée
     */
    private boolean changerPiste(String nom, boolean ouverte) {
        Piste piste = trouverPiste(nom);
        if (piste == null) {
            vue.afficherErreur("Piste inconnue : " + nom);
            return false;
        }
        piste.setOuverte(ouverte);
        return true;
    }

    /**
     * Change l'état d'une remontée.
     *
     * @param nom     nom de la remontée
     * @param ouverte nouvel état
     * @return {@code true} si la remontée a été trouvée
     */
    private boolean changerRemontee(String nom, boolean ouverte) {
        Remontee remontee = trouverRemontee(nom);
        if (remontee == null) {
            vue.afficherErreur("Remontée inconnue : " + nom);
            return false;
        }
        remontee.setOuverte(ouverte);
        return true;
    }

    /**
     * Retrouve une piste par son nom.
     *
     * @param nom nom recherché
     * @return la piste, ou {@code null}
     */
    private Piste trouverPiste(String nom) {
        return domaine.pistes().stream()
                .filter(piste -> piste.nom().equals(nom))
                .findFirst()
                .orElse(null);
    }

    /**
     * Retrouve une remontée par son nom.
     *
     * @param nom nom recherché
     * @return la remontée, ou {@code null}
     */
    private Remontee trouverRemontee(String nom) {
        return domaine.remontees().stream()
                .filter(remontee -> remontee.nom().equals(nom))
                .findFirst()
                .orElse(null);
    }
}
