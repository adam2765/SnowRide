package snowride.vue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import snowride.modele.Arc;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;
import snowride.modele.Niveau;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Remontee;
import snowride.modele.TronconPiste;

/**
 * Dessin du domaine skiable sur un canevas JavaFX.
 *
 * <p>Le plan est purement graphique : il ne calcule aucun itinéraire. La vue lui fournit un
 * {@link Domaine}, la sélection courante, un {@link Itineraire} à mettre en évidence et, pour
 * l'onglet Gestionnaire, les remontées saturées par la coupe minimale. Toutes les actions se
 * terminent par un appel à {@link #dessiner()}.</p>
 */
public final class PlanPistes extends Canvas {

    private static final Color FOND = Color.web("#F6F1E3");
    private static final Color FOND_ETIQUETTE = Color.web("#F6F1E3", 0.88);
    private static final Color CONTOUR = Color.web("#E0D5BD");
    private static final Color VERT = Color.web("#2E8B3A");
    private static final Color BLEU = Color.web("#1F6FBF");
    private static final Color ROUGE = Color.web("#C62828");
    private static final Color NOIR = Color.web("#1A1A1A");
    private static final Color REMONTEE = Color.web("#777777");
    private static final Color TRAJET = Color.web("#FF8C00", 0.55);
    private static final Color ACCENT = Color.web("#C1552B");
    private static final Color TEXTE = Color.web("#3B352B");
    private static final double MARGE_GAUCHE = 78;
    private static final double MARGE_DROITE = 30;
    private static final double MARGE_HAUT = 28;
    private static final double MARGE_BAS = 120;
    private static final double RAYON_POINT = 5;

    /**
     * Segment dessiné, conservé pour détecter le clic sur une piste.
     *
     * @param piste piste concernée
     * @param x1    abscisse de départ
     * @param y1    ordonnée de départ
     * @param x2    abscisse d'arrivée
     * @param y2    ordonnée d'arrivée
     */
    private record Segment(Piste piste, double x1, double y1, double x2, double y2) {
    }

    /**
     * Étiquette à placer sur le plan.
     *
     * @param arc     arc support de l'étiquette
     * @param texte   texte affiché
     * @param geo     géométrie de l'arc support
     * @param couleur couleur du texte
     */
    private record EtiquetteArc(Arc arc, String texte, double[] geo, Color couleur) {
    }

    /**
     * Rectangle occupé par un texte déjà placé.
     *
     * @param x       abscisse du coin supérieur gauche
     * @param y       ordonnée du coin supérieur gauche
     * @param largeur largeur du rectangle
     * @param hauteur hauteur du rectangle
     */
    private record Texte(double x, double y, double largeur, double hauteur) {

        /**
         * Indique si deux rectangles se recouvrent.
         *
         * @param autre autre rectangle
         * @return {@code true} en cas de recouvrement
         */
        private boolean chevauche(Texte autre) {
            double marge = 5;
            return x - marge < autre.x + autre.largeur && autre.x - marge < x + largeur
                    && y - marge < autre.y + autre.hauteur && autre.y - marge < y + hauteur;
        }
    }

    private Domaine domaine;
    private int depart = -1;
    private int arrivee = -1;
    private Itineraire trajet;
    private Set<Remontee> remonteesSaturees = Set.of();
    private double[] xs = new double[0];
    private double[] ys = new double[0];
    private final Map<Arc, double[]> arcsDessines = new HashMap<>();
    private final Map<Arc, Integer> decalages = new HashMap<>();
    private final List<Segment> segments = new ArrayList<>();
    private final List<double[]> traits = new ArrayList<>();
    private final List<EtiquetteArc> etiquettes = new ArrayList<>();
    private final List<Texte> textes = new ArrayList<>();

    /**
     * Crée un plan vide de taille initiale fixe, redessiné à chaque redimensionnement.
     */
    public PlanPistes() {
        super(940, 320);
        widthProperty().addListener((observable, ancienne, nouvelle) -> dessiner());
        heightProperty().addListener((observable, ancienne, nouvelle) -> dessiner());
        dessiner();
    }

    /**
     * Change le domaine affiché et réinitialise la sélection.
     *
     * @param domaine nouveau domaine, ou {@code null}
     */
    public void setDomaine(Domaine domaine) {
        this.domaine = domaine;
        this.depart = -1;
        this.arrivee = -1;
        this.trajet = null;
        this.remonteesSaturees = Set.of();
        dessiner();
    }

    /**
     * Met à jour les points de départ et d'arrivée mis en évidence.
     *
     * @param depart  indice du départ, ou -1
     * @param arrivee indice de l'arrivée, ou -1
     */
    public void setSelection(int depart, int arrivee) {
        this.depart = depart;
        this.arrivee = arrivee;
        dessiner();
    }

    /**
     * Met en évidence un itinéraire, ou le retire si {@code null}.
     *
     * @param trajet itinéraire à dessiner sous les pistes
     */
    public void setTrajet(Itineraire trajet) {
        this.trajet = trajet;
        dessiner();
    }

    /**
     * Met à jour les remontées saturées par l'analyse de capacité.
     *
     * @param remontees remontées de la coupe minimale
     */
    public void setRemonteesSaturees(Set<Remontee> remontees) {
        this.remonteesSaturees = Set.copyOf(remontees);
        dessiner();
    }

    /**
     * Cherche le point le plus proche d'un clic.
     *
     * @param x abscisse du clic
     * @param y ordonnée du clic
     * @return l'indice du point trouvé dans un rayon de 15 pixels, sinon vide
     */
    public OptionalInt pointProche(double x, double y) {
        for (int i = 0; i < xs.length; i++) {
            if (Math.hypot(x - xs[i], y - ys[i]) <= 15) {
                return OptionalInt.of(i);
            }
        }
        return OptionalInt.empty();
    }

    /**
     * Cherche la piste la plus proche d'un clic.
     *
     * @param x abscisse du clic
     * @param y ordonnée du clic
     * @return la piste touchée dans un rayon de 6 pixels, ou {@code null}
     */
    public Piste pisteProche(double x, double y) {
        Piste trouvee = null;
        double meilleure = 6;
        for (Segment segment : segments) {
            double distance = distanceSegment(x, y, segment);
            if (distance <= meilleure) {
                meilleure = distance;
                trouvee = segment.piste();
            }
        }
        return trouvee;
    }

    /**
     * Redessine entièrement le plan.
     */
    public void dessiner() {
        GraphicsContext g = getGraphicsContext2D();
        double largeur = getWidth();
        double hauteur = getHeight();
        g.setFill(FOND);
        g.fillRect(0, 0, largeur, hauteur);
        contours(g, largeur, hauteur);

        arcsDessines.clear();
        segments.clear();
        traits.clear();
        etiquettes.clear();
        textes.clear();
        xs = new double[0];
        ys = new double[0];
        if (domaine == null || domaine.nbPoints() == 0) {
            return;
        }
        calculerPositions(largeur, hauteur);
        calculerDecalages();
        ajusterPositions();
        regleAltitude(g, hauteur);
        calculerGeometries();

        dessinerTrajet(g);
        dessinerArcs(g);
        dessinerEtapes(g);
        dessinerPoints(g);
        dessinerEtiquettesPoints(g);
        dessinerEtiquettesArcs(g);
        legende(g, hauteur);
    }

    /**
     * Trace trois courbes de niveau décoratives.
     *
     * @param g       contexte graphique
     * @param largeur largeur du canevas
     * @param hauteur hauteur du canevas
     */
    private void contours(GraphicsContext g, double largeur, double hauteur) {
        g.setStroke(CONTOUR);
        g.setLineWidth(1);
        g.setLineDashes();
        for (int k = 1; k <= 3; k++) {
            double base = hauteur * k / 4.0;
            g.beginPath();
            g.moveTo(0, base);
            g.bezierCurveTo(largeur * 0.25, base - 28, largeur * 0.6, base + 28, largeur, base - 8);
            g.stroke();
        }
    }

    /**
     * Calcule les coordonnées écran des points : x régulier selon l'indice, y selon l'altitude.
     *
     * @param largeur largeur du canevas
     * @param hauteur hauteur du canevas
     */
    private void calculerPositions(double largeur, double hauteur) {
        int n = domaine.nbPoints();
        xs = new double[n];
        ys = new double[n];
        int altitudeMin = Integer.MAX_VALUE;
        int altitudeMax = Integer.MIN_VALUE;
        for (Point point : domaine.points()) {
            altitudeMin = Math.min(altitudeMin, point.altitude());
            altitudeMax = Math.max(altitudeMax, point.altitude());
        }
        double pas = n > 1 ? (largeur - MARGE_DROITE - MARGE_GAUCHE) / (n - 1) : 0;
        for (int i = 0; i < n; i++) {
            Point point = domaine.points().get(i);
            xs[i] = n > 1 ? MARGE_GAUCHE + i * pas : (largeur - MARGE_DROITE + MARGE_GAUCHE) / 2;
            ys[i] = altitudeVersY(point.altitude(), altitudeMin, altitudeMax, hauteur);
        }
    }

    /**
     * Convertit une altitude en ordonnée écran.
     *
     * @param altitude    altitude du point
     * @param altitudeMin altitude minimale du domaine
     * @param altitudeMax altitude maximale du domaine
     * @param hauteur     hauteur du canevas
     * @return l'ordonnée correspondante
     */
    private double altitudeVersY(int altitude, int altitudeMin, int altitudeMax, double hauteur) {
        double utile = hauteur - MARGE_HAUT - MARGE_BAS;
        if (altitudeMax == altitudeMin) {
            return MARGE_HAUT + utile / 2;
        }
        return MARGE_HAUT + utile * (altitudeMax - altitude) / (double) (altitudeMax - altitudeMin);
    }

    /**
     * Dessine la règle d'altitude avec des paliers ronds de 100 ou 250 mètres.
     *
     * @param g       contexte graphique
     * @param hauteur hauteur du canevas
     */
    private void regleAltitude(GraphicsContext g, double hauteur) {
        int altitudeMin = Integer.MAX_VALUE;
        int altitudeMax = Integer.MIN_VALUE;
        for (Point point : domaine.points()) {
            altitudeMin = Math.min(altitudeMin, point.altitude());
            altitudeMax = Math.max(altitudeMax, point.altitude());
        }
        int pas = altitudeMax - altitudeMin <= 400 ? 100 : 250;
        int premier = ((altitudeMin + pas - 1) / pas) * pas;

        g.setFont(Font.font("SansSerif", 10));
        g.setTextAlign(TextAlignment.LEFT);
        boolean trace = false;
        for (int altitude = premier; altitude <= altitudeMax; altitude += pas) {
            double y = altitudeVersY(altitude, altitudeMin, altitudeMax, hauteur);
            g.setStroke(CONTOUR);
            g.setLineDashes(3, 4);
            g.strokeLine(58, y, MARGE_GAUCHE - 14, y);
            g.setFill(TEXTE);
            g.fillText(altitude + " m", 2, y + 3);
            String texte = altitude + " m";
            textes.add(new Texte(2, y - 10, largeurTexte(texte, 10), 14));
            trace = true;
        }
        if (!trace) {
            double y = altitudeVersY(altitudeMin, altitudeMin, altitudeMax, hauteur);
            String texte = altitudeMin + " m";
            g.setFill(TEXTE);
            g.fillText(texte, 2, y + 3);
            textes.add(new Texte(2, y - 10, largeurTexte(texte, 10), 14));
        }
        g.setLineDashes();
    }

    /**
     * Calcule le décalage perpendiculaire de chaque arc.
     *
     * <p>Les arcs sont regroupés par couple de points non orienté : une piste et la remontée qui
     * relient les mêmes deux points sont donc séparées elles aussi.</p>
     */
    private void calculerDecalages() {
        decalages.clear();
        Map<String, Integer> totaux = new HashMap<>();
        for (Arc arc : domaine.tousLesArcs()) {
            totaux.merge(cle(arc), 1, Integer::sum);
        }
        Map<String, Integer> vus = new HashMap<>();
        for (Arc arc : domaine.tousLesArcs()) {
            String cle = cle(arc);
            int total = totaux.get(cle);
            int rang = vus.merge(cle, 1, Integer::sum) - 1;
            int ecart = 0;
            if (total > 1) {
                int magnitude = rang / 2 + 1;
                int sens = rang % 2 == 0 ? 1 : -1;
                ecart = sens * magnitude * 14;
            }
            decalages.put(arc, ecart);
        }
    }

    /**
     * Décale horizontalement les points trop proches d'un arc qui ne les concerne pas.
     *
     * <p>L'altitude fixe l'ordonnée. Si un point est à moins de 35 pixels d'un arc non incident,
     * il est déplacé par pas de 30 pixels du côté opposé à l'arc, jusqu'à sortir de cette zone.</p>
     */
    private void ajusterPositions() {
        double minX = MARGE_GAUCHE;
        double maxX = getWidth() - MARGE_DROITE;
        for (int i = 0; i < domaine.nbPoints(); i++) {
            for (int essai = 0; essai < 30; essai++) {
                Arc proche = arcTropProche(i);
                if (proche == null) {
                    break;
                }
                double[] geo = geometrie(proche, decalages.getOrDefault(proche, 0));
                double[] plusProche = pointLePlusProche(geo, xs[i], ys[i]);
                double sens = xs[i] >= plusProche[0] ? 1 : -1;
                double candidat = xs[i] + sens * 30;
                if (candidat < minX || candidat > maxX) {
                    candidat = xs[i] - sens * 30;
                }
                if (candidat < minX || candidat > maxX) {
                    break;
                }
                xs[i] = candidat;
            }
        }
    }

    /**
     * Cherche un arc non incident à un point situé à moins de 35 pixels.
     *
     * @param indice indice du point
     * @return l'arc trop proche, ou {@code null}
     */
    private Arc arcTropProche(int indice) {
        for (Arc arc : domaine.tousLesArcs()) {
            if (arc.origine() == indice || arc.destination() == indice) {
                continue;
            }
            double[] geo = geometrie(arc, decalages.getOrDefault(arc, 0));
            if (pointLePlusProche(geo, xs[indice], ys[indice])[2] < 35) {
                return arc;
            }
        }
        return null;
    }

    /**
     * Cherche le point d'une courbe de Bézier le plus proche d'un point donné.
     *
     * @param geo géométrie de la courbe
     * @param px  abscisse du point
     * @param py  ordonnée du point
     * @return les coordonnées du point le plus proche et sa distance
     */
    private double[] pointLePlusProche(double[] geo, double px, double py) {
        double meilleure = Double.MAX_VALUE;
        double procheX = px;
        double procheY = py;
        for (int pas = 0; pas <= 24; pas++) {
            double t = pas / 24.0;
            double x = bezierX(geo, t);
            double y = bezierY(geo, t);
            double distance = Math.hypot(px - x, py - y);
            if (distance < meilleure) {
                meilleure = distance;
                procheX = x;
                procheY = y;
            }
        }
        return new double[] {procheX, procheY, meilleure};
    }

    /**
     * Calcule la géométrie de tous les arcs et échantillonne leurs traits.
     */
    private void calculerGeometries() {
        for (Arc arc : domaine.tousLesArcs()) {
            double[] geo = geometrie(arc, decalages.getOrDefault(arc, 0));
            arcsDessines.put(arc, geo);
            double precedentX = geo[0];
            double precedentY = geo[1];
            for (int pas = 1; pas <= 16; pas++) {
                double t = pas / 16.0;
                double x = bezierX(geo, t);
                double y = bezierY(geo, t);
                traits.add(new double[] {precedentX, precedentY, x, y});
                precedentX = x;
                precedentY = y;
            }
            if (arc instanceof TronconPiste troncon) {
                segments.add(new Segment(troncon.piste(), geo[0], geo[1], geo[4], geo[5]));
            }
        }
    }

    /**
     * Calcule l'abscisse d'une courbe de Bézier quadratique.
     *
     * @param geo géométrie de la courbe
     * @param t   paramètre entre 0 et 1
     * @return l'abscisse du point correspondant
     */
    private double bezierX(double[] geo, double t) {
        return (1 - t) * (1 - t) * geo[0] + 2 * (1 - t) * t * geo[2] + t * t * geo[4];
    }

    /**
     * Calcule l'ordonnée d'une courbe de Bézier quadratique.
     *
     * @param geo géométrie de la courbe
     * @param t   paramètre entre 0 et 1
     * @return l'ordonnée du point correspondant
     */
    private double bezierY(double[] geo, double t) {
        return (1 - t) * (1 - t) * geo[1] + 2 * (1 - t) * t * geo[3] + t * t * geo[5];
    }

    /**
     * Construit la clé du couple non orienté de points reliés par un arc.
     *
     * @param arc arc concerné
     * @return la clé textuelle du couple
     */
    private String cle(Arc arc) {
        int premier = Math.min(arc.origine(), arc.destination());
        int second = Math.max(arc.origine(), arc.destination());
        return premier + "-" + second;
    }

    /**
     * Calcule la géométrie d'un arc, avec un décalage perpendiculaire éventuel.
     *
     * @param arc      arc à dessiner
     * @param decalage décalage perpendiculaire, en pixels
     * @return les six coordonnées {@code x1, y1, cx, cy, x2, y2}
     */
    private double[] geometrie(Arc arc, int decalage) {
        double x1 = xs[arc.origine()];
        double y1 = ys[arc.origine()];
        double x2 = xs[arc.destination()];
        double y2 = ys[arc.destination()];
        boolean sensCroissant = arc.origine() < arc.destination();
        double dx = sensCroissant ? x2 - x1 : x1 - x2;
        double dy = sensCroissant ? y2 - y1 : y1 - y2;
        double longueur = Math.max(1, Math.hypot(dx, dy));
        double cx = (x1 + x2) / 2 - dy / longueur * decalage;
        double cy = (y1 + y2) / 2 + dx / longueur * decalage;
        return new double[] {x1, y1, cx, cy, x2, y2};
    }

    /**
     * Dessine toutes les pistes et remontées et prépare leurs étiquettes.
     *
     * @param g contexte graphique
     */
    private void dessinerArcs(GraphicsContext g) {
        Set<Piste> pistesNommees = new HashSet<>();
        g.setFont(Font.font("SansSerif", 9));
        g.setTextAlign(TextAlignment.LEFT);

        for (Arc arc : domaine.tousLesArcs()) {
            if (!(arc instanceof TronconPiste troncon)) {
                continue;
            }
            double[] geo = arcsDessines.get(arc);
            g.setLineDashes();
            Color couleur = couleur(troncon.piste().niveau());
            g.setStroke(couleur);
            g.setLineWidth(1.6);
            if (!troncon.estPraticable()) {
                g.setLineDashes(6, 4);
            }
            tracer(g, geo);
            g.setFill(couleur);
            fleche(g, geo[2], geo[3], geo[4], geo[5]);
            if (!troncon.estPraticable()) {
                barrer(g, geo[2], geo[3]);
            }
            if (pistesNommees.add(troncon.piste())) {
                etiquettes.add(new EtiquetteArc(troncon, troncon.piste().nom(), geo, couleur));
            }
        }

        // Les remontées sont tracées après les pistes pour rester visibles sur le trajet.
        for (Arc arc : domaine.tousLesArcs()) {
            if (!(arc instanceof Remontee remontee)) {
                continue;
            }
            double[] geo = arcsDessines.get(arc);
            boolean saturee = remonteesSaturees.contains(remontee);
            Color couleur = saturee || !remontee.estOuverte() ? ROUGE : REMONTEE;
            g.setStroke(couleur);
            g.setLineWidth(saturee ? 3.2 : 1.8);
            g.setLineDashes(8, 5);
            tracer(g, geo);
            g.setFill(couleur);
            fleche(g, geo[2], geo[3], geo[4], geo[5]);
            etiquettes.add(new EtiquetteArc(remontee, remontee.nom(), geo, couleur));
        }
        g.setLineDashes();
    }

    /**
     * Trace une courbe quadratique.
     *
     * @param g   contexte graphique
     * @param geo coordonnées de la géométrie
     */
    private void tracer(GraphicsContext g, double[] geo) {
        g.beginPath();
        g.moveTo(geo[0], geo[1]);
        g.quadraticCurveTo(geo[2], geo[3], geo[4], geo[5]);
        g.stroke();
    }

    /**
     * Dessine une pointe de flèche à l'extrémité d'un arc.
     *
     * @param g  contexte graphique
     * @param cx abscisse du point de contrôle
     * @param cy ordonnée du point de contrôle
     * @param x2 abscisse de l'extrémité
     * @param y2 ordonnée de l'extrémité
     */
    private void fleche(GraphicsContext g, double cx, double cy, double x2, double y2) {
        double angle = Math.atan2(y2 - cy, x2 - cx);
        double taille = 7;
        g.fillPolygon(
                new double[] {x2, x2 - taille * Math.cos(angle - 0.4), x2 - taille * Math.cos(angle + 0.4)},
                new double[] {y2, y2 - taille * Math.sin(angle - 0.4), y2 - taille * Math.sin(angle + 0.4)},
                3);
    }

    /**
     * Barre une piste fermée d'une croix.
     *
     * @param g contexte graphique
     * @param x abscisse du milieu
     * @param y ordonnée du milieu
     */
    private void barrer(GraphicsContext g, double x, double y) {
        g.setLineDashes();
        g.setLineWidth(1.8);
        g.strokeLine(x - 5, y - 5, x + 5, y + 5);
        g.strokeLine(x - 5, y + 5, x + 5, y - 5);
    }

    /**
     * Dessine l'itinéraire sous les pistes, en orange translucide et épais.
     *
     * @param g contexte graphique
     */
    private void dessinerTrajet(GraphicsContext g) {
        if (trajet == null || trajet.arcs().isEmpty()) {
            return;
        }
        g.setStroke(TRAJET);
        g.setLineWidth(10);
        g.setLineDashes();
        g.setLineCap(StrokeLineCap.ROUND);
        g.beginPath();
        boolean premier = true;
        for (Arc arc : trajet.arcs()) {
            double[] geo = arcsDessines.get(arc);
            if (geo == null) {
                continue;
            }
            if (premier) {
                g.moveTo(geo[0], geo[1]);
                premier = false;
            }
            g.quadraticCurveTo(geo[2], geo[3], geo[4], geo[5]);
        }
        g.stroke();
        g.setLineCap(StrokeLineCap.BUTT);
    }

    /**
     * Numérote les étapes de l'itinéraire sur la carte.
     *
     * @param g contexte graphique
     */
    private void dessinerEtapes(GraphicsContext g) {
        if (trajet == null) {
            return;
        }
        g.setFont(Font.font("SansSerif", FontWeight.BOLD, 9));
        g.setTextAlign(TextAlignment.LEFT);
        List<Arc> arcs = trajet.arcs();
        for (int i = 0; i < arcs.size(); i++) {
            double[] geo = arcsDessines.get(arcs.get(i));
            if (geo == null) {
                continue;
            }
            double t = 0.3;
            double x = (1 - t) * (1 - t) * geo[0] + 2 * (1 - t) * t * geo[2] + t * t * geo[4];
            double y = (1 - t) * (1 - t) * geo[1] + 2 * (1 - t) * t * geo[3] + t * t * geo[5];
            g.setFill(ACCENT);
            g.fillOval(x - 7, y - 7, 14, 14);
            g.setFill(Color.WHITE);
            g.fillText(String.valueOf(i + 1), x - 2.5, y + 3.5);
        }
    }

    /**
     * Dessine les points et la sélection courante.
     *
     * @param g contexte graphique
     */
    private void dessinerPoints(GraphicsContext g) {
        for (int i = 0; i < domaine.nbPoints(); i++) {
            g.setFill(Color.WHITE);
            g.setStroke(NOIR);
            g.setLineWidth(1);
            g.fillOval(xs[i] - RAYON_POINT, ys[i] - RAYON_POINT, 2 * RAYON_POINT, 2 * RAYON_POINT);
            g.strokeOval(xs[i] - RAYON_POINT, ys[i] - RAYON_POINT, 2 * RAYON_POINT, 2 * RAYON_POINT);

            if (i == depart) {
                g.setStroke(ACCENT);
                g.setLineWidth(2.5);
                g.strokeOval(xs[i] - 8, ys[i] - 8, 16, 16);
            }
            if (i == arrivee) {
                g.setStroke(ROUGE);
                g.setLineWidth(2.5);
                g.strokeOval(xs[i] - 8, ys[i] - 8, 16, 16);
            }
        }
    }

    /**
     * Place le nom de chaque point en priorité, en évitant les traits et les autres textes.
     *
     * @param g contexte graphique
     */
    private void dessinerEtiquettesPoints(GraphicsContext g) {
        g.setFont(Font.font("SansSerif", 10));
        g.setTextAlign(TextAlignment.LEFT);
        for (int i = 0; i < domaine.nbPoints(); i++) {
            String nom = domaine.points().get(i).nom();
            double largeur = largeurTexte(nom, 10);
            double hauteur = 16;
            double[][] candidats = {
                {xs[i] + 9, ys[i] - 24},
                {xs[i] - largeur - 9, ys[i] - 24},
                {xs[i] + 9, ys[i] + 8},
                {xs[i] - largeur - 9, ys[i] + 8}
            };
            Texte choisi = null;
            for (double[] candidat : candidats) {
                Texte texte = new Texte(candidat[0], candidat[1], largeur, hauteur);
                if (dansCanvas(texte) && !chevaucheTexte(texte)
                        && !traverseUnTrait(texte.x(), texte.y(), largeur, hauteur)) {
                    choisi = texte;
                    break;
                }
            }
            if (choisi == null) {
                for (double[] candidat : candidats) {
                    Texte texte = new Texte(candidat[0], candidat[1], largeur, hauteur);
                    if (dansCanvas(texte) && !chevaucheTexte(texte)) {
                        choisi = texte;
                        break;
                    }
                }
            }
            if (choisi == null) {
                choisi = texteDansCanvas(candidats[0][0], candidats[0][1], largeur, hauteur);
            }
            textes.add(choisi);
            dessinerTexte(g, nom, choisi, TEXTE);
        }
    }

    /**
     * Place les étiquettes des arcs : milieu, tiers ou deux tiers, de chaque côté.
     *
     * <p>Les noms de points sont déjà placés. Les étiquettes des arcs du trajet passent avant
     * les autres. La première position sans recouvrement est retenue ; si aucune ne convient,
     * la position la moins gênante est utilisée pour que l'étiquette reste visible.</p>
     *
     * @param g contexte graphique
     */
    private void dessinerEtiquettesArcs(GraphicsContext g) {
        g.setFont(Font.font("SansSerif", 8.5));
        g.setTextAlign(TextAlignment.LEFT);

        List<EtiquetteArc> ordonnees = new ArrayList<>(etiquettes);
        ordonnees.sort(Comparator.comparing(etiquette -> !estDansTrajet(etiquette.arc())));

        for (EtiquetteArc etiquette : ordonnees) {
            double[] geo = etiquette.geo();
            double largeur = largeurTexte(etiquette.texte(), 8.5);
            double hauteur = 12;
            Texte choisi = null;
            Texte meilleur = null;
            int meilleurePenalite = Integer.MAX_VALUE;

            for (double fraction : new double[] {0.5, 1.0 / 3.0, 2.0 / 3.0}) {
                double pointX = bezierX(geo, fraction);
                double pointY = bezierY(geo, fraction);
                double deriveeX = 2 * (1 - fraction) * (geo[2] - geo[0])
                        + 2 * fraction * (geo[4] - geo[2]);
                double deriveeY = 2 * (1 - fraction) * (geo[3] - geo[1])
                        + 2 * fraction * (geo[5] - geo[3]);
                double norme = Math.max(1, Math.hypot(deriveeX, deriveeY));
                double normalX = -deriveeY / norme;
                double normalY = deriveeX / norme;

                for (double cote : new double[] {26, -26}) {
                    Texte candidat = new Texte(pointX + normalX * cote - largeur / 2,
                            pointY + normalY * cote - hauteur / 2, largeur, hauteur);
                    int penalite = 0;
                    if (!dansCanvas(candidat)) {
                        penalite += 10000;
                    }
                    if (chevaucheTexte(candidat)) {
                        penalite += 1000;
                    }
                    if (traverseUnTrait(candidat.x(), candidat.y(), largeur, hauteur)) {
                        penalite += 100;
                    }
                    if (penalite < meilleurePenalite) {
                        meilleurePenalite = penalite;
                        meilleur = candidat;
                    }
                    if (penalite == 0) {
                        choisi = candidat;
                        break;
                    }
                }
                if (choisi != null) {
                    break;
                }
            }
            if (choisi == null && meilleur != null) {
                choisi = texteDansCanvas(meilleur.x(), meilleur.y(), largeur, hauteur);
            }
            if (choisi == null) {
                continue;
            }
            textes.add(choisi);
            dessinerTexte(g, etiquette.texte(), choisi, etiquette.couleur());
        }
    }

    /**
     * Indique si un arc appartient au trajet affiché, directement ou par sa piste.
     *
     * @param arc arc à tester
     * @return {@code true} si l'arc ou sa piste fait partie du trajet
     */
    private boolean estDansTrajet(Arc arc) {
        if (trajet == null) {
            return false;
        }
        for (Arc parcouru : trajet.arcs()) {
            if (parcouru == arc) {
                return true;
            }
            if (arc instanceof TronconPiste troncon
                    && parcouru instanceof TronconPiste autre
                    && troncon.piste() == autre.piste()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Dessine un texte sur un fond crème semi-transparent.
     *
     * @param g       contexte graphique
     * @param texte   texte à afficher
     * @param zone    rectangle occupé par le texte
     * @param couleur couleur du texte
     */
    private void dessinerTexte(GraphicsContext g, String texte, Texte zone, Color couleur) {
        g.setFill(FOND_ETIQUETTE);
        g.fillRect(zone.x(), zone.y(), zone.largeur(), zone.hauteur());
        g.setFill(couleur);
        g.fillText(texte, zone.x() + 3, zone.y() + zone.hauteur() - 3);
    }

    /**
     * Vérifie qu'un rectangle d'étiquette tient dans le canevas.
     *
     * @param texte rectangle à tester
     * @return {@code true} si le rectangle tient entièrement dans le canevas
     */
    private boolean dansCanvas(Texte texte) {
        return texte.x() >= 2 && texte.y() >= 2
                && texte.x() + texte.largeur() <= getWidth() - 2
                && texte.y() + texte.hauteur() <= getHeight() - 2;
    }

    /**
     * Ramène un rectangle dans les limites du canevas.
     *
     * @param x       abscisse souhaitée
     * @param y       ordonnée souhaitée
     * @param largeur largeur du rectangle
     * @param hauteur hauteur du rectangle
     * @return le rectangle ajusté
     */
    private Texte texteDansCanvas(double x, double y, double largeur, double hauteur) {
        double xAjuste = Math.max(2, Math.min(getWidth() - largeur - 2, x));
        double yAjuste = Math.max(2, Math.min(getHeight() - hauteur - 2, y));
        return new Texte(xAjuste, yAjuste, largeur, hauteur);
    }

    /**
     * Indique si un rectangle recouvre un texte déjà placé.
     *
     * @param candidat rectangle candidat
     * @return {@code true} en cas de recouvrement
     */
    private boolean chevaucheTexte(Texte candidat) {
        for (Texte texte : textes) {
            if (candidat.chevauche(texte)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Estime la largeur d'un texte.
     *
     * @param texte  texte mesuré
     * @param taille taille de police
     * @return la largeur estimée, en pixels
     */
    private double largeurTexte(String texte, double taille) {
        return texte.length() * taille * 0.58 + 8;
    }

    /**
     * Indique si un trait traverse un rectangle d'étiquette.
     *
     * @param x       abscisse du rectangle
     * @param y       ordonnée du rectangle
     * @param largeur largeur du rectangle
     * @param hauteur hauteur du rectangle
     * @return {@code true} si un trait passe dans le rectangle
     */
    private boolean traverseUnTrait(double x, double y, double largeur, double hauteur) {
        for (double[] trait : traits) {
            for (int pas = 0; pas <= 12; pas++) {
                double t = pas / 12.0;
                double px = trait[0] + (trait[2] - trait[0]) * t;
                double py = trait[1] + (trait[3] - trait[1]) * t;
                if (px >= x - 2 && px <= x + largeur + 2 && py >= y - 2 && py <= y + hauteur + 2) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Dessine la légende compacte dans un cadre en bas à gauche.
     *
     * @param g       contexte graphique
     * @param hauteur hauteur du canevas
     */
    private void legende(GraphicsContext g, double hauteur) {
        double x = 12;
        double y = hauteur - 92;
        g.setFill(Color.web("#FFFFFF", 0.92));
        g.fillRect(x, y, 150, 84);
        g.setStroke(CONTOUR);
        g.setLineWidth(1);
        g.strokeRect(x, y, 150, 84);

        g.setFont(Font.font("SansSerif", 9));
        g.setTextAlign(TextAlignment.LEFT);
        ligneLegende(g, x + 8, y + 14, VERT, "Vert");
        ligneLegende(g, x + 8, y + 27, BLEU, "Bleu");
        ligneLegende(g, x + 8, y + 40, ROUGE, "Rouge");
        ligneLegende(g, x + 8, y + 53, NOIR, "Noir");
        ligneLegende(g, x + 8, y + 66, REMONTEE, "Remontée");
        g.setStroke(TRAJET);
        g.setLineWidth(8);
        g.strokeLine(x + 8, y + 78, x + 30, y + 78);
        g.setFill(TEXTE);
        g.fillText("Trajet", x + 38, y + 81);
    }

    /**
     * Dessine une entrée de légende.
     *
     * @param g       contexte graphique
     * @param x       abscisse de l'échantillon
     * @param y       ordonnée de l'échantillon
     * @param couleur couleur de l'échantillon
     * @param texte   libellé de l'entrée
     */
    private void ligneLegende(GraphicsContext g, double x, double y, Color couleur, String texte) {
        g.setStroke(couleur);
        g.setLineWidth(2);
        g.setLineDashes();
        g.strokeLine(x, y, x + 20, y);
        g.setFill(TEXTE);
        g.fillText(texte, x + 28, y + 3);
    }

    /**
     * Retourne la couleur associée à un niveau de piste.
     *
     * @param niveau niveau de la piste
     * @return la couleur de tracé
     */
    private Color couleur(Niveau niveau) {
        return switch (niveau) {
            case VERT -> VERT;
            case BLEU -> BLEU;
            case ROUGE -> ROUGE;
            case NOIR -> NOIR;
        };
    }

    /**
     * Calcule la distance d'un point à un segment.
     *
     * @param x abscisse du point
     * @param y ordonnée du point
     * @param s segment testé
     * @return la distance, en pixels
     */
    private double distanceSegment(double x, double y, Segment s) {
        double dx = s.x2() - s.x1();
        double dy = s.y2() - s.y1();
        double norme = Math.max(1, dx * dx + dy * dy);
        double t = Math.max(0, Math.min(1, ((x - s.x1()) * dx + (y - s.y1()) * dy) / norme));
        double qx = s.x1() + t * dx;
        double qy = s.y1() + t * dy;
        return Math.hypot(x - qx, y - qy);
    }
}
