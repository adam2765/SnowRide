package snowride.vue;

import java.io.File;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import snowride.algorithmes.AnalyseSaturation;
import snowride.algorithmes.IndicateurRemontee;
import snowride.algorithmes.ParcoursGlisse;
import snowride.algorithmes.Statut;
import snowride.algorithmes.StrategieCapacite;
import snowride.controleur.ControleurGestionnaire;
import snowride.controleur.ControleurUsager;
import snowride.controleur.Vue;
import snowride.donnees.ChargeurDomaine;
import snowride.donnees.FormatDomaineException;
import snowride.llm.DemandeInterpretee;
import snowride.llm.Interpretation;
import snowride.modele.Arc;
import snowride.modele.Critere;
import snowride.modele.Demande;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;
import snowride.modele.Niveau;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Remontee;
import snowride.modele.TronconPiste;

/**
 * Fenêtre JavaFX de SnowRide.
 *
 * <p>La vue transmet les actions aux contrôleurs {@link ControleurUsager} et
 * {@link ControleurGestionnaire}, et affiche les résultats reçus par l'interface {@link Vue}.
 * Aucun algorithme de graphe n'est implémenté ici.</p>
 */
public class VueJavaFX extends Application implements Vue {

    /**
     * Ligne du tableau des arcs d'un itinéraire.
     *
     * @param numero  numéro d'ordre
     * @param libelle nom de la piste ou de la remontée
     * @param de      identifiant du point de départ
     * @param vers    identifiant du point d'arrivée
     * @param duree   durée en minutes
     */
    public record Ligne(int numero, String libelle, String de, String vers, int duree) {
    }

    /**
     * Ligne du tableau des remontées du Gestionnaire.
     *
     * @param remontee remontée concernée
     * @param capacite capacité en skieurs par heure
     * @param charge   charge affichée, ou "-"
     * @param taux     taux de charge affiché, ou "-"
     * @param statut   statut de saturation, ou {@code null} avant analyse
     * @param goulot   {@code true} si la remontée appartient à la coupe minimale
     */
    public record LigneRemontee(Remontee remontee, int capacite, String charge, String taux,
                                Statut statut, boolean goulot) {

        /**
         * Retourne le nom de la remontée.
         *
         * @return le nom de la remontée
         */
        public String nom() {
            return remontee.nom();
        }
    }

    private static final double HAUTEUR_BAS = 272;

    private Stage fenetre;
    private Domaine domaine;
    private int depart = -1;
    private int arrivee = -1;
    private boolean synchronisation;

    private final PlanPistes planUsager = new PlanPistes();
    private final PlanPistes planGestionnaire = new PlanPistes();
    private final ComboBox<Point> departBox = new ComboBox<>();
    private final ComboBox<Point> arriveeBox = new ComboBox<>();
    private final ComboBox<Critere> critereBox =
            new ComboBox<>(FXCollections.observableArrayList(Critere.values()));
    private final ComboBox<Niveau> niveauBox =
            new ComboBox<>(FXCollections.observableArrayList(Niveau.values()));
    private final TableView<Ligne> tableUsager = new TableView<>();
    private final TableView<LigneRemontee> tableRemontees = new TableView<>();
    private final ListView<Piste> listePistes = new ListView<>();
    private final TextField dureeField = new TextField("60");
    private final Label total = new Label("Total : —");
    private final Label statut = new Label("Aucun domaine chargé");
    private final Label synthese = new Label();
    private final Label scenario = new Label("Aucun scénario chargé");
    private final Label sourceInterpretation = new Label();
    private ControleurUsager controleurUsager;
    private ControleurGestionnaire controleurGestionnaire;

    /**
     * Crée une fenêtre JavaFX vide ; les composants sont construits dans {@link #start(Stage)}.
     */
    public VueJavaFX() {
    }

    /**
     * Construit la fenêtre et charge le domaine d'exemple s'il est présent.
     *
     * @param stage fenêtre principale fournie par JavaFX
     */
    @Override
    public void start(Stage stage) {
        this.fenetre = stage;
        BorderPane racine = new BorderPane();
        racine.setTop(creerHaut());
        racine.setCenter(creerOnglets());
        racine.setBottom(creerBarreEtat());

        Scene scene = new Scene(racine, 1000, 860);
        appliquerFeuilleDeStyle(scene);
        stage.setTitle("SnowRide — domaine skiable");
        stage.setScene(scene);
        stage.show();

        installerClics();
        ouvrirAuDemarrage();
    }

    /**
     * Point d'entrée permettant de lancer l'application.
     *
     * @param args arguments de la ligne de commande
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Charge un domaine dans la vue.
     *
     * @param fichier fichier de domaine à charger
     * @throws FormatDomaineException si le fichier est invalide
     */
    public void chargerDomaine(Path fichier) throws FormatDomaineException {
        installerDomaine(ChargeurDomaine.charger(fichier));
    }

    /**
     * Ajoute la feuille de style unique, depuis le classpath ou depuis les sources.
     *
     * @param scene scène à styler
     */
    private void appliquerFeuilleDeStyle(Scene scene) {
        URL feuille = VueJavaFX.class.getResource("style.css");
        if (feuille != null) {
            scene.getStylesheets().add(feuille.toExternalForm());
            return;
        }
        Path source = Path.of("src", "snowride", "vue", "style.css");
        if (Files.exists(source)) {
            scene.getStylesheets().add(source.toUri().toString());
        }
    }

    /**
     * Construit le menu puis les deux lignes de la barre du haut.
     *
     * @return le conteneur du haut
     */
    private VBox creerHaut() {
        Button chercher = new Button("Chercher");
        chercher.getStyleClass().add("button-accent");
        chercher.setOnAction(e -> chercherItineraire());

        departBox.setPrefWidth(210);
        arriveeBox.setPrefWidth(210);
        critereBox.setPrefWidth(110);
        niveauBox.setPrefWidth(100);
        critereBox.setValue(Critere.DUREE);
        niveauBox.setValue(Niveau.NOIR);
        departBox.setOnAction(e -> lireCombos());
        arriveeBox.setOnAction(e -> lireCombos());

        HBox premiereLigne = new HBox(8,
                new Label("Départ"), departBox,
                new Label("Arrivée"), arriveeBox,
                new Label("Critère"), critereBox);
        premiereLigne.setPadding(new Insets(8, 8, 0, 8));
        premiereLigne.setAlignment(Pos.CENTER_LEFT);

        TextField demande = new TextField();
        demande.setPromptText("Demande libre");
        demande.setPrefWidth(280);
        Button interpreter = new Button("Interpréter");
        interpreter.setOnAction(e -> interpreterDemande(demande.getText()));
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        HBox secondeLigne = new HBox(8,
                new Label("Niveau maximal"), niveauBox, chercher,
                espace,
                new Label("Demande libre"), demande, interpreter);
        secondeLigne.setPadding(new Insets(6, 8, 0, 8));
        secondeLigne.setAlignment(Pos.CENTER_LEFT);

        sourceInterpretation.getStyleClass().add("source");
        sourceInterpretation.setMaxWidth(Double.MAX_VALUE);
        sourceInterpretation.setAlignment(Pos.CENTER_RIGHT);
        HBox ligneSource = new HBox(sourceInterpretation);
        ligneSource.setPadding(new Insets(2, 8, 8, 8));

        return new VBox(creerMenu(), premiereLigne, secondeLigne, ligneSource);
    }

    /**
     * Construit le menu Fichier et Aide.
     *
     * @return la barre de menus
     */
    private MenuBar creerMenu() {
        MenuItem ouvrir = new MenuItem("Ouvrir un domaine…");
        ouvrir.setOnAction(e -> ouvrirDomaine());
        MenuItem quitter = new MenuItem("Quitter");
        quitter.setOnAction(e -> Platform.exit());
        Menu fichier = new Menu("Fichier");
        fichier.getItems().addAll(ouvrir, new SeparatorMenuItem(), quitter);

        MenuItem apropos = new MenuItem("À propos");
        apropos.setOnAction(e -> info("À propos", "SnowRide — projet de théorie des graphes, ECE ING2."));
        Menu aide = new Menu("Aide");
        aide.getItems().add(apropos);
        return new MenuBar(fichier, aide);
    }

    /**
     * Construit les deux onglets Usager et Gestionnaire.
     *
     * @return le panneau d'onglets
     */
    private TabPane creerOnglets() {
        Tab usager = new Tab("Usager", creerOngletUsager());
        usager.setClosable(false);
        Tab gestionnaire = new Tab("Gestionnaire", creerOngletGestionnaire());
        gestionnaire.setClosable(false);
        return new TabPane(usager, gestionnaire);
    }

    /**
     * Construit l'onglet Usager : carte extensible, tableau compact et parcours de glisse.
     *
     * @return le contenu de l'onglet
     */
    private BorderPane creerOngletUsager() {
        configurerTable();

        Button parcours = new Button("Parcours de glisse");
        parcours.setOnAction(e -> lancerParcours());
        dureeField.setPrefWidth(70);
        HBox ligneParcours = new HBox(8, new Label("Durée (min)"), dureeField, parcours,
                new Label("avec retour au départ"));
        ligneParcours.setAlignment(Pos.CENTER_LEFT);

        Label aide = new Label("Clic sur un point : départ, puis arrivée, puis nouveau départ.");
        VBox bas = new VBox(6, tableUsager, total, ligneParcours, aide);
        bas.setPadding(new Insets(6, 8, 8, 8));
        fixerHauteurBas(bas);
        return ongletAvecPlan(planUsager, bas);
    }

    /**
     * Construit l'onglet Gestionnaire : carte limitée à 45 % de la hauteur, puis tableau et liste.
     *
     * @return le contenu de l'onglet
     */
    private VBox creerOngletGestionnaire() {
        Button charger = new Button("Charger un scénario");
        charger.setOnAction(e -> chargerScenario());
        Button analyser = new Button("Analyser la capacité");
        analyser.setOnAction(e -> analyserCapacite());
        Button comparer = new Button("Comparer les améliorations");
        comparer.setOnAction(e -> comparerAmeliorations());
        HBox boutons = new HBox(8, charger, analyser, comparer, scenario);
        boutons.setAlignment(Pos.CENTER_LEFT);

        listePistes.setFixedCellSize(22);
        listePistes.setCellFactory(vue -> new ListCell<Piste>() {
            @Override
            protected void updateItem(Piste piste, boolean vide) {
                super.updateItem(piste, vide);
                setText(vide || piste == null ? null
                        : piste.nom() + (piste.estOuverte() ? " (ouverte)" : " (fermée)"));
            }
        });

        Button basculer = new Button("Fermer / Rouvrir");
        basculer.setOnAction(e -> {
            Piste piste = listePistes.getSelectionModel().getSelectedItem();
            if (piste == null) {
                info("SnowRide", "Sélectionnez une piste dans la liste.");
            } else {
                basculerPiste(piste);
            }
        });

        Button basculerRemontee = new Button("Fermer / Rouvrir la remontée");
        basculerRemontee.setOnAction(e -> {
            LigneRemontee ligne = tableRemontees.getSelectionModel().getSelectedItem();
            if (ligne == null) {
                info("SnowRide", "Sélectionnez une remontée dans le tableau.");
            } else {
                basculerRemontee(ligne);
            }
        });
        HBox actions = new HBox(8, basculer, basculerRemontee);
        actions.setAlignment(Pos.CENTER_LEFT);

        synthese.setWrapText(true);
        configurerRemontees();
        SplitPane split = new SplitPane(tableRemontees, listePistes);
        split.setDividerPositions(0.62);
        VBox.setVgrow(split, Priority.ALWAYS);

        VBox bas = new VBox(6, boutons, split, synthese, actions);
        bas.setPadding(new Insets(6, 8, 8, 8));

        VBox contenu = new VBox(8);
        Pane zone = new Pane(planGestionnaire);
        planGestionnaire.widthProperty().bind(zone.widthProperty());
        planGestionnaire.heightProperty().bind(zone.heightProperty());
        zone.prefHeightProperty().bind(Bindings.max(280.0, contenu.heightProperty().multiply(0.45)));
        zone.minHeightProperty().bind(zone.prefHeightProperty());
        zone.maxHeightProperty().bind(zone.prefHeightProperty());
        VBox.setVgrow(bas, Priority.ALWAYS);
        contenu.getChildren().addAll(zone, bas);
        contenu.setPadding(new Insets(8));
        return contenu;
    }

    /**
     * Place une carte extensible au centre et les contrôles en bas.
     *
     * @param plan carte à afficher
     * @param bas  contrôles du bas
     * @return l'onglet construit
     */
    private BorderPane ongletAvecPlan(PlanPistes plan, VBox bas) {
        Pane zone = new Pane(plan);
        plan.widthProperty().bind(zone.widthProperty());
        plan.heightProperty().bind(zone.heightProperty());

        BorderPane contenu = new BorderPane();
        contenu.setCenter(zone);
        contenu.setBottom(bas);
        BorderPane.setMargin(zone, new Insets(8, 8, 0, 8));
        return contenu;
    }

    /**
     * Fixe la hauteur de la zone basse pour que les deux onglets gardent la même carte.
     *
     * @param bas zone basse de l'onglet
     */
    private void fixerHauteurBas(Region bas) {
        bas.setMinHeight(HAUTEUR_BAS);
        bas.setPrefHeight(HAUTEUR_BAS);
        bas.setMaxHeight(HAUTEUR_BAS);
    }

    /**
     * Construit la barre d'état.
     *
     * @return la barre du bas
     */
    private HBox creerBarreEtat() {
        statut.getStyleClass().add("statut");
        return new HBox(statut);
    }

    /**
     * Configure les colonnes du tableau des itinéraires.
     */
    private void configurerTable() {
        tableUsager.setFixedCellSize(28);
        tableUsager.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableUsager.getColumns().add(colonne("N°", 45, Ligne::numero));
        tableUsager.getColumns().add(colonne("Piste ou remontée", 320, Ligne::libelle));
        tableUsager.getColumns().add(colonne("De", 90, Ligne::de));
        tableUsager.getColumns().add(colonne("À", 90, Ligne::vers));
        tableUsager.getColumns().add(colonne("Durée", 90, Ligne::duree));
        tableUsager.setPlaceholder(new Label("Aucun itinéraire pour le moment."));
        total.getStyleClass().add("total");
        ajusterHauteurTable();
    }

    /**
     * Configure le tableau des remontées de l'onglet Gestionnaire.
     */
    private void configurerRemontees() {
        tableRemontees.setFixedCellSize(22);
        tableRemontees.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<LigneRemontee, String> nom = colonne("Remontée", 220, LigneRemontee::nom);
        nom.setCellFactory(colonne -> new TableCell<LigneRemontee, String>() {
            @Override
            protected void updateItem(String valeur, boolean vide) {
                super.updateItem(valeur, vide);
                if (vide || valeur == null) {
                    setText(null);
                    return;
                }
                LigneRemontee ligne = getTableRow().getItem();
                String texte = valeur;
                if (ligne != null && !ligne.remontee().estOuverte()) {
                    texte += " (fermée)";
                }
                setText(texte);
            }
        });
        tableRemontees.getColumns().add(nom);
        tableRemontees.getColumns().add(colonne("Capacité", 110, LigneRemontee::capacite));
        tableRemontees.getColumns().add(colonne("Charge", 90, LigneRemontee::charge));
        tableRemontees.getColumns().add(colonne("Taux", 80, LigneRemontee::taux));

        TableColumn<LigneRemontee, Statut> statutColonne =
                colonne("Statut", 100, LigneRemontee::statut);
        statutColonne.setCellFactory(colonne -> new TableCell<LigneRemontee, Statut>() {
            @Override
            protected void updateItem(Statut valeur, boolean vide) {
                super.updateItem(valeur, vide);
                getStyleClass().removeAll("statut-normale", "statut-tendue", "statut-saturee");
                if (vide) {
                    setText(null);
                    return;
                }
                if (valeur == null) {
                    setText("-");
                    return;
                }
                setText(valeur.name());
                switch (valeur) {
                    case NORMALE -> getStyleClass().add("statut-normale");
                    case TENDUE -> getStyleClass().add("statut-tendue");
                    case SATUREE -> getStyleClass().add("statut-saturee");
                }
            }
        });
        tableRemontees.getColumns().add(statutColonne);
        tableRemontees.setRowFactory(table -> new TableRow<LigneRemontee>() {
            @Override
            protected void updateItem(LigneRemontee ligne, boolean vide) {
                super.updateItem(ligne, vide);
                getStyleClass().remove("ligne-goulot");
                if (!vide && ligne != null && ligne.goulot()) {
                    getStyleClass().add("ligne-goulot");
                }
            }
        });
        tableRemontees.setPlaceholder(new Label("Aucune remontée."));
        tableRemontees.setPrefHeight(150);
    }

    /**
     * Crée une colonne de tableau à partir d'un extracteur.
     *
     * @param titre      en-tête de colonne
     * @param largeur    largeur préférée, utilisée comme poids par le redimensionnement contraint
     * @param extracteur fonction lisant la valeur dans une ligne
     * @param <S>        type de ligne
     * @param <T>        type de la valeur
     * @return la colonne configurée
     */
    private <S, T> TableColumn<S, T> colonne(String titre, double largeur,
                                              Function<S, T> extracteur) {
        TableColumn<S, T> colonne = new TableColumn<>(titre);
        colonne.setPrefWidth(largeur);
        colonne.setCellValueFactory(cellule ->
                new ReadOnlyObjectWrapper<>(extracteur.apply(cellule.getValue())));
        return colonne;
    }

    /**
     * Installe les clics sur les deux plans.
     */
    private void installerClics() {
        planUsager.setOnMouseClicked(e -> clicPlan(planUsager, e.getX(), e.getY(), false));
        planGestionnaire.setOnMouseClicked(e -> clicPlan(planGestionnaire, e.getX(), e.getY(), true));
    }

    /**
     * Traite un clic sur un plan : sélection d'un point, ou bascule d'une piste.
     *
     * @param plan    plan cliqué
     * @param x       abscisse du clic
     * @param y       ordonnée du clic
     * @param gestion {@code true} si le clic peut fermer ou rouvrir une piste
     */
    private void clicPlan(PlanPistes plan, double x, double y, boolean gestion) {
        OptionalInt point = plan.pointProche(x, y);
        if (point.isPresent()) {
            selectionner(point.getAsInt());
            return;
        }
        if (gestion) {
            Piste piste = plan.pisteProche(x, y);
            if (piste != null) {
                basculerPiste(piste);
            }
        }
    }

    /**
     * Gère le cycle de sélection : départ, arrivée, puis nouveau départ.
     *
     * @param indice indice du point cliqué
     */
    private void selectionner(int indice) {
        if (depart < 0) {
            depart = indice;
        } else if (arrivee < 0) {
            arrivee = indice;
        } else {
            depart = indice;
            arrivee = -1;
        }
        synchroniser();
    }

    /**
     * Recopie la sélection dans les ComboBox et sur les deux plans.
     */
    private void synchroniser() {
        synchronisation = true;
        departBox.setValue(depart < 0 || domaine == null ? null : domaine.points().get(depart));
        arriveeBox.setValue(arrivee < 0 || domaine == null ? null : domaine.points().get(arrivee));
        synchronisation = false;
        planUsager.setSelection(depart, arrivee);
        planGestionnaire.setSelection(depart, arrivee);
    }

    /**
     * Lit la sélection dans les ComboBox.
     */
    private void lireCombos() {
        if (synchronisation || domaine == null) {
            return;
        }
        depart = departBox.getValue() == null ? -1 : departBox.getValue().indice();
        arrivee = arriveeBox.getValue() == null ? -1 : arriveeBox.getValue().indice();
        synchroniser();
    }

    /**
     * Interprète une demande libre, remplit les critères puis lance la recherche.
     *
     * @param texte demande saisie par l'usager
     */
    private void interpreterDemande(String texte) {
        if (controleurUsager == null || domaine == null) {
            afficherErreur("Ouvrez d'abord un domaine.");
            return;
        }
        Optional<Interpretation> resultat = controleurUsager.interpreterDemandeDetaillee(texte);
        if (resultat.isEmpty()) {
            return;
        }
        Interpretation interpretation = resultat.get();
        DemandeInterpretee demande = interpretation.demande();
        depart = domaine.indexPoint(demande.depart());
        arrivee = demande.arrivee() == null ? -1 : domaine.indexPoint(demande.arrivee());
        critereBox.setValue(demande.critere());
        niveauBox.setValue(demande.niveauMax() == null ? Niveau.NOIR : demande.niveauMax());
        synchroniser();
        controleurUsager.executerDemande(demande);
    }

    /**
     * Lance le calcul de plus court chemin et affiche le résultat.
     */
    private void chercherItineraire() {
        if (domaine == null) {
            afficherErreur("Ouvrez d'abord un domaine.");
            return;
        }
        if (depart < 0 || arrivee < 0) {
            afficherErreur("Choisissez un départ et une arrivée.");
            return;
        }
        Niveau maximum = niveauBox.getValue();
        Integer niveauMax = maximum == null ? null : maximum.ordinal();
        controleurUsager.rechercherItineraire(depart, arrivee, critereBox.getValue(), niveauMax);
    }

    /**
     * Lance la recherche de parcours de glisse et affiche le résultat.
     */
    private void lancerParcours() {
        if (domaine == null) {
            afficherErreur("Ouvrez d'abord un domaine.");
            return;
        }
        if (depart < 0) {
            afficherErreur("Choisissez un point de départ.");
            return;
        }
        int duree;
        try {
            duree = Integer.parseInt(dureeField.getText().trim());
        } catch (NumberFormatException e) {
            afficherErreur("Durée invalide : entrez un nombre de minutes.");
            return;
        }
        if (duree < 0) {
            afficherErreur("La durée doit être positive.");
            return;
        }
        controleurUsager.rechercherParcours(depart, duree, true);
    }

    /**
     * Vide le tableau et signale l'absence de résultat.
     *
     * @param message message affiché dans la ligne de total
     */
    private void vider(String message) {
        tableUsager.getItems().clear();
        ajusterHauteurTable();
        total.setText(message);
        planUsager.setTrajet(null);
        planGestionnaire.setTrajet(null);
    }

    /**
     * Remplit le tableau avec les arcs d'un itinéraire.
     *
     * @param arcs arcs à afficher
     */
    private void remplirTable(List<Arc> arcs) {
        List<Ligne> lignes = new ArrayList<>();
        for (int i = 0; i < arcs.size(); i++) {
            Arc arc = arcs.get(i);
            String libelle = arc instanceof TronconPiste troncon
                    ? troncon.piste().nom()
                    : ((Remontee) arc).nom();
            lignes.add(new Ligne(i + 1, libelle,
                    domaine.points().get(arc.origine()).id(),
                    domaine.points().get(arc.destination()).id(),
                    arc.duree()));
        }
        tableUsager.getItems().setAll(lignes);
        ajusterHauteurTable();
    }

    /**
     * Donne au tableau la hauteur exacte de ses lignes.
     */
    private void ajusterHauteurTable() {
        int lignes = Math.max(1, tableUsager.getItems().size());
        double hauteur = Math.min(150, 34 + lignes * 28);
        tableUsager.setPrefHeight(hauteur);
        tableUsager.setMinHeight(hauteur);
        tableUsager.setMaxHeight(hauteur);
    }

    /**
     * Calcule la durée totale d'un itinéraire.
     *
     * @param arcs arcs du parcours
     * @return la somme des durées
     */
    private int sommeDuree(List<Arc> arcs) {
        return arcs.stream().mapToInt(Arc::duree).sum();
    }

    /**
     * Compte les descentes d'un parcours selon la règle métier.
     *
     * @param arcs arcs du parcours
     * @return le nombre de descentes
     */
    private int compterDescentes(List<Arc> arcs) {
        int descentes = 0;
        boolean precedentTroncon = false;
        for (Arc arc : arcs) {
            boolean troncon = arc instanceof TronconPiste;
            if (troncon && !precedentTroncon) {
                descentes++;
            }
            precedentTroncon = troncon;
        }
        return descentes;
    }

    /**
     * Ouvre un fichier de domaine choisi par l'utilisateur.
     */
    private void ouvrirDomaine() {
        FileChooser choix = new FileChooser();
        choix.setTitle("Ouvrir un domaine");
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("Domaines (*.txt)", "*.txt"));
        File fichier = choix.showOpenDialog(fenetre);
        if (fichier == null) {
            return;
        }
        try {
            chargerDomaine(fichier.toPath());
        } catch (FormatDomaineException e) {
            Alert alerte = new Alert(Alert.AlertType.ERROR);
            alerte.setTitle("Fichier invalide");
            alerte.setHeaderText("Impossible de charger ce domaine");
            alerte.setContentText(e.getMessage());
            alerte.showAndWait();
        }
    }

    /**
     * Installe un domaine dans tous les composants de la vue.
     *
     * @param nouveau domaine chargé
     */
    private void installerDomaine(Domaine nouveau) {
        domaine = nouveau;
        depart = -1;
        arrivee = -1;

        departBox.setItems(FXCollections.observableArrayList(domaine.points()));
        arriveeBox.setItems(FXCollections.observableArrayList(domaine.points()));
        departBox.setValue(null);
        arriveeBox.setValue(null);
        planUsager.setDomaine(domaine);
        planGestionnaire.setDomaine(domaine);
        controleurUsager = new ControleurUsager(domaine, this);
        controleurGestionnaire = new ControleurGestionnaire(domaine, this);

        tableUsager.getItems().clear();
        ajusterHauteurTable();
        total.setText("Total : —");
        remplirRemonteesSansAnalyse();
        listePistes.setItems(FXCollections.observableArrayList(domaine.pistes()));
        synthese.setText("");
        scenario.setText("Aucun scénario chargé");
        sourceInterpretation.setText("");
        majStatut();
    }

    /**
     * Charge le domaine d'exemple au démarrage, s'il existe.
     */
    private void ouvrirAuDemarrage() {
        try {
            chargerDomaine(Path.of("donnees", "domaine1_col.txt"));
        } catch (FormatDomaineException e) {
            statut.setText("Utilisez Fichier > Ouvrir un domaine…");
        }
    }

    /**
     * Met à jour la barre d'état.
     */
    private void majStatut() {
        if (domaine == null) {
            statut.setText("Aucun domaine chargé");
            return;
        }
        String avertissements = domaine.avertissements().isEmpty()
                ? "aucun avertissement"
                : String.join(" ; ", domaine.avertissements());
        statut.setText(domaine.nom() + " — " + domaine.nbPoints() + " points — "
                + domaine.tousLesArcs().size() + " arcs — " + avertissements);
    }

    /**
     * Charge un fichier de scénario d'affluence.
     */
    private void chargerScenario() {
        FileChooser choix = new FileChooser();
        choix.setTitle("Charger un scénario d'affluence");
        File dossier = new File("donnees");
        if (dossier.isDirectory()) {
            choix.setInitialDirectory(dossier);
        }
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("Scénarios (*.txt)", "*.txt"));
        File fichier = choix.showOpenDialog(fenetre);
        if (fichier == null) {
            return;
        }
        try {
            chargerScenario(fichier.toPath());
        } catch (FormatDomaineException e) {
            Alert alerte = new Alert(Alert.AlertType.ERROR);
            alerte.setTitle("Scénario invalide");
            alerte.setHeaderText("Impossible de charger ce scénario");
            alerte.setContentText(e.getMessage());
            alerte.showAndWait();
        }
    }

    /**
     * Charge un scénario d'affluence pour le domaine courant.
     *
     * @param fichier fichier de scénario
     * @throws FormatDomaineException si le fichier est invalide
     */
    public void chargerScenario(Path fichier) throws FormatDomaineException {
        if (controleurGestionnaire == null) {
            throw new FormatDomaineException(0, "aucun domaine chargé");
        }
        controleurGestionnaire.chargerScenario(fichier);
        scenario.setText("Scénario : " + fichier.getFileName());
        synthese.setText("");
    }

    /**
     * Analyse la capacité du domaine pour le scénario chargé.
     *
     * <p>Délègue au contrôleur gestionnaire, qui transmet les indicateurs à la vue.</p>
     */
    public void analyserCapacite() {
        if (controleurGestionnaire == null) {
            afficherErreur("Ouvrez d'abord un domaine.");
            return;
        }
        controleurGestionnaire.analyserSaturation();
    }

    /**
     * Remplit le tableau des remontées sans analyse.
     */
    private void remplirRemonteesSansAnalyse() {
        List<LigneRemontee> lignes = new ArrayList<>();
        for (Remontee remontee : domaine.remontees()) {
            lignes.add(new LigneRemontee(remontee, remontee.capacite(), "-", "-", null, false));
        }
        tableRemontees.getItems().setAll(lignes);
        tableRemontees.refresh();
    }

    /**
     * Affiche la comparaison des stratégies d'amélioration dans une fenêtre.
     */
    private void comparerAmeliorations() {
        if (controleurGestionnaire == null) {
            afficherErreur("Ouvrez d'abord un domaine.");
            return;
        }
        List<StrategieCapacite.Bilan> bilans = controleurGestionnaire.comparerStrategies();
        if (bilans.isEmpty()) {
            return;
        }
        TableView<StrategieCapacite.Bilan> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getColumns().add(colonne("Stratégie", 240, StrategieCapacite.Bilan::strategie));
        table.getColumns().add(colonne("Flot max", 100, StrategieCapacite.Bilan::flotMax));
        table.getColumns().add(colonne("Goulot", 240, StrategieCapacite.Bilan::goulot));
        table.getColumns().add(colonne("Taux max", 100,
                bilan -> Math.round(bilan.tauxMax() * 100) + " %"));
        table.getColumns().add(colonne("Saturées", 90, StrategieCapacite.Bilan::remonteesSaturees));
        table.getItems().setAll(bilans);

        Scene scene = new Scene(new BorderPane(table), 860, 380);
        scene.getStylesheets().addAll(fenetre.getScene().getStylesheets());
        Stage dialogue = new Stage();
        dialogue.initOwner(fenetre);
        dialogue.setTitle("Comparaison des améliorations");
        dialogue.setScene(scene);
        dialogue.show();
    }

    /**
     * Ferme ou rouvre une remontée puis relance l'analyse si un scénario est chargé.
     *
     * @param ligne ligne du tableau des remontées
     */
    private void basculerRemontee(LigneRemontee ligne) {
        String nom = ligne.nom();
        if (ligne.remontee().estOuverte()) {
            controleurGestionnaire.fermerRemontee(nom);
        } else {
            controleurGestionnaire.ouvrirRemontee(nom);
        }
        if (controleurGestionnaire.aUnScenario()) {
            controleurGestionnaire.analyserSaturation();
        } else {
            remplirRemonteesSansAnalyse();
        }
        planGestionnaire.dessiner();
    }

    /**
     * Ferme ou rouvre une piste puis redessine les plans.
     *
     * @param piste piste à basculer
     */
    private void basculerPiste(Piste piste) {
        String nom = piste.nom();
        if (piste.estOuverte()) {
            controleurGestionnaire.fermerPiste(nom);
        } else {
            controleurGestionnaire.ouvrirPiste(nom);
        }
        listePistes.refresh();
        planUsager.dessiner();
        if (controleurGestionnaire.aUnScenario()) {
            controleurGestionnaire.analyserSaturation();
        } else {
            planGestionnaire.dessiner();
        }
    }

    /**
     * Affiche un itinéraire dans le tableau et sur les cartes.
     *
     * @param itineraire itinéraire reçu du contrôleur
     */
    @Override
    public void afficherItineraire(Itineraire itineraire) {
        remplirTable(itineraire.arcs());
        total.setText("Total : " + sommeDuree(itineraire.arcs()) + " min — "
                + compterDescentes(itineraire.arcs()) + " descente(s)");
        planUsager.setTrajet(itineraire);
        planGestionnaire.setTrajet(itineraire);
    }

    /**
     * Affiche un parcours de glisse dans le tableau et sur les cartes.
     *
     * @param resultat parcours reçu du contrôleur
     */
    @Override
    public void afficherItineraire(ParcoursGlisse.Resultat resultat) {
        remplirTable(resultat.arcs());
        total.setText("Total : " + resultat.duree() + " min — "
                + resultat.descentes() + " descente(s)");
        Itineraire itineraire = new Itineraire(resultat.arcs(), resultat.duree());
        planUsager.setTrajet(itineraire);
        planGestionnaire.setTrajet(itineraire);
    }

    /**
     * Affiche les points devenus inaccessibles après une fermeture.
     *
     * @param pointsInaccessibles points concernés
     */
    @Override
    public void afficherConsequences(List<Point> pointsInaccessibles) {
        String texte = pointsInaccessibles.isEmpty()
                ? "Aucun point devenu inaccessible."
                : "Points devenus inaccessibles : " + pointsInaccessibles.stream()
                        .map(Point::id).collect(Collectors.joining(", "));
        info("Conséquences d'une fermeture", texte);
    }

    /**
     * Affiche les indicateurs de saturation et marque le goulot.
     *
     * @param indicateurs indicateurs reçus du contrôleur
     */
    @Override
    public void afficherIndicateurs(List<IndicateurRemontee> indicateurs) {
        Set<Remontee> goulot = new HashSet<>();
        List<LigneRemontee> lignes = new ArrayList<>();
        for (IndicateurRemontee indicateur : indicateurs) {
            if (indicateur.dansCoupeMinimale()) {
                goulot.add(indicateur.remontee());
            }
            lignes.add(new LigneRemontee(indicateur.remontee(),
                    indicateur.remontee().capacite(),
                    String.valueOf(indicateur.charge()),
                    Math.round(indicateur.taux() * 100) + " %",
                    indicateur.statut(),
                    indicateur.dansCoupeMinimale()));
        }
        tableRemontees.getItems().setAll(lignes);
        tableRemontees.refresh();
        planGestionnaire.setRemonteesSaturees(goulot);

        AnalyseSaturation.Resultat detail = controleurGestionnaire == null
                ? null
                : controleurGestionnaire.dernierResultat();
        int nonServis = detail == null
                ? 0
                : detail.demandesNonServies().stream()
                        .mapToInt(Demande::skieursParHeure).sum();
        int flotMax = goulot.stream().mapToInt(Remontee::capacite).sum();
        String goulotTexte = goulot.isEmpty()
                ? "aucun"
                : goulot.stream().map(Remontee::nom).collect(Collectors.joining(", "));
        synthese.setText("Flot maximum : " + flotMax + " skieurs/h, goulot : "
                + goulotTexte + ", " + nonServis + " skieurs/h non servis");
    }

    /**
     * Affiche la source de l'interprétation à côté du bouton.
     *
     * @param description description reçue du contrôleur
     */
    @Override
    public void afficherSourceInterpretation(String description) {
        sourceInterpretation.setText(description);
    }

    /**
     * Affiche un message d'erreur.
     *
     * @param message message à afficher
     */
    @Override
    public void afficherErreur(String message) {
        if (message.startsWith("Aucun itinéraire") || message.startsWith("Aucun parcours")) {
            vider(message);
        }
        info("SnowRide", message);
    }

    /**
     * Affiche une boîte de dialogue d'information.
     *
     * @param titre titre de la boîte
     * @param texte contenu du message
     */
    private void info(String titre, String texte) {
        Alert alerte = new Alert(Alert.AlertType.INFORMATION);
        alerte.setTitle(titre);
        alerte.setHeaderText(null);
        alerte.setContentText(texte);
        alerte.showAndWait();
    }
}
