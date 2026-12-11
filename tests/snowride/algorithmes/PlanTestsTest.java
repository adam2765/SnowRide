package snowride.algorithmes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import snowride.donnees.ChargeurDomaine;
import snowride.modele.Arc;
import snowride.modele.Critere;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;
import snowride.modele.Niveau;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.TronconPiste;

/**
 * Tests du plan du livrable 4 qui n'avaient pas encore de test automatisé :
 * familles U, C-01, A-02, M-01, L et F-01.
 */
class PlanTestsTest {

    private Domaine col;
    private int colIdx;
    private int frontIdx;

    @BeforeEach
    void charger() throws Exception {
        col = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));
        colIdx = col.indexPoint("C");
        frontIdx = col.indexPoint("F");
    }

    private Piste piste(String nom) {
        return col.pistes().stream().filter(p -> p.nom().equals(nom)).findFirst().orElseThrow();
    }

    private Optional<Itineraire> plusRapide(int depart, int arrivee, FiltreArcs filtre) {
        return PlusCourtChemin.chercher(col, depart, arrivee, Critere.DUREE, filtre);
    }

    /** Une descente est une suite continue de tronçons de piste. */
    private static int descentes(List<Arc> arcs) {
        int n = 0;
        boolean enDescente = false;
        for (Arc arc : arcs) {
            boolean troncon = arc instanceof TronconPiste;
            if (troncon && !enDescente) {
                n++;
            }
            enDescente = troncon;
        }
        return n;
    }

    @Test
    @DisplayName("U-01 : un tronçon suit l'état de sa piste")
    void tronconSuitSaPiste() {
        Piste bleue = piste("Bleue du Plateau");
        assertEquals(2, bleue.troncons().size());
        assertTrue(bleue.troncons().stream().allMatch(Arc::estPraticable));

        bleue.setOuverte(false);

        assertTrue(bleue.troncons().stream().noneMatch(Arc::estPraticable));
    }

    @Test
    @DisplayName("U-02 : le graphe garde les pistes parallèles (Rouge et Noire du Col vers la Jonction)")
    void pistesParalleles() {
        List<Arc> versJonction = col.successeurs(colIdx).stream()
                .filter(arc -> arc.destination() == col.indexPoint("J"))
                .toList();

        assertEquals(2, versJonction.size());
        List<String> noms = versJonction.stream()
                .map(arc -> ((TronconPiste) arc).piste().nom()).sorted().toList();
        assertEquals(List.of("Noire du Col", "Rouge du Col"), noms);
    }

    @Test
    @DisplayName("C-01 : le domaine du Col a 5 points, 8 arcs, 4 pistes et aucun avertissement")
    void chargementCorrect() {
        assertEquals(5, col.nbPoints());
        assertEquals(8, col.tousLesArcs().size());
        assertEquals(4, col.pistes().size());
        assertTrue(col.avertissements().isEmpty());
    }

    @Test
    @DisplayName("A-02 : Téléski du Col fermé, le Col devient inaccessible")
    void fermetureRendColInaccessible() {
        assertTrue(Accessibilite.pointsInaccessibles(col, Arc::estPraticable).isEmpty());

        col.remontees().stream().filter(r -> r.nom().equals("Teleski du Col")).findFirst()
                .orElseThrow().setOuverte(false);

        List<Point> inaccessibles = Accessibilite.pointsInaccessibles(col, Arc::estPraticable);
        assertEquals(1, inaccessibles.size());
        assertEquals("C", inaccessibles.get(0).id());
    }

    @Test
    @DisplayName("M-01 : fermer puis rouvrir la Noire change puis rétablit l'itinéraire (8 min puis 7 min)")
    void fermerPuisRouvrir() {
        Piste noire = piste("Noire du Col");

        noire.setOuverte(false);
        Itineraire ferme = plusRapide(colIdx, frontIdx, Arc::estPraticable).orElseThrow();
        assertEquals(8, ferme.cout());
        assertEquals("Rouge du Col", ((TronconPiste) ferme.arcs().get(0)).piste().nom());

        noire.setOuverte(true);
        Itineraire rouvert = plusRapide(colIdx, frontIdx, Arc::estPraticable).orElseThrow();
        assertEquals(7, rouvert.cout());
        assertEquals("Noire du Col", ((TronconPiste) rouvert.arcs().get(0)).piste().nom());
    }

    @Test
    @DisplayName("L-01 : niveau maximal BLEU, aucun itinéraire, mais il en existe un sans critère")
    void aucunItineraireAvecCriteres() {
        FiltreArcs maxBleu = arc -> arc.estPraticable()
                && (!(arc instanceof TronconPiste t)
                        || t.piste().niveau() == Niveau.VERT || t.piste().niveau() == Niveau.BLEU);

        assertTrue(plusRapide(colIdx, frontIdx, maxBleu).isEmpty());
        assertTrue(plusRapide(colIdx, frontIdx, Arc::estPraticable).isPresent());
    }

    @Test
    @DisplayName("L-02 : Domaine des Limites, la Tête est inaccessible depuis la Station")
    void aucunItineraireDuTout() throws Exception {
        Domaine limites = ChargeurDomaine.charger(Path.of("donnees", "domaine3_limites.txt"));

        Optional<Itineraire> resultat = PlusCourtChemin.chercher(limites,
                limites.indexPoint("S"), limites.indexPoint("T"), Critere.DUREE,
                Arc::estPraticable);

        assertTrue(resultat.isEmpty());
        assertTrue(Accessibilite.pointsInaccessibles(limites, Arc::estPraticable).stream()
                .anyMatch(p -> p.id().equals("T")));
    }

    @Test
    @DisplayName("L-03 : en 10 min aucune boucle n'existe, la plus courte dure 15 min")
    void dureeTropCourtePourUneBoucle() {
        ParcoursGlisse.Resultat dix = ParcoursGlisse.chercher(col, frontIdx, 10, true);
        assertTrue(dix.arcs().isEmpty());

        ParcoursGlisse.Resultat quinze = ParcoursGlisse.chercher(col, frontIdx, 15, true);
        assertFalse(quinze.arcs().isEmpty());
        assertEquals(15, quinze.duree());

        ParcoursGlisse.Resultat quatorze = ParcoursGlisse.chercher(col, frontIdx, 14, true);
        assertTrue(quatorze.arcs().isEmpty());
    }

    @Test
    @DisplayName("F-01 : du Refuge au Col, 4 étapes, 19 min, 1 descente")
    void itineraireRefugeVersCol() {
        Itineraire itineraire = plusRapide(col.indexPoint("R"), colIdx, Arc::estPraticable)
                .orElseThrow();

        assertEquals(4, itineraire.arcs().size());
        assertEquals(19, itineraire.cout());
        assertEquals(1, descentes(itineraire.arcs()));
    }
}
