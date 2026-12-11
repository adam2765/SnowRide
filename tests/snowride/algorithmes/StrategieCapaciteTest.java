package snowride.algorithmes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import snowride.donnees.ChargeurAffluence;
import snowride.donnees.ChargeurDomaine;
import snowride.modele.Demande;
import snowride.modele.Domaine;
import snowride.modele.Remontee;

/**
 * Tests des stratégies de capacité (K-04 et K-05).
 */
class StrategieCapaciteTest {

    private static Domaine domaine;
    private static List<Demande> demandes;

    @BeforeAll
    static void chargerScenario() throws Exception {
        domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine2_vallees.txt"));
        demandes = ChargeurAffluence.charger(
                Path.of("donnees", "affluence_vallees_samedi.txt"), domaine);
    }

    @Test
    @DisplayName("K-04 : TS2 fermée, le flot maximum reste 1800")
    void ts2Fermee() {
        Domaine sansTs2 = StrategieCapacite.fermer(domaine, remontee(domaine, "TS2 Hameau"));

        assertEquals(1800, FlotMax.calculer(sansTs2).flotMax());
    }

    @Test
    @DisplayName("K-05 : comparaison des stratégies sur TS3 et TK5")
    void comparaisonStrategies() {
        Remontee ts3 = remontee(domaine, "TS3 Plateau");

        StrategieCapacite.Bilan aucune = StrategieCapacite.evaluer("Aucune", domaine, demandes);
        assertEquals(1800, aucune.flotMax());
        assertTrue(aucune.goulot().contains("TS3"));
        assertEquals(1, aucune.remonteesSaturees());

        Domaine a2400 = StrategieCapacite.porterCapacite(domaine, ts3, 2400);
        StrategieCapacite.Bilan bilan2400 = StrategieCapacite.evaluer("TS3 a 2400", a2400, demandes);
        assertEquals(2400, bilan2400.flotMax());
        assertTrue(bilan2400.goulot().contains("TS3"));
        assertEquals(0, bilan2400.remonteesSaturees());

        Domaine doubleDomaine = StrategieCapacite.doubler(domaine, ts3);
        StrategieCapacite.Bilan doubleBilan = StrategieCapacite.evaluer("Double TS3", doubleDomaine,
                demandes);
        assertEquals(2500, doubleBilan.flotMax());
        assertTrue(doubleBilan.goulot().contains("TSD4"));
        assertTrue(doubleBilan.goulot().contains("TK5"));
        assertEquals(0, doubleBilan.remonteesSaturees());

        Domaine remplace = StrategieCapacite.remplacer(domaine, ts3, 2400, 5);
        StrategieCapacite.Bilan remplaceBilan = StrategieCapacite.evaluer("TS3 remplacee", remplace,
                demandes);
        assertEquals(2400, remplaceBilan.flotMax());
        assertTrue(remplaceBilan.goulot().contains("TS3"));
        assertEquals(0, remplaceBilan.remonteesSaturees());

        Domaine doublePuis = StrategieCapacite.doubler(domaine, ts3);
        Remontee tk5 = remontee(doublePuis, "TK5 Pic Sud");
        Domaine finalDomaine = StrategieCapacite.porterCapacite(doublePuis, tk5, 1500);
        StrategieCapacite.Bilan finalBilan = StrategieCapacite.evaluer("Double TS3 et TK5 a 1500",
                finalDomaine, demandes);
        assertEquals(3000, finalBilan.flotMax());
        assertTrue(finalBilan.goulot().contains("TSD4"));
        assertTrue(finalBilan.goulot().contains("TK5"));
        assertEquals(0, finalBilan.remonteesSaturees());
    }

    @Test
    @DisplayName("Le comparateur évalue le domaine de référence et chaque doublement")
    void comparateur() {
        List<StrategieCapacite.Bilan> bilans = StrategieCapacite.comparer(domaine, demandes);

        assertEquals(1 + domaine.remontees().size(), bilans.size());
        assertEquals("Aucune", bilans.get(0).strategie());
        assertEquals(1800, bilans.get(0).flotMax());

        StrategieCapacite.Bilan doubleTs3 = bilans.stream()
                .filter(bilan -> bilan.strategie().equals("Doubler TS3 Plateau"))
                .findFirst()
                .orElseThrow();
        assertEquals(2500, doubleTs3.flotMax());
    }

    @Test
    @DisplayName("Les stratégies ne modifient jamais le domaine d'origine")
    void domaineOrigineIntact() {
        Remontee ts3 = remontee(domaine, "TS3 Plateau");
        Remontee tk5 = remontee(domaine, "TK5 Pic Sud");
        int nombreArcs = domaine.tousLesArcs().size();

        StrategieCapacite.doubler(domaine, ts3);
        StrategieCapacite.porterCapacite(domaine, tk5, 1500);
        StrategieCapacite.remplacer(domaine, ts3, 2400, 5);
        StrategieCapacite.fermer(domaine, remontee(domaine, "TS2 Hameau"));

        assertEquals(nombreArcs, domaine.tousLesArcs().size());
        assertEquals(1800, ts3.capacite());
        assertEquals(1000, tk5.capacite());
        assertTrue(remontee(domaine, "TS2 Hameau").estOuverte());
    }

    /**
     * Retrouve une remontée d'un domaine par son nom.
     *
     * @param domaine domaine concerné
     * @param nom     nom recherché
     * @return la remontée correspondante
     */
    private static Remontee remontee(Domaine domaine, String nom) {
        return domaine.remontees().stream()
                .filter(remontee -> remontee.nom().equals(nom))
                .findFirst()
                .orElseThrow();
    }
}
