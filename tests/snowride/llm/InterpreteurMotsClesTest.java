package snowride.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.algorithmes.IndicateurRemontee;
import snowride.algorithmes.ParcoursGlisse;
import snowride.controleur.ControleurUsager;
import snowride.controleur.Vue;
import snowride.donnees.ChargeurDomaine;
import snowride.modele.Domaine;
import snowride.modele.Itineraire;
import snowride.modele.Niveau;
import snowride.modele.Point;
import snowride.modele.TronconPiste;

/**
 * Tests du repli local par mots-clés.
 */
class InterpreteurMotsClesTest {

    @Test
    @DisplayName("« du Col au Front de neige, pas de noire » : Col vers Front, niveau ROUGE, 8 min")
    void phraseColFrontSansNoire() throws Exception {
        Domaine domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));
        InterpreteurMotsCles interpreteur = new InterpreteurMotsCles();

        Interpretation interpretation = interpreteur.interpreterAvecDetails(
                "du Col au Front de neige, pas de noire", domaine);
        DemandeInterpretee demande = interpretation.demande();

        assertEquals(TypeDemande.ITINERAIRE, demande.type());
        assertEquals("C", demande.depart());
        assertEquals("F", demande.arrivee());
        assertEquals(Niveau.ROUGE, demande.niveauMax());
        assertNull(demande.dureeMax());
        assertTrue(interpretation.description().contains("mots-clés (repli)"));

        VueFactice vue = new VueFactice();
        ControleurUsager controleur = new ControleurUsager(domaine, vue, interpreteur);
        controleur.rechercherParDemande("du Col au Front de neige, pas de noire");

        assertNotNull(vue.itineraire);
        assertEquals(8, vue.itineraire.cout());
        assertEquals("Rouge du Col",
                ((TronconPiste) vue.itineraire.arcs().get(0)).piste().nom());
    }

    @Test
    @DisplayName("« boucle de 30 min depuis le Front de neige » : parcours avec retour")
    void boucleTrenteMinutes() throws Exception {
        Domaine domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));

        DemandeInterpretee demande = new InterpreteurMotsCles().interpreter(
                "boucle de 30 min depuis le Front de neige", domaine);

        assertEquals(TypeDemande.PARCOURS, demande.type());
        assertEquals("F", demande.depart());
        assertNull(demande.arrivee());
        assertEquals(30, demande.dureeMax());
        assertEquals(true, demande.retour());
    }

    @Test
    @DisplayName("« débutant » donne un niveau maximal BLEU")
    void debutantDonneBleu() throws Exception {
        Domaine domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));

        DemandeInterpretee demande = new InterpreteurMotsCles().interpreter(
                "du Col au Front de neige, débutant", domaine);

        assertEquals(Niveau.BLEU, demande.niveauMax());
    }

    @Test
    @DisplayName("Rejet mots-clés : raison précise quand l'arrivée manque")
    void rejetAvecRaison() throws Exception {
        Domaine domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));

        InterpretationException erreur = assertThrows(InterpretationException.class,
                () -> new InterpreteurMotsCles().interpreter("du Col", domaine));

        assertTrue(erreur.getMessage().startsWith(InterpretationException.MESSAGE_REJET));
        assertTrue(erreur.getMessage().contains("arrivée manquante"));
    }

    /**
     * Vue factice minimale pour vérifier le contrôleur.
     */
    private static final class VueFactice implements Vue {

        private Itineraire itineraire;
        private final List<String> erreurs = new ArrayList<>();

        @Override
        public void afficherItineraire(Itineraire itineraire) {
            this.itineraire = itineraire;
        }

        @Override
        public void afficherItineraire(ParcoursGlisse.Resultat resultat) {
        }

        @Override
        public void afficherConsequences(List<Point> pointsInaccessibles) {
        }

        @Override
        public void afficherIndicateurs(List<IndicateurRemontee> indicateurs) {
        }

        @Override
        public void afficherErreur(String message) {
            erreurs.add(message);
        }
    }
}
