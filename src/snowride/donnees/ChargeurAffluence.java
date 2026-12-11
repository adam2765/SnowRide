package snowride.donnees;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import snowride.modele.Demande;
import snowride.modele.Domaine;

/**
 * Chargeur de scénario d'affluence.
 *
 * <p>Le fichier est en UTF-8, une instruction par ligne, les champs étant séparés par des
 * points-virgules. Les lignes vides et celles commençant par {@code #} sont ignorées. Deux
 * instructions sont reconnues : {@code AFFLUENCE;nom} et
 * {@code DEMANDE;idOrigine;idDestination;skieursParHeure}.</p>
 *
 * <p>Toute anomalie bloquante lève une {@link FormatDomaineException} portant le numéro de la
 * ligne fautive.</p>
 */
public final class ChargeurAffluence {

    /**
     * Classe utilitaire : aucune instance n'est créée.
     */
    private ChargeurAffluence() {
    }

    /**
     * Charge les demandes d'un scénario d'affluence.
     *
     * <p>Les identifiants de points sont résolus grâce au domaine fourni : ils doivent donc
     * désigner des points existants.</p>
     *
     * @param fichier fichier de scénario
     * @param domaine domaine dans lequel résoudre les identifiants de points
     * @return la liste des demandes, dans l'ordre du fichier
     * @throws FormatDomaineException si le fichier est illisible ou mal formé
     */
    public static List<Demande> charger(Path fichier, Domaine domaine) throws FormatDomaineException {
        Objects.requireNonNull(fichier, "fichier");
        Objects.requireNonNull(domaine, "domaine");

        List<String> lignes;
        try {
            lignes = Files.readAllLines(fichier, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new FormatDomaineException(0, "impossible de lire le fichier " + fichier, e);
        }

        List<Demande> demandes = new ArrayList<>();
        for (int i = 0; i < lignes.size(); i++) {
            int numero = i + 1;
            String ligne = lignes.get(i).strip();
            if (ligne.isEmpty() || ligne.startsWith("#")) {
                continue;
            }
            String[] champs = ligne.split(";", -1);
            switch (champs[0]) {
                case "AFFLUENCE" -> verifierNombreChamps(champs, 2, numero);
                case "DEMANDE" -> {
                    verifierNombreChamps(champs, 4, numero);
                    int origine = indicePoint(domaine, champs[1], numero);
                    int destination = indicePoint(domaine, champs[2], numero);
                    int skieurs = entier(champs[3], numero, "skieurs/h");
                    if (skieurs <= 0) {
                        throw new FormatDomaineException(numero, "nombre de skieurs <= 0");
                    }
                    demandes.add(new Demande(origine, destination, skieurs));
                }
                default -> throw new FormatDomaineException(numero, "mot-cle inconnu : " + champs[0]);
            }
        }
        return demandes;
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
     * Résout l'indice d'un point à partir de son identifiant.
     *
     * @param domaine domaine de référence
     * @param id      identifiant du point
     * @param numero  numéro de la ligne
     * @return l'indice du point
     * @throws FormatDomaineException si le point est inconnu
     */
    private static int indicePoint(Domaine domaine, String id, int numero)
            throws FormatDomaineException {
        int indice = domaine.indexPoint(id);
        if (indice < 0) {
            throw new FormatDomaineException(numero, "point inconnu : " + id);
        }
        return indice;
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
}
