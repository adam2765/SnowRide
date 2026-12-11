package snowride.vue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import snowride.donnees.ChargeurDomaine;
import snowride.modele.Critere;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;

/**
 * Tests de l'affichage de la vue console.
 */
class VueConsoleTest {

    @Test
    @DisplayName("Critère DISTANCE : l'itinéraire est affiché en mètres")
    void distanceAfficheeEnMetres() throws Exception {
        Domaine domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));
        VueConsole vue = new VueConsole(domaine, null);
        Itineraire itineraire = new Itineraire(List.of(), 2750, Critere.DISTANCE);

        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            vue.afficherItineraire(itineraire);
        } finally {
            System.setOut(original);
        }

        String sortie = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(sortie.contains("Itinéraire (2750 m)"));
        assertFalse(sortie.contains("2750 min"));
    }
}
