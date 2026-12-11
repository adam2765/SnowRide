package snowride.algorithmes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import snowride.donnees.ChargeurDomaine;
import snowride.modele.Domaine;

/**
 * Tests du calcul de flot maximum.
 */
class FlotMaxTest {

    private static Domaine vallees;
    private static Domaine col;

    @BeforeAll
    static void chargerDomaines() throws Exception {
        vallees = ChargeurDomaine.charger(Path.of("donnees", "domaine2_vallees.txt"));
        col = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));
    }

    @Test
    @DisplayName("Domaine des Vallées : flot maximum 1800, coupe minimale TS3 Plateau")
    void flotMaxVallees() {
        FlotMax.Resultat resultat = FlotMax.calculer(vallees);

        assertEquals(1800, resultat.flotMax());
        assertEquals(1, resultat.coupeMinimale().size());
        assertEquals("TS3 Plateau", resultat.coupeMinimale().get(0).nom());
    }

    @Test
    @DisplayName("Domaine du Col : flot maximum 800, coupe minimale Teleski du Col")
    void flotMaxCol() {
        FlotMax.Resultat resultat = FlotMax.calculer(col);

        assertEquals(800, resultat.flotMax());
        assertEquals(1, resultat.coupeMinimale().size());
        assertEquals("Teleski du Col", resultat.coupeMinimale().get(0).nom());
    }
}
