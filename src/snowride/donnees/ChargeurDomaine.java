package snowride.donnees;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import snowride.modele.Arc;
import snowride.modele.Domaine;
import snowride.modele.Infrastructure;
import snowride.modele.Niveau;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Remontee;
import snowride.modele.TronconPiste;
import snowride.modele.TypeInfrastructure;
import snowride.modele.TypeRemontee;

/**
 * Chargeur de domaine au format texte de SnowRide.
 *
 * <p>Le fichier est en UTF-8, une instruction par ligne, les champs étant séparés par des
 * points-virgules. Les lignes vides et celles commençant par {@code #} sont ignorées. Les
 * instructions reconnues sont {@code DOMAINE}, {@code POINT}, {@code PISTE}, {@code TRONCON},
 * {@code REMONTEE} et {@code INFRA}.</p>
 *
 * <p>La première anomalie bloquante rencontrée lève une {@link FormatDomaineException} portant le
 * numéro de ligne fautif. Les anomalies non bloquantes (absence de front de neige, piste sans
 * tronçon, domaine non fortement connexe) sont collectées dans les avertissements du
 * {@link Domaine}.</p>
 *
 * <p>Les règles reproduisent celles du validateur de référence {@code outils/valider.py}.</p>
 */
public final class ChargeurDomaine {

    private static final Set<String> NIVEAUX = Set.of("VERT", "BLEU", "ROUGE", "NOIR");
    private static final Set<String> TYPES_REMONTEE =
            Set.of("TELESKI", "TELESIEGE", "TELECABINE", "TELEPHERIQUE");
    private static final Set<String> TYPES_INFRASTRUCTURE =
            Set.of("SALLE_HORS_SAC", "SANITAIRES", "POSTE_SECOURS", "AUTRE");
    private static final Set<String> ETATS = Set.of("ouverte", "fermee");

    /**
     * Classe utilitaire : aucune instance n'est créée.
     */
    private ChargeurDomaine() {
    }

    /**
     * Charge un domaine depuis un fichier texte.
     *
     * @param fichier chemin du fichier de domaine
     * @return le domaine chargé, avec ses avertissements
     * @throws FormatDomaineException si le fichier est illisible ou ne respecte pas le format
     */
    public static Domaine charger(Path fichier) throws FormatDomaineException {
        List<String> lignes;
        try {
            lignes = Files.readAllLines(fichier, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new FormatDomaineException(0, "impossible de lire le fichier " + fichier, e);
        }

        String nom = "";
        Map<String, Point> points = new LinkedHashMap<>();
        Map<String, Piste> pistes = new LinkedHashMap<>();
        List<Arc> arcs = new ArrayList<>();
        List<Remontee> remontees = new ArrayList<>();
        List<Infrastructure> infrastructures = new ArrayList<>();

        for (int i = 0; i < lignes.size(); i++) {
            int numero = i + 1;
            String ligne = lignes.get(i).strip();
            if (ligne.isEmpty() || ligne.startsWith("#")) {
                continue;
            }
            String[] champs = ligne.split(";", -1);
            switch (champs[0]) {
                case "DOMAINE" -> {
                    if (champs.length >= 2) {
                        nom = champs[1];
                    }
                }
                case "POINT" -> {
                    verifierNombreChamps(champs, 6, numero);
                    String id = champs[1];
                    if (points.containsKey(id)) {
                        throw new FormatDomaineException(numero, "point en double : " + id);
                    }
                    int altitude = entier(champs[3], numero, "altitude");
                    points.put(id, new Point(points.size(), id, champs[2], altitude,
                            "oui".equals(champs[4]), "oui".equals(champs[5])));
                }
                case "PISTE" -> {
                    verifierNombreChamps(champs, 4, numero);
                    if (!NIVEAUX.contains(champs[2])) {
                        throw new FormatDomaineException(numero, "niveau inconnu : " + champs[2]);
                    }
                    if (!ETATS.contains(champs[3])) {
                        throw new FormatDomaineException(numero, "etat inconnu : " + champs[3]);
                    }
                    pistes.put(champs[1], new Piste(champs[1], Niveau.valueOf(champs[2]),
                            "ouverte".equals(champs[3])));
                }
                case "TRONCON" -> {
                    verifierNombreChamps(champs, 6, numero);
                    Piste piste = pistes.get(champs[1]);
                    if (piste == null) {
                        throw new FormatDomaineException(numero, "piste inconnue : " + champs[1]);
                    }
                    Point origine = pointConnu(points, champs[2], numero);
                    Point destination = pointConnu(points, champs[3], numero);
                    int distance = entier(champs[4], numero, "distance");
                    int duree = entier(champs[5], numero, "duree");
                    if (origine.indice() == destination.indice()) {
                        throw new FormatDomaineException(numero,
                                "boucle : origine et destination identiques");
                    }
                    if (distance <= 0 || duree <= 0) {
                        throw new FormatDomaineException(numero, "distance ou duree <= 0");
                    }
                    if (origine.altitude() < destination.altitude()) {
                        throw new FormatDomaineException(numero, "troncon qui monte");
                    }
                    if (origine.altitude() == destination.altitude() && piste.niveau() != Niveau.VERT) {
                        throw new FormatDomaineException(numero, "troncon plat hors piste verte");
                    }
                    TronconPiste troncon = new TronconPiste(piste, origine.indice(),
                            destination.indice(), duree, distance);
                    piste.ajouterTroncon(troncon);
                    arcs.add(troncon);
                }
                case "REMONTEE" -> {
                    verifierNombreChamps(champs, 9, numero);
                    if (!TYPES_REMONTEE.contains(champs[2])) {
                        throw new FormatDomaineException(numero, "type inconnu : " + champs[2]);
                    }
                    if (!ETATS.contains(champs[8])) {
                        throw new FormatDomaineException(numero, "etat inconnu : " + champs[8]);
                    }
                    Point origine = pointConnu(points, champs[3], numero);
                    Point destination = pointConnu(points, champs[4], numero);
                    int distance = entier(champs[5], numero, "distance");
                    int duree = entier(champs[6], numero, "duree");
                    int capacite = entier(champs[7], numero, "capacite");
                    if (distance <= 0 || duree <= 0 || capacite <= 0) {
                        throw new FormatDomaineException(numero,
                                "distance, duree ou capacite <= 0");
                    }
                    if (origine.altitude() >= destination.altitude()) {
                        throw new FormatDomaineException(numero, "remontee qui ne monte pas");
                    }
                    Remontee remontee = new Remontee(champs[1], TypeRemontee.valueOf(champs[2]),
                            origine.indice(), destination.indice(), duree, distance, capacite,
                            "ouverte".equals(champs[8]));
                    arcs.add(remontee);
                    remontees.add(remontee);
                }
                case "INFRA" -> {
                    verifierNombreChamps(champs, 5, numero);
                    if (!TYPES_INFRASTRUCTURE.contains(champs[2])
                            || !points.containsKey(champs[3])
                            || !ETATS.contains(champs[4])) {
                        throw new FormatDomaineException(numero, "infrastructure invalide");
                    }
                    infrastructures.add(new Infrastructure(champs[1],
                            TypeInfrastructure.valueOf(champs[2]), points.get(champs[3]),
                            "ouverte".equals(champs[4])));
                }
                default -> throw new FormatDomaineException(numero, "mot-cle inconnu : " + champs[0]);
            }
        }

        if (points.isEmpty()) {
            throw new FormatDomaineException(0, "aucun point");
        }

        Domaine domaine = new Domaine(nom, points.size());
        points.values().forEach(domaine::ajouterPoint);
        arcs.forEach(domaine::ajouterArc);
        pistes.values().forEach(domaine::ajouterPiste);
        remontees.forEach(domaine::ajouterRemontee);
        infrastructures.forEach(domaine::ajouterInfrastructure);

        ajouterAvertissements(domaine, points.values(), pistes.values());
        return domaine;
    }

    /**
     * Calcule et enregistre les avertissements non bloquants du domaine.
     *
     * @param domaine domaine à compléter
     * @param points  points du domaine, dans l'ordre des indices
     * @param pistes  pistes du domaine, dans l'ordre de déclaration
     */
    private static void ajouterAvertissements(Domaine domaine, Iterable<Point> points,
                                              Iterable<Piste> pistes) {
        boolean frontDeNeige = false;
        for (Point point : points) {
            if (point.frontDeNeige()) {
                frontDeNeige = true;
                break;
            }
        }
        if (!frontDeNeige) {
            domaine.ajouterAvertissement("aucun front de neige");
        }

        for (Piste piste : pistes) {
            if (piste.troncons().isEmpty()) {
                domaine.ajouterAvertissement("piste sans troncon : " + piste.nom());
            }
        }

        if (!estFortementConnexe(domaine, false)) {
            domaine.ajouterAvertissement("domaine non fortement connexe (H15), meme tout ouvert");
        } else if (!estFortementConnexe(domaine, true)) {
            domaine.ajouterAvertissement("non fortement connexe avec les arcs praticables");
        }
    }

    /**
     * Teste si le graphe du domaine est fortement connexe.
     *
     * <p>Le test consiste à vérifier que tous les points sont atteignables depuis le point
     * d'indice 0 en suivant les successeurs, puis en suivant les prédécesseurs.</p>
     *
     * @param domaine                domaine à tester
     * @param arcsPraticablesSeulement {@code true} pour ignorer les arcs non praticables
     * @return {@code true} si le graphe est fortement connexe
     */
    private static boolean estFortementConnexe(Domaine domaine, boolean arcsPraticablesSeulement) {
        int n = domaine.nbPoints();
        if (n == 0) {
            return true;
        }
        boolean[] atteints = new boolean[n];
        parcourir(domaine, 0, arcsPraticablesSeulement, true, atteints);
        if (compter(atteints) != n) {
            return false;
        }
        Arrays.fill(atteints, false);
        parcourir(domaine, 0, arcsPraticablesSeulement, false, atteints);
        return compter(atteints) == n;
    }

    /**
     * Parcourt le graphe en profondeur depuis un point, dans un sens donné.
     *
     * @param domaine                 domaine à parcourir
     * @param depart                  indice du point de départ
     * @param arcsPraticablesSeulement {@code true} pour ignorer les arcs non praticables
     * @param sensDirect              {@code true} pour suivre les successeurs, {@code false} pour
     *                                suivre les prédécesseurs
     * @param atteints                tableau des points atteints, mis à jour par le parcours
     */
    private static void parcourir(Domaine domaine, int depart, boolean arcsPraticablesSeulement,
                                  boolean sensDirect, boolean[] atteints) {
        Deque<Integer> pile = new ArrayDeque<>();
        atteints[depart] = true;
        pile.push(depart);
        while (!pile.isEmpty()) {
            int courant = pile.pop();
            List<Arc> voisins = sensDirect
                    ? domaine.successeurs(courant)
                    : domaine.predecesseurs(courant);
            for (Arc arc : voisins) {
                if (arcsPraticablesSeulement && !arc.estPraticable()) {
                    continue;
                }
                int suivant = sensDirect ? arc.destination() : arc.origine();
                if (!atteints[suivant]) {
                    atteints[suivant] = true;
                    pile.push(suivant);
                }
            }
        }
    }

    /**
     * Compte le nombre de valeurs {@code true} dans un tableau.
     *
     * @param valeurs tableau de booléens
     * @return le nombre de valeurs vraies
     */
    private static int compter(boolean[] valeurs) {
        int total = 0;
        for (boolean valeur : valeurs) {
            if (valeur) {
                total++;
            }
        }
        return total;
    }

    /**
     * Vérifie que la ligne contient exactement le nombre de champs attendu.
     *
     * @param champs  champs de la ligne
     * @param attendu nombre de champs attendu
     * @param numero  numéro de la ligne
     * @throws FormatDomaineException si le nombre de champs est incorrect
     */
    private static void verifierNombreChamps(String[] champs, int attendu, int numero)
            throws FormatDomaineException {
        if (champs.length != attendu) {
            throw new FormatDomaineException(numero, "nombre de champs incorrect (attendu "
                    + attendu + ", trouve " + champs.length + ")");
        }
    }

    /**
     * Convertit un champ en entier.
     *
     * @param valeur valeur textuelle à convertir
     * @param numero numéro de la ligne
     * @param champ  nom du champ, utilisé dans le message d'erreur
     * @return la valeur entière
     * @throws FormatDomaineException si la valeur n'est pas un entier
     */
    private static int entier(String valeur, int numero, String champ)
            throws FormatDomaineException {
        try {
            return Integer.parseInt(valeur);
        } catch (NumberFormatException e) {
            throw new FormatDomaineException(numero,
                    "valeur entiere invalide pour " + champ + " : " + valeur);
        }
    }

    /**
     * Retourne le point portant l'identifiant donné.
     *
     * @param points points déjà chargés, indexés par identifiant
     * @param id     identifiant recherché
     * @param numero numéro de la ligne
     * @return le point correspondant
     * @throws FormatDomaineException si aucun point ne porte cet identifiant
     */
    private static Point pointConnu(Map<String, Point> points, String id, int numero)
            throws FormatDomaineException {
        Point point = points.get(id);
        if (point == null) {
            throw new FormatDomaineException(numero, "point inconnu : " + id);
        }
        return point;
    }
}
