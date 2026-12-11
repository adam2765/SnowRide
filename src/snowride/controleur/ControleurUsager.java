package snowride.controleur;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import snowride.algorithmes.Accessibilite;
import snowride.algorithmes.FiltreArcs;
import snowride.algorithmes.ParcoursGlisse;
import snowride.algorithmes.PlusCourtChemin;
import snowride.llm.DemandeInterpretee;
import snowride.llm.Interpretation;
import snowride.llm.InterpretationException;
import snowride.llm.InterpreteurLLM;
import snowride.llm.InterpreteurMotsCles;
import snowride.llm.InterpreteurRequete;
import snowride.llm.TypeDemande;
import snowride.modele.Arc;
import snowride.modele.Critere;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;
import snowride.modele.Point;
import snowride.modele.TronconPiste;

/**
 * Contrôleur des actions du profil usager.
 *
 * <p>Il encapsule les recherches d'itinéraire et de parcours de glisse et transmet les
 * résultats à la {@link Vue}. Le modèle et les algorithmes ne connaissent pas la vue.</p>
 */
public final class ControleurUsager {

    private final Domaine domaine;
    private final Vue vue;
    private final InterpreteurRequete interpreteur;

    /**
     * Crée un contrôleur usager avec l'interpréteur adapté à l'environnement.
     *
     * <p>Le LLM est utilisé si {@code SNOWRIDE_API_KEY} est définie ; sinon le repli local par
     * mots-clés est utilisé.</p>
     *
     * @param domaine domaine consulté
     * @param vue     vue à notifier
     */
    public ControleurUsager(Domaine domaine, Vue vue) {
        this(domaine, vue, creerInterpreteur());
    }

    /**
     * Crée un contrôleur usager avec un interpréteur explicite.
     *
     * @param domaine    domaine consulté
     * @param vue        vue à notifier
     * @param interpreteur interpréteur de demandes
     */
    public ControleurUsager(Domaine domaine, Vue vue, InterpreteurRequete interpreteur) {
        this.domaine = domaine;
        this.vue = vue;
        this.interpreteur = interpreteur;
    }

    /**
     * Choisit l'interpréteur selon la présence de la clé d'API.
     *
     * @return un interpréteur LLM ou le repli local
     */
    private static InterpreteurRequete creerInterpreteur() {
        String cle = System.getenv("SNOWRIDE_API_KEY");
        return cle == null || cle.isBlank()
                ? new InterpreteurMotsCles()
                : new InterpreteurLLM();
    }

    /**
     * Retourne une description de l'état du domaine.
     *
     * @return le nom, le nombre de points, le nombre d'arcs et les avertissements
     */
    public String consulterEtat() {
        String avertissements = domaine.avertissements().isEmpty()
                ? "aucun avertissement"
                : String.join(" ; ", domaine.avertissements());
        return domaine.nom() + " : " + domaine.nbPoints() + " points, "
                + domaine.tousLesArcs().size() + " arcs — " + avertissements;
    }

    /**
     * Cherche un itinéraire et l'affiche.
     *
     * @param depart    indice du point de départ
     * @param arrivee   indice du point d'arrivée
     * @param critere   critère durée ou distance
     * @param niveauMax niveau maximal optionnel (0 à 3), ou {@code null}
     * @return l'itinéraire trouvé, ou vide
     */
    public Optional<Itineraire> rechercherItineraire(int depart, int arrivee, Critere critere,
                                                      Integer niveauMax) {
        if (depart < 0 || depart >= domaine.nbPoints()
                || arrivee < 0 || arrivee >= domaine.nbPoints()) {
            vue.afficherErreur("Point inconnu.");
            return Optional.empty();
        }

        List<Point> inaccessibles = Accessibilite.pointsInaccessibles(domaine, Arc::estPraticable);
        if (estInaccessible(inaccessibles, depart)) {
            vue.afficherErreur("Point inaccessible : " + domaine.points().get(depart).id());
            return Optional.empty();
        }
        if (estInaccessible(inaccessibles, arrivee)) {
            vue.afficherErreur("Point inaccessible : " + domaine.points().get(arrivee).id());
            return Optional.empty();
        }

        FiltreArcs filtre = filtre(niveauMax);
        if (depart == arrivee) {
            Optional<Itineraire> boucle = plusCourteBoucle(depart, critere, filtre);
            if (boucle.isPresent()) {
                vue.afficherErreur("Plus courte boucle de " + boucle.get().cout() + " min");
            } else {
                vue.afficherErreur("Aucune boucle possible depuis ce point.");
            }
            return boucle;
        }

        Optional<Itineraire> resultat = PlusCourtChemin.chercher(domaine, depart, arrivee,
                critere, filtre);
        if (resultat.isEmpty()) {
            Optional<Itineraire> sansFiltre = PlusCourtChemin.chercher(domaine, depart, arrivee,
                    critere, Arc::estPraticable);
            if (sansFiltre.isPresent()) {
                vue.afficherErreur("Aucun itinéraire avec ces critères alors qu'il en existe un sans ("
                        + sansFiltre.get().cout() + " min).");
            } else {
                vue.afficherErreur("Aucun itinéraire entre ces points.");
            }
            return Optional.empty();
        }
        vue.afficherItineraire(resultat.get());
        return resultat;
    }

    /**
     * Cherche un parcours de glisse et l'affiche.
     *
     * @param depart   indice du point de départ
     * @param dureeMax durée maximale en minutes
     * @param retour   {@code true} si le retour au départ est demandé
     * @return le parcours trouvé, ou vide
     */
    public Optional<ParcoursGlisse.Resultat> rechercherParcours(int depart, int dureeMax,
                                                                boolean retour) {
        if (depart < 0 || depart >= domaine.nbPoints() || dureeMax < 0) {
            vue.afficherErreur("Paramètres de parcours invalides.");
            return Optional.empty();
        }
        ParcoursGlisse.Resultat resultat = ParcoursGlisse.chercher(domaine, depart, dureeMax, retour);
        if (resultat.arcs().isEmpty()) {
            vue.afficherErreur("Aucun parcours de glisse pour cette durée.");
            return Optional.empty();
        }
        vue.afficherItineraire(resultat);
        return Optional.of(resultat);
    }

    /**
     * Interprète une demande libre et conserve la source, le modèle et la durée.
     *
     * @param texte demande de l'usager
     * @return l'interprétation complète, ou vide en cas d'erreur
     */
    public Optional<Interpretation> interpreterDemandeDetaillee(String texte) {
        long debut = System.nanoTime();
        try {
            Interpretation interpretation = interpreteur.interpreterAvecDetails(texte, domaine);
            vue.afficherSourceInterpretation(interpretation.description());
            return Optional.of(interpretation);
        } catch (InterpretationException e) {
            double duree = (System.nanoTime() - debut) / 1_000_000_000.0;
            vue.afficherSourceInterpretation(Interpretation.description(
                    interpreteur.source(), interpreteur.modele(), duree));
            vue.afficherErreur(e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Interprète une demande libre sans lancer la recherche.
     *
     * @param texte demande de l'usager
     * @return la demande interprétée, ou vide en cas d'erreur
     */
    public Optional<DemandeInterpretee> interpreterDemande(String texte) {
        return interpreterDemandeDetaillee(texte).map(Interpretation::demande);
    }

    /**
     * Interprète une demande libre puis lance la recherche correspondante.
     *
     * @param texte demande de l'usager
     * @return l'interprétation avec sa source, ou vide en cas d'erreur
     */
    public Optional<Interpretation> rechercherParDemande(String texte) {
        Optional<Interpretation> resultat = interpreterDemandeDetaillee(texte);
        resultat.ifPresent(interpretation -> executerDemande(interpretation.demande()));
        return resultat;
    }

    /**
     * Exécute une demande déjà interprétée.
     *
     * @param demande demande validée
     */
    public void executerDemande(DemandeInterpretee demande) {
        int depart = domaine.indexPoint(demande.depart());
        if (depart < 0) {
            vue.afficherErreur(InterpretationException.MESSAGE_REJET);
            return;
        }
        if (demande.type() == TypeDemande.ITINERAIRE) {
            int arrivee = domaine.indexPoint(demande.arrivee());
            if (arrivee < 0) {
                vue.afficherErreur(InterpretationException.MESSAGE_REJET);
                return;
            }
            Integer niveau = demande.niveauMax() == null ? null : demande.niveauMax().ordinal();
            rechercherItineraire(depart, arrivee, demande.critere(), niveau);
        } else {
            rechercherParcours(depart, demande.dureeMax(), demande.retour());
        }
    }

    /**
     * Construit le filtre d'arcs correspondant au niveau maximal.
     *
     * @param niveauMax niveau maximal optionnel
     * @return le filtre d'arcs
     */
    private FiltreArcs filtre(Integer niveauMax) {
        return arc -> arc.estPraticable()
                && (niveauMax == null
                        || !(arc instanceof TronconPiste troncon)
                        || troncon.piste().niveau().ordinal() <= niveauMax);
    }

    /**
     * Indique si un point figure parmi les points inaccessibles.
     *
     * @param points points inaccessibles
     * @param indice indice recherché
     * @return {@code true} si le point est inaccessible
     */
    private boolean estInaccessible(List<Point> points, int indice) {
        return points.stream().anyMatch(point -> point.indice() == indice);
    }

    /**
     * Cherche la plus courte boucle passant par un point.
     *
     * @param depart  indice du point
     * @param critere critère de pondération
     * @param filtre  filtre d'arcs
     * @return la boucle de coût minimal, ou vide
     */
    private Optional<Itineraire> plusCourteBoucle(int depart, Critere critere, FiltreArcs filtre) {
        Itineraire meilleure = null;
        for (Arc premier : domaine.successeurs(depart)) {
            if (!filtre.accepte(premier)) {
                continue;
            }
            Optional<Itineraire> retour = PlusCourtChemin.chercher(domaine,
                    premier.destination(), depart, critere, filtre);
            if (retour.isEmpty()) {
                continue;
            }
            List<Arc> arcs = new ArrayList<>();
            arcs.add(premier);
            arcs.addAll(retour.get().arcs());
            int cout = critere.poids(premier) + retour.get().cout();
            if (meilleure == null || cout < meilleure.cout()) {
                meilleure = new Itineraire(arcs, cout, critere);
            }
        }
        return Optional.ofNullable(meilleure);
    }
}
