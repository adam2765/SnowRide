package snowride;

import java.nio.file.Path;

import snowride.donnees.ChargeurDomaine;
import snowride.donnees.FormatDomaineException;
import snowride.modele.Domaine;
import snowride.vue.VueConsole;

/**
 * Point d'entrée console de SnowRide.
 *
 * <p>Usage : {@code java snowride.Main <fichier-domaine> [fichier-scenario]} ou
 * {@code java snowride.Main <fichier-domaine> --scenario <fichier-scenario>}.</p>
 */
public final class Main {

    /**
     * Classe utilitaire : aucune instance n'est créée.
     */
    private Main() {
    }

    /**
     * Charge le domaine et lance la vue console.
     *
     * @param args fichier de domaine, puis scénario optionnel
     */
    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage : java snowride.Main <domaine> [scenario]");
            System.exit(2);
            return;
        }
        Path fichier = Path.of(args[0]);
        Path scenario = null;
        if (args.length >= 3 && args[1].equals("--scenario")) {
            scenario = Path.of(args[2]);
        } else if (args.length >= 2) {
            scenario = Path.of(args[1]);
        }
        try {
            Domaine domaine = ChargeurDomaine.charger(fichier);
            new VueConsole(domaine, scenario).demarrer();
        } catch (FormatDomaineException e) {
            System.err.println("Erreur de format : " + e.getMessage());
            System.exit(1);
        }
    }
}
