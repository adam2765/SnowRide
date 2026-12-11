package snowride.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.sun.net.httpserver.HttpServer;
import snowride.donnees.ChargeurDomaine;
import snowride.modele.Critere;
import snowride.modele.Domaine;
import snowride.modele.Niveau;
import snowride.modele.Point;

/**
 * Tests de l'interpréteur LLM avec un serveur HTTP local (aucun appel réseau réel).
 */
class InterpreteurLLMTest {

    private HttpServer serveur;
    private String url;
    private String dernierCorps;

    @BeforeEach
    void demarrerServeur() throws IOException {
        serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        url = "http://127.0.0.1:" + serveur.getAddress().getPort() + "/chat/completions";
    }

    @AfterEach
    void arreterServeur() {
        if (serveur != null) {
            serveur.stop(0);
        }
    }

    @Test
    @DisplayName("Réponse LLM valide : demande interprétée et validée")
    void reponseValide() throws Exception {
        repondre("{\"type\":\"ITINERAIRE\",\"depart\":\"C\",\"arrivee\":\"F\","
                + "\"critere\":\"DUREE\",\"niveauMax\":\"ROUGE\",\"dureeMax\":null,\"retour\":false}");
        Domaine domaine = domaineCol();

        Interpretation interpretation = interpreteur("cle-test").interpreterAvecDetails(
                "du Col au Front de neige", domaine);
        DemandeInterpretee demande = interpretation.demande();

        assertEquals(TypeDemande.ITINERAIRE, demande.type());
        assertEquals("C", demande.depart());
        assertEquals("F", demande.arrivee());
        assertEquals(Critere.DUREE, demande.critere());
        assertEquals(Niveau.ROUGE, demande.niveauMax());
        assertNull(demande.dureeMax());
        assertFalse(demande.retour());
        assertEquals("LLM", interpretation.source());
        assertEquals("modele-test", interpretation.modele());
        assertTrue(interpretation.description().startsWith("interprété par LLM"));
        assertTrue(interpretation.dureeSecondes() >= 0);
    }

    @Test
    @DisplayName("Prompt : DUREE par défaut, DISTANCE seulement sur demande explicite")
    void promptCritere() throws Exception {
        repondre("{\"type\":\"ITINERAIRE\",\"depart\":\"C\",\"arrivee\":\"F\","
                + "\"critere\":\"DUREE\",\"niveauMax\":null,\"dureeMax\":null,\"retour\":false}");

        interpreteur("cle-test").interpreter("du Col au Front de neige", domaineCol());

        assertNotNull(dernierCorps);
        assertTrue(dernierCorps.contains("DUREE par"));
        assertTrue(dernierCorps.contains("DISTANCE seulement"));
        assertTrue(dernierCorps.contains("distance ou de kilom"));
    }

    @Test
    @DisplayName("Point inconnu : critères rejetés avec la raison")
    void pointInconnu() throws Exception {
        repondre("{\"type\":\"ITINERAIRE\",\"depart\":\"Z\",\"arrivee\":\"F\","
                + "\"critere\":\"DUREE\",\"niveauMax\":null,\"dureeMax\":null,\"retour\":false}");

        InterpretationException erreur = assertThrows(InterpretationException.class,
                () -> interpreteur("cle-test").interpreter("demande", domaineCol()));
        assertTrue(erreur.getMessage().startsWith(InterpretationException.MESSAGE_REJET));
        assertTrue(erreur.getMessage().contains("point inconnu : Z"));
    }

    @Test
    @DisplayName("JSON invalide : critères rejetés avec la raison")
    void jsonInvalide() throws Exception {
        repondre("ceci n'est pas du JSON");

        InterpretationException erreur = assertThrows(InterpretationException.class,
                () -> interpreteur("cle-test").interpreter("demande", domaineCol()));
        assertTrue(erreur.getMessage().startsWith(InterpretationException.MESSAGE_REJET));
        assertTrue(erreur.getMessage().contains("JSON invalide"));
    }

    @Test
    @DisplayName("Valeur hors limites : durée nulle refusée avec la raison")
    void valeurHorsLimites() throws Exception {
        repondre("{\"type\":\"PARCOURS\",\"depart\":\"F\",\"arrivee\":null,"
                + "\"critere\":\"DUREE\",\"niveauMax\":null,\"dureeMax\":0,\"retour\":true}");

        InterpretationException erreur = assertThrows(InterpretationException.class,
                () -> interpreteur("cle-test").interpreter("boucle de 0 min", domaineCol()));
        assertTrue(erreur.getMessage().startsWith(InterpretationException.MESSAGE_REJET));
        assertTrue(erreur.getMessage().contains("durée"));
    }

    @Test
    @DisplayName("Niveau invalide : critères rejetés avec la raison")
    void niveauInvalide() throws Exception {
        repondre("{\"type\":\"ITINERAIRE\",\"depart\":\"C\",\"arrivee\":\"F\","
                + "\"critere\":\"DUREE\",\"niveauMax\":\"MARRON\",\"dureeMax\":null,"
                + "\"retour\":false}");

        InterpretationException erreur = assertThrows(InterpretationException.class,
                () -> interpreteur("cle-test").interpreter("demande", domaineCol()));
        assertTrue(erreur.getMessage().startsWith(InterpretationException.MESSAGE_REJET));
        assertTrue(erreur.getMessage().contains("niveau invalide : MARRON"));
    }

    @Test
    @DisplayName("Critère manquant : critères rejetés avec la raison")
    void critereManquant() throws Exception {
        repondre("{\"type\":\"ITINERAIRE\",\"depart\":\"C\",\"arrivee\":\"F\","
                + "\"niveauMax\":null,\"dureeMax\":null,\"retour\":false}");

        InterpretationException erreur = assertThrows(InterpretationException.class,
                () -> interpreteur("cle-test").interpreter("demande", domaineCol()));
        assertTrue(erreur.getMessage().startsWith(InterpretationException.MESSAGE_REJET));
        assertTrue(erreur.getMessage().contains("critère manquant"));
    }

    @Test
    @DisplayName("Clé absente : service indisponible")
    void cleAbsente() throws Exception {
        InterpretationException erreur = assertThrows(InterpretationException.class,
                () -> interpreteur(null).interpreter("demande", domaineCol()));
        assertEquals(InterpretationException.MESSAGE_INDISPONIBLE, erreur.getMessage());
    }

    @Test
    @DisplayName("API injoignable : service indisponible")
    void apiInjoignable() throws Exception {
        InterpreteurLLM interpreteur = new InterpreteurLLM("cle-test",
                "http://127.0.0.1:1/chat/completions", "modele-test");

        InterpretationException erreur = assertThrows(InterpretationException.class,
                () -> interpreteur.interpreter("demande", domaineCol()));
        assertEquals(InterpretationException.MESSAGE_INDISPONIBLE, erreur.getMessage());
    }

    /**
     * Crée un interpréteur dirigé vers le serveur local.
     *
     * @param cle clé d'API
     * @return l'interpréteur
     */
    private InterpreteurLLM interpreteur(String cle) {
        return new InterpreteurLLM(cle, url, "modele-test");
    }

    /**
     * Configure le serveur pour renvoyer un contenu donné.
     *
     * @param contenu contenu du message assistant
     */
    private void repondre(String contenu) {
        String enveloppe = "{\"choices\":[{\"message\":{\"content\":"
                + JsonPlat.chaine(contenu) + "}}]}";
        serveur.createContext("/chat/completions", echange -> {
            dernierCorps = new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] corps = enveloppe.getBytes(StandardCharsets.UTF_8);
            echange.getResponseHeaders().add("Content-Type", "application/json");
            echange.sendResponseHeaders(200, corps.length);
            try (OutputStream sortie = echange.getResponseBody()) {
                sortie.write(corps);
            }
        });
        serveur.start();
    }

    /**
     * Charge le domaine du Col.
     *
     * @return le domaine
     * @throws Exception en cas d'erreur de lecture
     */
    private Domaine domaineCol() throws Exception {
        return ChargeurDomaine.charger(Path.of("donnees", "domaine1_col.txt"));
    }
}
