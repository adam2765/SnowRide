package snowride.donnees;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import snowride.modele.Domaine;

/**
 * Test C-02 : les fichiers du dossier {@code donnees/erreurs} sont rejetés avec le bon numéro de
 * ligne, et les fichiers « avertissement » se chargent en signalant l'anomalie.
 */
class ChargementErreursTest {

    private static final Path DOSSIER = Path.of("donnees", "erreurs");

    /**
     * Lit la liste {@code attendu.txt} : fichier ; ligne attendue ; description.
     */
    private static List<String[]> lireAttendus() throws IOException {
        return Files.readAllLines(DOSSIER.resolve("attendu.txt")).stream()
                .filter(l -> !l.isBlank() && !l.startsWith("#"))
                .map(l -> l.split(";"))
                .toList();
    }

    @Test
    @DisplayName("C-02 : chaque fichier faux est rejeté à la ligne indiquée")
    void fichiersFauxRejetes() throws IOException {
        for (String[] attendu : lireAttendus()) {
            String fichier = attendu[0];
            if (fichier.startsWith("avert_")) {
                continue;
            }
            int ligne = Integer.parseInt(attendu[1]);
            FormatDomaineException e = assertThrows(FormatDomaineException.class,
                    () -> ChargeurDomaine.charger(DOSSIER.resolve(fichier)), fichier);
            assertEquals(ligne, e.getLigne(), fichier + " : " + e.getMessage());
        }
    }

    @Test
    @DisplayName("C-02 : les fichiers à avertissement se chargent et signalent l'anomalie")
    void fichiersAvertissement() throws Exception {
        for (String[] attendu : lireAttendus()) {
            String fichier = attendu[0];
            if (!fichier.startsWith("avert_")) {
                continue;
            }
            Domaine d = ChargeurDomaine.charger(DOSSIER.resolve(fichier));
            assertFalse(d.avertissements().isEmpty(), fichier);
        }
    }
}
