package snowride.algorithmes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import snowride.donnees.ChargeurDomaine;
import snowride.modele.Domaine;

/**
 * Test P-01 : temps du parcours de glisse sur le grand domaine (domaine 4).
 *
 * <p>Le backtracking est exponentiel dans le pire cas : au-delà de 30 minutes, le temps explose
 * sur ce domaine, ce qui est relevé dans l'analyse critique.</p>
 */
class PerformanceTest {

    @Test
    @DisplayName("P-01 : le grand domaine se charge sans avertissement")
    void domaine4Charge() throws Exception {
        Domaine d = ChargeurDomaine.charger(Path.of("donnees", "domaine4_grand.txt"));
        assertEquals(40, d.nbPoints());
        assertTrue(d.avertissements().isEmpty());
    }

    @Test
    @DisplayName("P-01 : boucles de 20 puis 30 minutes en moins de 5 secondes")
    void parcoursGlisseRapide() throws Exception {
        Domaine d = ChargeurDomaine.charger(Path.of("donnees", "domaine4_grand.txt"));
        for (int minutes : new int[] {20, 30}) {
            long debut = System.nanoTime();
            ParcoursGlisse.Resultat r = ParcoursGlisse.chercher(d, 0, minutes, true);
            Duration duree = Duration.ofNanos(System.nanoTime() - debut);
            System.out.println("P-01 : " + minutes + " min -> " + r.descentes()
                    + " descentes, " + duree.toMillis() + " ms");
            assertTrue(r.duree() <= minutes);
            assertTrue(duree.toSeconds() < 5, minutes + " min : " + duree.toMillis() + " ms");
        }
    }
}
