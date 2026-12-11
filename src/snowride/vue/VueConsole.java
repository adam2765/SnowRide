package snowride.vue;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import java.util.stream.Collectors;
import snowride.algorithmes.IndicateurRemontee;
import snowride.algorithmes.ParcoursGlisse;
import snowride.algorithmes.Statut;
import snowride.controleur.ControleurGestionnaire;
import snowride.controleur.ControleurUsager;
import snowride.controleur.Vue;
import snowride.donnees.FormatDomaineException;
import snowride.modele.Arc;
import snowride.modele.Critere;
import snowride.modele.Demande;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;
import snowride.modele.Niveau;
import snowride.modele.Point;
import snowride.modele.Remontee;
import snowride.modele.TronconPiste;

/**
 * Vue en mode console de SnowRide.
 *
 * <p>Elle propose deux menus séparés : usager (itinéraire et parcours de glisse) et gestionnaire
 * (fermeture des pistes et remontées, étude de fermeture et analyse de saturation).</p>
 */
public final class VueConsole implements Vue {

    private final Domaine domaine;
    private final ControleurUsager usager;
    private final ControleurGestionnaire gestionnaire;
    private final Scanner scanner = new Scanner(System.in);
    private final Path scenario;

    /**
     * Crée une vue console.
     *
     * @param domaine domaine chargé
     * @param scenario scénario d'affluence optionnel
     */
    public VueConsole(Domaine domaine, Path scenario) {
        this.domaine = domaine;
        this.scenario = scenario;
        this.usager = new ControleurUsager(domaine, this);
        this.gestionnaire = new ControleurGestionnaire(domaine, this);
    }

    /**
     * Lance la boucle interactive de la console.
     */
    public void demarrer() {
        boolean continuer = true;
        while (continuer) {
            System.out.println();
            System.out.println("=== SnowRide : " + domaine.nom() + " ===");
            System.out.println("1. Profil usager");
            System.out.println("2. Profil gestionnaire");
            System.out.println("0. Quitter");
            switch (lire("Choix : ")) {
                case "1" -> menuUsager();
                case "2" -> menuGestionnaire();
                case "0" -> continuer = false;
                default -> System.out.println("Choix invalide.");
            }
        }
        System.out.println("Au revoir.");
    }

    /**
     * Affiche le menu usager.
     */
    private void menuUsager() {
        boolean retour = false;
        while (!retour) {
            System.out.println();
            System.out.println("--- Usager ---");
            System.out.println("1. État du domaine");
            System.out.println("2. Rechercher un itinéraire");
            System.out.println("3. Parcours de glisse");
            System.out.println("d. Demande en langage naturel (extension E2)");
            System.out.println("0. Retour");
            switch (lire("Choix : ")) {
                case "1" -> System.out.println(usager.consulterEtat());
                case "2" -> itineraire();
                case "3" -> parcours();
                case "d", "D", "4" -> demandeLibre();
                case "0" -> retour = true;
                default -> System.out.println("Choix invalide.");
            }
        }
    }

    /**
     * Affiche le menu gestionnaire.
     */
    private void menuGestionnaire() {
        boolean retour = false;
        while (!retour) {
            System.out.println();
            System.out.println("--- Gestionnaire ---");
            System.out.println("1. État du domaine");
            System.out.println("2. Fermer une piste");
            System.out.println("3. Ouvrir une piste");
            System.out.println("4. Fermer une remontée");
            System.out.println("5. Ouvrir une remontée");
            System.out.println("6. Étudier une fermeture de piste");
            System.out.println("7. Analyser la saturation");
            System.out.println("0. Retour");
            switch (lire("Choix : ")) {
                case "1" -> System.out.println(usager.consulterEtat());
                case "2" -> gestionnaire.fermerPiste(lire("Nom de la piste : "));
                case "3" -> gestionnaire.ouvrirPiste(lire("Nom de la piste : "));
                case "4" -> gestionnaire.fermerRemontee(lire("Nom de la remontée : "));
                case "5" -> gestionnaire.ouvrirRemontee(lire("Nom de la remontée : "));
                case "6" -> gestionnaire.etudierFermeture(lire("Nom de la piste : "));
                case "7" -> analyserSaturation();
                case "0" -> retour = true;
                default -> System.out.println("Choix invalide.");
            }
        }
    }

    /**
     * Demande les paramètres d'un itinéraire puis appelle le contrôleur.
     */
    private void itineraire() {
        int depart = domaine.indexPoint(lire("Identifiant du départ : "));
        int arrivee = domaine.indexPoint(lire("Identifiant de l'arrivée : "));
        String critereTexte = lire("Critère (DUREE/DISTANCE) [DUREE] : ").toUpperCase(Locale.ROOT);
        Critere critere = critereTexte.equals("DISTANCE") ? Critere.DISTANCE : Critere.DUREE;
        String niveauTexte = lire("Niveau maximal (VERT/BLEU/ROUGE/NOIR, vide = aucun) : ")
                .toUpperCase(Locale.ROOT);
        Integer niveau = niveau(niveauTexte);
        if (niveau == null && !niveauTexte.isEmpty()) {
            afficherErreur("Niveau inconnu : " + niveauTexte);
            return;
        }
        usager.rechercherItineraire(depart, arrivee, critere, niveau);
    }

    /**
     * Demande les paramètres d'un parcours de glisse puis appelle le contrôleur.
     */
    private void parcours() {
        int depart = domaine.indexPoint(lire("Identifiant du départ : "));
        int duree = lireEntier("Durée maximale (minutes) : ");
        boolean retour = lire("Retour au départ (o/n) : ").equalsIgnoreCase("o");
        usager.rechercherParcours(depart, duree, retour);
    }

    /**
     * Demande libre : affiche la source puis exécute la recherche.
     */
    private void demandeLibre() {
        String texte = lire("Votre demande : ");
        usager.interpreterDemandeDetaillee(texte)
                .ifPresent(interpretation -> usager.executerDemande(interpretation.demande()));
    }

    /**
     * Charge le scénario si nécessaire puis analyse la saturation.
     */
    private void analyserSaturation() {
        Path fichier = scenario;
        if (fichier == null) {
            String saisie = lire("Fichier de scénario : ");
            if (saisie.isEmpty()) {
                afficherErreur("Aucun scénario fourni.");
                return;
            }
            fichier = Path.of(saisie);
        }
        try {
            gestionnaire.analyserSaturation(fichier);
        } catch (FormatDomaineException e) {
            afficherErreur(e.getMessage());
        }
    }

    /**
     * Convertit un niveau textuel en indice.
     *
     * @param texte nom du niveau
     * @return l'indice du niveau, ou {@code null}
     */
    private Integer niveau(String texte) {
        return switch (texte) {
            case "" -> null;
            case "VERT" -> 0;
            case "BLEU" -> 1;
            case "ROUGE" -> 2;
            case "NOIR" -> 3;
            default -> null;
        };
    }

    /**
     * Lit une ligne au clavier.
     *
     * @param invite texte affiché avant la saisie
     * @return la ligne saisie, sans espaces autour
     */
    private String lire(String invite) {
        System.out.print(invite);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : "";
    }

    /**
     * Lit un entier au clavier.
     *
     * @param invite texte affiché avant la saisie
     * @return l'entier saisi, ou {@code Integer.MIN_VALUE} si la saisie est invalide
     */
    private int lireEntier(String invite) {
        try {
            return Integer.parseInt(lire(invite));
        } catch (NumberFormatException e) {
            System.out.println("Nombre invalide.");
            return Integer.MIN_VALUE;
        }
    }

    /**
     * Affiche un itinéraire.
     *
     * @param itineraire itinéraire à afficher
     */
    @Override
    public void afficherItineraire(Itineraire itineraire) {
        System.out.println("Itinéraire (" + itineraire.coutAvecUnite() + ") :");
        int numero = 1;
        for (Arc arc : itineraire.arcs()) {
            System.out.println("  " + numero++ + ". " + libelle(arc) + " : "
                    + domaine.points().get(arc.origine()).id() + " -> "
                    + domaine.points().get(arc.destination()).id()
                    + " (" + arc.duree() + " min)");
        }
    }

    /**
     * Affiche un parcours de glisse.
     *
     * @param resultat parcours à afficher
     */
    @Override
    public void afficherItineraire(ParcoursGlisse.Resultat resultat) {
        System.out.println("Parcours de glisse : " + resultat.descentes() + " descente(s), "
                + resultat.duree() + " min");
        int numero = 1;
        for (Arc arc : resultat.arcs()) {
            System.out.println("  " + numero++ + ". " + libelle(arc) + " : "
                    + domaine.points().get(arc.origine()).id() + " -> "
                    + domaine.points().get(arc.destination()).id());
        }
    }

    /**
     * Affiche les points devenus inaccessibles.
     *
     * @param pointsInaccessibles points concernés
     */
    @Override
    public void afficherConsequences(List<Point> pointsInaccessibles) {
        if (pointsInaccessibles.isEmpty()) {
            System.out.println("Aucun point devenu inaccessible.");
            return;
        }
        String liste = pointsInaccessibles.stream().map(Point::id).collect(Collectors.joining(", "));
        System.out.println("Points devenus inaccessibles : " + liste);
    }

    /**
     * Affiche le tableau des indicateurs de saturation.
     *
     * @param indicateurs indicateurs à afficher
     */
    @Override
    public void afficherIndicateurs(List<IndicateurRemontee> indicateurs) {
        System.out.printf("%-22s %10s %10s %8s %10s%n",
                "Remontée", "Capacité", "Charge", "Taux", "Statut");
        for (IndicateurRemontee indicateur : indicateurs) {
            System.out.printf("%-22s %10d %10d %7d%% %10s%n",
                    indicateur.remontee().nom(),
                    indicateur.remontee().capacite(),
                    indicateur.charge(),
                    Math.round(indicateur.taux() * 100),
                    indicateur.statut());
        }
    }

    /**
     * Affiche la source d'une interprétation.
     *
     * @param description description de la source
     */
    @Override
    public void afficherSourceInterpretation(String description) {
        System.out.println(description);
    }

    /**
     * Affiche un message d'erreur.
     *
     * @param message message à afficher
     */
    @Override
    public void afficherErreur(String message) {
        System.out.println("Erreur : " + message);
    }

    /**
     * Retourne le libellé d'un arc.
     *
     * @param arc arc concerné
     * @return le nom de la piste ou de la remontée
     */
    private String libelle(Arc arc) {
        return arc instanceof TronconPiste troncon
                ? troncon.piste().nom()
                : ((Remontee) arc).nom();
    }
}
