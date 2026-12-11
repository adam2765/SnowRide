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
 * Tests de l'analyse de saturation (K-03 et K-06).
 */
class AnalyseSaturationTest {

    private static Domaine domaine;
    private static List<Demande> demandes;

    @BeforeAll
    static void chargerScenario() throws Exception {
        domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine2_vallees.txt"));
        demandes = ChargeurAffluence.charger(
                Path.of("donnees", "affluence_vallees_samedi.txt"), domaine);
    }

    @Test
    @DisplayName("K-03 : charges et statuts des cinq remontées")
    void chargesAttendues() {
        List<IndicateurRemontee> indicateurs = AnalyseSaturation.analyser(domaine, demandes);

        verifier(indicateurs, "TC1 Village", 2400, 1400, 58, Statut.NORMALE);
        verifier(indicateurs, "TS2 Hameau", 1200, 700, 58, Statut.NORMALE);
        verifier(indicateurs, "TS3 Plateau", 1800, 2100, 117, Statut.SATUREE);
        verifier(indicateurs, "TSD4 Pic Nord", 1500, 1200, 80, Statut.NORMALE);
        verifier(indicateurs, "TK5 Pic Sud", 1000, 900, 90, Statut.TENDUE);

        assertTrue(indicateur(indicateurs, "TS3 Plateau").dansCoupeMinimale());
        assertTrue(!indicateur(indicateurs, "TK5 Pic Sud").dansCoupeMinimale());
    }

    @Test
    @DisplayName("K-06 : TS3 fermée, flot nul et 2 100 skieurs/h non servis")
    void remonteeFermee() {
        Domaine ferme = StrategieCapacite.fermer(domaine, remontee("TS3 Plateau"));

        AnalyseSaturation.Resultat resultat = AnalyseSaturation.analyserAvecDetail(ferme, demandes);

        assertEquals(0, FlotMax.calculer(ferme).flotMax());
        assertEquals(4, resultat.demandesNonServies().size());
        assertEquals(2100, resultat.demandesNonServies().stream()
                .mapToInt(Demande::skieursParHeure).sum());
        assertTrue(resultat.indicateurs().stream()
                .allMatch(indicateur -> indicateur.charge() == 0));
    }

    @Test
    @DisplayName("Seuils de statut : 85 % et 100 % inclus dans TENDUE")
    void seuilsDeStatut() {
        assertEquals(Statut.NORMALE, AnalyseSaturation.statut(0.849));
        assertEquals(Statut.TENDUE, AnalyseSaturation.statut(0.85));
        assertEquals(Statut.TENDUE, AnalyseSaturation.statut(1.0));
        assertEquals(Statut.SATUREE, AnalyseSaturation.statut(1.001));
    }

    /**
     * Vérifie la capacité, la charge, le pourcentage et le statut d'une remontée.
     *
     * @param indicateurs indicateurs analysés
     * @param nom         nom de la remontée
     * @param capacite    capacité attendue
     * @param charge      charge attendue
     * @param pourcentage pourcentage de charge attendu, arrondi
     * @param statut      statut attendu
     */
    private static void verifier(List<IndicateurRemontee> indicateurs, String nom, int capacite,
                                 int charge, int pourcentage, Statut statut) {
        IndicateurRemontee indicateur = indicateur(indicateurs, nom);
        assertEquals(capacite, indicateur.remontee().capacite());
        assertEquals(charge, indicateur.charge());
        assertEquals(pourcentage, Math.round(indicateur.taux() * 100));
        assertEquals(statut, indicateur.statut());
    }

    /**
     * Retrouve l'indicateur d'une remontée par son nom.
     *
     * @param indicateurs indicateurs analysés
     * @param nom         nom recherché
     * @return l'indicateur correspondant
     */
    private static IndicateurRemontee indicateur(List<IndicateurRemontee> indicateurs, String nom) {
        return indicateurs.stream()
                .filter(indicateur -> indicateur.remontee().nom().equals(nom))
                .findFirst()
                .orElseThrow();
    }

    /**
     * Retrouve une remontée du domaine par son nom.
     *
     * @param nom nom recherché
     * @return la remontée correspondante
     */
    private static Remontee remontee(String nom) {
        return domaine.remontees().stream()
                .filter(remontee -> remontee.nom().equals(nom))
                .findFirst()
                .orElseThrow();
    }
}
