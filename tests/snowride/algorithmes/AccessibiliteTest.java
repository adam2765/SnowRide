package snowride.algorithmes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import snowride.donnees.ChargeurDomaine;
import snowride.modele.Arc;
import snowride.modele.Domaine;
import snowride.modele.Point;

/**
 * Tests de l'analyse d'accessibilité.
 */
class AccessibiliteTest {

    private static Domaine col;
    private static Domaine limites;

    @BeforeAll
    static void chargerDomaines() throws Exception {
        col = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));
        limites = ChargeurDomaine.charger(Path.of("donnees", "domaine3_limites.txt"));
    }

    @Test
    @DisplayName("Domaine du Col : tous les points sont accessibles et permettent le retour")
    void colEntierementAccessible() {
        assertTrue(Accessibilite.pointsInaccessibles(col, Arc::estPraticable).isEmpty());
        assertTrue(Accessibilite.pointsSansRetour(col, Arc::estPraticable).isEmpty());
    }

    @Test
    @DisplayName("Domaine des Limites : T inaccessible, U sans retour")
    void limitesCulDeSac() {
        List<String> inaccessibles = ids(Accessibilite.pointsInaccessibles(limites, Arc::estPraticable));
        assertEquals(List.of("T"), inaccessibles);

        List<String> sansRetour = ids(Accessibilite.pointsSansRetour(limites, Arc::estPraticable));
        assertEquals(List.of("U"), sansRetour);
    }

    @Test
    @DisplayName("Sans aucun arc utilisable, seuls les fronts de neige restent accessibles")
    void filtreRefusantTout() {
        List<String> inaccessibles = ids(Accessibilite.pointsInaccessibles(col, arc -> false));
        assertEquals(List.of("P", "J", "C", "R"), inaccessibles);
    }

    /**
     * Extrait les identifiants d'une liste de points.
     *
     * @param points points à convertir
     * @return les identifiants, dans l'ordre de la liste
     */
    private static List<String> ids(List<Point> points) {
        return points.stream().map(Point::id).toList();
    }
}
