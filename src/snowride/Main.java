package snowride;

import java.nio.file.Path;

/**
 * Point d'entrée en ligne de commande de SnowRide.
 *
 * <p>Le programme charge un fichier de domaine passé en argument et affiche le nombre de points
 * et le nombre d'arcs du graphe, ainsi que les éventuels avertissements de chargement.</p>
 */
public final class Main {

    /**
     * Classe utilitaire : aucune instance n'est créée.
     */
    private Main() {
    }

    /**
     * Charge un domaine et affiche sa taille.
     *
     * @param args un unique argument : le chemin du fichier de domaine
     */
    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage : java snowride.Main <fichier>");
            System.exit(2);
            return;
        }

        try {
            Domaine domaine = ChargeurDomaine.charger(Path.of(args[0]));
            if (!domaine.nom().isEmpty()) {
                System.out.println("Domaine : " + domaine.nom());
            }
            System.out.println("Nombre de points : " + domaine.nbPoints());
            System.out.println("Nombre d'arcs : " + domaine.tousLesArcs().size());
            for (String avertissement : domaine.avertissements()) {
                System.out.println("Avertissement : " + avertissement);
            }
        } catch (FormatDomaineException e) {
            System.err.println("Erreur de format : " + e.getMessage());
            System.exit(1);
        }
    }
}
