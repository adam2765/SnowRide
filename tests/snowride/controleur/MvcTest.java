package snowride.controleur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.algorithmes.IndicateurRemontee;
import snowride.algorithmes.ParcoursGlisse;
import snowride.algorithmes.Statut;
import snowride.donnees.ChargeurDomaine;
import snowride.modele.Critere;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;
import snowride.modele.Point;
import snowride.modele.TronconPiste;

/**
 * Tests de l'architecture MVC : contrôleurs et interface de vue.
 */
class MvcTest {

    @Test
    @DisplayName("I-01 : Col vers Front de neige par le contrôleur, 2 étapes et 7 minutes")
    void i01ItineraireParControleur() throws Exception {
        Domaine domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));
        VueFactice vue = new VueFactice();
        ControleurUsager controleur = new ControleurUsager(domaine, vue);

        controleur.rechercherItineraire(domaine.indexPoint("C"), domaine.indexPoint("F"),
                Critere.DUREE, null);

        assertNotNull(vue.itineraire);
        assertEquals(2, vue.itineraire.arcs().size());
        assertEquals(7, vue.itineraire.cout());
        assertEquals(2, vue.itineraire.arcs().stream()
                .filter(arc -> arc instanceof TronconPiste).count());
    }

    @Test
    @DisplayName("M-02 : Noire fermée, Col vers Front passe par la Rouge sans rechargement")
    void m02FermeturePisteSansRechargement() throws Exception {
        Domaine domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));
        ControleurGestionnaire gestionnaire = new ControleurGestionnaire(domaine, new VueFactice());

        assertTrue(gestionnaire.fermerPiste("Noire du Col"));

        VueFactice vue = new VueFactice();
        ControleurUsager usager = new ControleurUsager(domaine, vue);
        usager.rechercherItineraire(domaine.indexPoint("C"), domaine.indexPoint("F"),
                Critere.DUREE, null);

        assertNotNull(vue.itineraire);
        assertEquals(8, vue.itineraire.cout());
        TronconPiste premier = (TronconPiste) vue.itineraire.arcs().get(0);
        assertEquals("Rouge du Col", premier.piste().nom());
    }

    @Test
    @DisplayName("F-02 : le gestionnaire transmet le tableau K-03 à la vue")
    void f02IndicateursTransmisParGestionnaire() throws Exception {
        Domaine domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine2_vallees.txt"));
        VueFactice vue = new VueFactice();
        ControleurGestionnaire gestionnaire = new ControleurGestionnaire(domaine, vue);

        List<IndicateurRemontee> indicateurs = gestionnaire.analyserSaturation(
                Path.of("donnees", "affluence_vallees_samedi.txt"));

        assertEquals(5, indicateurs.size());
        assertSame(indicateurs, vue.indicateurs);
        verifier(vue.indicateurs, "TC1 Village", 1400, 58, Statut.NORMALE);
        verifier(vue.indicateurs, "TS2 Hameau", 700, 58, Statut.NORMALE);
        verifier(vue.indicateurs, "TS3 Plateau", 2100, 117, Statut.SATUREE);
        verifier(vue.indicateurs, "TSD4 Pic Nord", 1200, 80, Statut.NORMALE);
        verifier(vue.indicateurs, "TK5 Pic Sud", 900, 90, Statut.TENDUE);

        boolean analyseExposee = Arrays.stream(ControleurUsager.class.getMethods())
                .anyMatch(methode -> methode.getName().toLowerCase(Locale.ROOT).contains("analyse"));
        assertFalse(analyseExposee);
    }

    /**
     * Vérifie la charge, le taux et le statut d'une remontée.
     *
     * @param indicateurs indicateurs reçus
     * @param nom         nom de la remontée
     * @param charge      charge attendue
     * @param pourcentage pourcentage arrondi attendu
     * @param statut      statut attendu
     */
    private static void verifier(List<IndicateurRemontee> indicateurs, String nom, int charge,
                                 int pourcentage, Statut statut) {
        IndicateurRemontee indicateur = indicateurs.stream()
                .filter(candidat -> candidat.remontee().nom().equals(nom))
                .findFirst()
                .orElseThrow();
        assertEquals(charge, indicateur.charge());
        assertEquals(pourcentage, Math.round(indicateur.taux() * 100));
        assertEquals(statut, indicateur.statut());
    }

    /**
     * Vue factice qui mémorise ce que les contrôleurs lui transmettent.
     */
    private static final class VueFactice implements Vue {

        private Itineraire itineraire;
        private ParcoursGlisse.Resultat parcours;
        private List<IndicateurRemontee> indicateurs;
        private List<Point> consequences;
        private final List<String> erreurs = new ArrayList<>();

        @Override
        public void afficherItineraire(Itineraire itineraire) {
            this.itineraire = itineraire;
        }

        @Override
        public void afficherItineraire(ParcoursGlisse.Resultat resultat) {
            this.parcours = resultat;
        }

        @Override
        public void afficherConsequences(List<Point> pointsInaccessibles) {
            this.consequences = pointsInaccessibles;
        }

        @Override
        public void afficherIndicateurs(List<IndicateurRemontee> indicateurs) {
            this.indicateurs = indicateurs;
        }

        @Override
        public void afficherErreur(String message) {
            erreurs.add(message);
        }
    }
}
