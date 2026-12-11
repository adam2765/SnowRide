package snowride.llm;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Petit parseur JSON plat, sans dépendance externe.
 *
 * <p>Il accepte un objet dont les valeurs sont des chaînes, nombres, booléens ou {@code null}.
 * Il sert à lire la réponse du modèle, qui doit être un objet plat.</p>
 */
final class JsonPlat {

    /**
     * Classe utilitaire.
     */
    private JsonPlat() {
    }

    /**
     * Parse un objet JSON plat.
     *
     * @param json texte JSON
     * @return les champs de l'objet
     * @throws IllegalArgumentException si le JSON est invalide ou imbriqué
     */
    static Map<String, Object> parserObjet(String json) {
        int[] index = {0};
        sauterEspaces(json, index);
        attendre(json, index, '{');
        Map<String, Object> objet = new LinkedHashMap<>();
        sauterEspaces(json, index);
        if (index[0] < json.length() && json.charAt(index[0]) == '}') {
            index[0]++;
        } else {
            while (true) {
                sauterEspaces(json, index);
                String cle = lireChaine(json, index);
                sauterEspaces(json, index);
                attendre(json, index, ':');
                sauterEspaces(json, index);
                objet.put(cle, lireValeur(json, index));
                sauterEspaces(json, index);
                if (index[0] >= json.length()) {
                    throw new IllegalArgumentException("JSON incomplet");
                }
                char separateur = json.charAt(index[0]++);
                if (separateur == '}') {
                    break;
                }
                if (separateur != ',') {
                    throw new IllegalArgumentException("séparateur attendu");
                }
            }
        }
        sauterEspaces(json, index);
        if (index[0] != json.length()) {
            throw new IllegalArgumentException("texte après le JSON");
        }
        return objet;
    }

    /**
     * Extrait la première valeur de chaîne associée à une clé dans un JSON plus large.
     *
     * <p>Utilisé pour lire le champ {@code content} de la réponse de l'API.</p>
     *
     * @param json texte JSON complet
     * @param cle  clé recherchée
     * @return la valeur de chaîne
     * @throws IllegalArgumentException si la clé ou la chaîne est absente
     */
    static String extraireChaine(String json, String cle) {
        int position = json.indexOf("\"" + cle + "\"");
        if (position < 0) {
            throw new IllegalArgumentException("clé absente : " + cle);
        }
        int[] index = {position + cle.length() + 2};
        sauterEspaces(json, index);
        attendre(json, index, ':');
        sauterEspaces(json, index);
        return lireChaine(json, index);
    }

    /**
     * Échappe une chaîne pour l'insérer dans du JSON.
     *
     * @param texte texte à échapper
     * @return la chaîne JSON, guillemets compris
     */
    static String chaine(String texte) {
        StringBuilder resultat = new StringBuilder("\"");
        for (int i = 0; i < texte.length(); i++) {
            char caractere = texte.charAt(i);
            switch (caractere) {
                case '"' -> resultat.append("\\\"");
                case '\\' -> resultat.append("\\\\");
                case '\n' -> resultat.append("\\n");
                case '\r' -> resultat.append("\\r");
                case '\t' -> resultat.append("\\t");
                default -> {
                    if (caractere < 0x20) {
                        resultat.append(String.format("\\u%04x", (int) caractere));
                    } else {
                        resultat.append(caractere);
                    }
                }
            }
        }
        return resultat.append('"').toString();
    }

    /**
     * Lit une valeur JSON plate.
     *
     * @param json  texte JSON
     * @param index position courante
     * @return la valeur lue
     */
    private static Object lireValeur(String json, int[] index) {
        if (index[0] >= json.length()) {
            throw new IllegalArgumentException("valeur absente");
        }
        char caractere = json.charAt(index[0]);
        if (caractere == '"') {
            return lireChaine(json, index);
        }
        if (caractere == 't') {
            attendreMot(json, index, "true");
            return Boolean.TRUE;
        }
        if (caractere == 'f') {
            attendreMot(json, index, "false");
            return Boolean.FALSE;
        }
        if (caractere == 'n') {
            attendreMot(json, index, "null");
            return null;
        }
        if (caractere == '-' || Character.isDigit(caractere)) {
            return lireNombre(json, index);
        }
        throw new IllegalArgumentException("valeur non supportée");
    }

    /**
     * Lit une chaîne JSON avec ses échappements.
     *
     * @param json  texte JSON
     * @param index position courante
     * @return la chaîne lue
     */
    private static String lireChaine(String json, int[] index) {
        attendre(json, index, '"');
        StringBuilder resultat = new StringBuilder();
        while (index[0] < json.length()) {
            char caractere = json.charAt(index[0]++);
            if (caractere == '"') {
                return resultat.toString();
            }
            if (caractere != '\\') {
                resultat.append(caractere);
                continue;
            }
            if (index[0] >= json.length()) {
                throw new IllegalArgumentException("échappement incomplet");
            }
            char echappe = json.charAt(index[0]++);
            switch (echappe) {
                case '"' -> resultat.append('"');
                case '\\' -> resultat.append('\\');
                case '/' -> resultat.append('/');
                case 'b' -> resultat.append('\b');
                case 'f' -> resultat.append('\f');
                case 'n' -> resultat.append('\n');
                case 'r' -> resultat.append('\r');
                case 't' -> resultat.append('\t');
                case 'u' -> {
                    if (index[0] + 4 > json.length()) {
                        throw new IllegalArgumentException("unicode incomplet");
                    }
                    resultat.append((char) Integer.parseInt(json.substring(index[0], index[0] + 4), 16));
                    index[0] += 4;
                }
                default -> throw new IllegalArgumentException("échappement inconnu");
            }
        }
        throw new IllegalArgumentException("chaîne non terminée");
    }

    /**
     * Lit un nombre JSON.
     *
     * @param json  texte JSON
     * @param index position courante
     * @return un entier ou un réel
     */
    private static Object lireNombre(String json, int[] index) {
        int debut = index[0];
        boolean reel = false;
        while (index[0] < json.length()) {
            char caractere = json.charAt(index[0]);
            if (caractere == '.' || caractere == 'e' || caractere == 'E') {
                reel = true;
            }
            if (!(Character.isDigit(caractere) || caractere == '-'
                    || caractere == '+' || caractere == '.' || caractere == 'e' || caractere == 'E')) {
                break;
            }
            index[0]++;
        }
        String valeur = json.substring(debut, index[0]);
        try {
            return reel ? Double.parseDouble(valeur) : Long.parseLong(valeur);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("nombre invalide");
        }
    }

    /**
     * Vérifie la présence d'un caractère.
     *
     * @param json     texte
     * @param index    position courante
     * @param attendu  caractère attendu
     */
    private static void attendre(String json, int[] index, char attendu) {
        if (index[0] >= json.length() || json.charAt(index[0]) != attendu) {
            throw new IllegalArgumentException("caractère attendu : " + attendu);
        }
        index[0]++;
    }

    /**
     * Vérifie la présence d'un mot.
     *
     * @param json    texte
     * @param index   position courante
     * @param attendu mot attendu
     */
    private static void attendreMot(String json, int[] index, String attendu) {
        if (!json.startsWith(attendu, index[0])) {
            throw new IllegalArgumentException("mot attendu : " + attendu);
        }
        index[0] += attendu.length();
    }

    /**
     * Ignore les espaces JSON.
     *
     * @param json  texte
     * @param index position courante
     */
    private static void sauterEspaces(String json, int[] index) {
        while (index[0] < json.length() && Character.isWhitespace(json.charAt(index[0]))) {
            index[0]++;
        }
    }
}
