package snowride.algorithmes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.donnees.ChargeurDomaine;
import snowride.modele.Arc;
import snowride.modele.Critere;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;
import snowride.modele.Niveau;
import snowride.modele.TronconPiste;

/**
 * Tests du calcul de plus court chemin sur le domaine du Col.
 */
class PlusCourtCheminTest {

    private static Domaine domaine;

    @BeforeAll
    static void chargerDomaine() throws Exception {
        domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));
    }

    @Test
    @DisplayName("Col vers Front de neige : 7 minutes par la Noire du Col puis la Bleue")
    void colVersFrontSeptMinutes() {
        Optional<Itineraire> resultat = PlusCourtChemin.chercher(domaine,
                domaine.indexPoint("C"), domaine.indexPoint("F"), Critere.DUREE,
                Arc::estPraticable);

        assertTrue(resultat.isPresent());
        Itineraire itineraire = resultat.orElseThrow();
        assertEquals(7, itineraire.cout());
        assertEquals(2, itineraire.arcs().size());

        TronconPiste premiere = (TronconPiste) itineraire.arcs().get(0);
        assertEquals("Noire du Col", premiere.piste().nom());
        TronconPiste seconde = (TronconPiste) itineraire.arcs().get(1);
        assertEquals("Bleue du Plateau", seconde.piste().nom());
    }

    @Test
    @DisplayName("Niveau maximal ROUGE : 8 minutes par la Rouge du Col puis la Bleue")
    void niveauMaxRougeHuitMinutes() {
        FiltreArcs maxRouge = arc -> arc.estPraticable()
                && (!(arc instanceof TronconPiste troncon)
                        || troncon.piste().niveau() != Niveau.NOIR);

        Optional<Itineraire> resultat = PlusCourtChemin.chercher(domaine,
                domaine.indexPoint("C"), domaine.indexPoint("F"), Critere.DUREE, maxRouge);

        assertTrue(resultat.isPresent());
        assertEquals(8, resultat.orElseThrow().cout());
        List<Arc> arcs = resultat.orElseThrow().arcs();
        assertEquals("Rouge du Col", ((TronconPiste) arcs.get(0)).piste().nom());
    }

    @Test
    @DisplayName("Critère distance : 2 500 mètres par la Noire du Col")
    void critereDistance() {
        Optional<Itineraire> resultat = PlusCourtChemin.chercher(domaine,
                domaine.indexPoint("C"), domaine.indexPoint("F"), Critere.DISTANCE,
                Arc::estPraticable);

        assertTrue(resultat.isPresent());
        assertEquals(2500, resultat.orElseThrow().cout());
    }

    @Test
    @DisplayName("Aucun itinéraire si le filtre refuse tous les arcs")
    void itineraireImpossible() {
        Optional<Itineraire> resultat = PlusCourtChemin.chercher(domaine,
                domaine.indexPoint("C"), domaine.indexPoint("F"), Critere.DUREE,
                arc -> false);

        assertTrue(resultat.isEmpty());
    }

    @Test
    @DisplayName("Départ et arrivée confondus : itinéraire vide de coût nul")
    void departEgalArrivee() {
        Optional<Itineraire> resultat = PlusCourtChemin.chercher(domaine,
                domaine.indexPoint("C"), domaine.indexPoint("C"), Critere.DUREE,
                Arc::estPraticable);

        assertTrue(resultat.isPresent());
        assertEquals(0, resultat.orElseThrow().cout());
        assertTrue(resultat.orElseThrow().arcs().isEmpty());
    }
}
