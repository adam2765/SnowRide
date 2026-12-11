package snowride.algorithmes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import snowride.donnees.ChargeurDomaine;
import snowride.modele.Arc;
import snowride.modele.Domaine;
import snowride.modele.Niveau;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Remontee;
import snowride.modele.TronconPiste;
import snowride.modele.TypeRemontee;

/**
 * Tests de la recherche de parcours de glisse.
 */
class ParcoursGlisseTest {

    private static Domaine col;

    @BeforeAll
    static void chargerDomaine() throws Exception {
        col = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));
    }

    @Test
    @DisplayName("Le retour au départ est respecté et la durée maximale aussi")
    void retourAuDepartRespecte() {
        ParcoursGlisse.Resultat resultat = ParcoursGlisse.chercher(col, 0, 20, true);

        assertTrue(resultat.duree() <= 20);
        assertTrue(!resultat.arcs().isEmpty());
        assertEquals(0, resultat.arcs().get(0).origine());
        assertEquals(0, resultat.arcs().get(resultat.arcs().size() - 1).destination());
        assertEquals(compterDescentes(resultat.arcs()), resultat.descentes());
    }

    @Test
    @DisplayName("Chaque arc est emprunté au plus deux fois")
    void arcUtiliseAuPlusDeuxFois() {
        ParcoursGlisse.Resultat resultat = ParcoursGlisse.chercher(col, 0, 120, true);

        Map<Arc, Integer> passages = new HashMap<>();
        for (Arc arc : resultat.arcs()) {
            passages.merge(arc, 1, Integer::sum);
        }
        assertTrue(passages.values().stream().allMatch(nombre -> nombre <= 2));
        assertTrue(resultat.duree() <= 120);
    }

    @Test
    @DisplayName("Un seul tronçon impose au plus deux descentes")
    void deuxDescentesAvecUnSeulTroncon() {
        Domaine domaine = domaineMinimal();

        ParcoursGlisse.Resultat resultat = ParcoursGlisse.chercher(domaine, 0, 100, true);

        assertEquals(2, resultat.descentes());
        assertEquals(14, resultat.duree());
        assertEquals(4, resultat.arcs().size());
    }

    @Test
    @DisplayName("Sans retour imposé, le parcours peut s'arrêter en bas")
    void sansRetour() {
        Domaine domaine = domaineMinimal();

        ParcoursGlisse.Resultat resultat = ParcoursGlisse.chercher(domaine, 1, 10, false);

        assertEquals(2, resultat.descentes());
        assertEquals(9, resultat.duree());
        assertEquals(0, resultat.arcs().get(resultat.arcs().size() - 1).destination());
    }

    /**
     * Construit un domaine minimal : une remontée A vers B de 5 minutes et une piste B vers A
     * de 2 minutes.
     *
     * @return le domaine construit
     */
    private static Domaine domaineMinimal() {
        Domaine domaine = new Domaine("Minimal", 2);
        domaine.ajouterPoint(new Point(0, "A", "Bas", 1000, true, true));
        domaine.ajouterPoint(new Point(1, "B", "Haut", 1200, false, false));

        Remontee remontee = new Remontee("Remontee", TypeRemontee.TELESKI, 0, 1, 5, 500, 1000, true);
        Piste piste = new Piste("Piste", Niveau.BLEU, true);
        TronconPiste troncon = new TronconPiste(piste, 1, 0, 2, 300);
        piste.ajouterTroncon(troncon);

        domaine.ajouterArc(remontee);
        domaine.ajouterArc(troncon);
        domaine.ajouterPiste(piste);
        domaine.ajouterRemontee(remontee);
        return domaine;
    }

    /**
     * Compte les descentes d'un parcours selon la règle métier.
     *
     * @param arcs arcs du parcours
     * @return le nombre de descentes
     */
    private static int compterDescentes(List<Arc> arcs) {
        int descentes = 0;
        boolean precedentTroncon = false;
        for (Arc arc : arcs) {
            boolean troncon = arc instanceof TronconPiste;
            if (troncon && !precedentTroncon) {
                descentes++;
            }
            precedentTroncon = troncon;
        }
        return descentes;
    }
}
