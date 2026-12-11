package snowride.donnees;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import snowride.modele.Demande;
import snowride.modele.Domaine;

/**
 * Tests du chargement des scénarios d'affluence.
 */
class ChargeurAffluenceTest {

    private static Domaine domaine;

    @BeforeAll
    static void chargerDomaine() throws Exception {
        domaine = ChargeurDomaine.charger(Path.of("donnees", "domaine2_vallees.txt"));
    }

    @Test
    @DisplayName("Le scénario du samedi contient quatre demandes pour 2 100 skieurs/h")
    void chargeQuatreDemandes() throws Exception {
        List<Demande> demandes = ChargeurAffluence.charger(
                Path.of("donnees", "affluence_vallees_samedi.txt"), domaine);

        assertEquals(4, demandes.size());
        assertEquals(new Demande(0, 4, 800), demandes.get(0));
        assertEquals(new Demande(0, 5, 600), demandes.get(1));
        assertEquals(new Demande(1, 4, 400), demandes.get(2));
        assertEquals(new Demande(1, 5, 300), demandes.get(3));
        assertEquals(2100, demandes.stream().mapToInt(Demande::skieursParHeure).sum());
    }

    @Test
    @DisplayName("Un point inconnu est signalé avec son numéro de ligne")
    void pointInconnu(@TempDir Path dossier) throws Exception {
        FormatDomaineException erreur = erreur(dossier, "AFFLUENCE;Test\nDEMANDE;V;Z;100\n");

        assertEquals(2, erreur.getLigne());
        assertTrue(erreur.getMessage().contains("point inconnu"));
    }

    @Test
    @DisplayName("Un nombre de skieurs nul ou négatif est refusé")
    void nombreInvalide(@TempDir Path dossier) throws Exception {
        FormatDomaineException erreur = erreur(dossier, "AFFLUENCE;Test\nDEMANDE;V;C;0\n");

        assertEquals(2, erreur.getLigne());
        assertTrue(erreur.getMessage().contains("skieurs"));
    }

    @Test
    @DisplayName("Un mot-clé inconnu est refusé")
    void motCleInconnu(@TempDir Path dossier) throws Exception {
        FormatDomaineException erreur = erreur(dossier, "AFFLUENCE;Test\nBIDULE;x\n");

        assertEquals(2, erreur.getLigne());
        assertTrue(erreur.getMessage().contains("mot-cle inconnu"));
    }

    @Test
    @DisplayName("Un nombre de champs incorrect est refusé")
    void champsIncorrects(@TempDir Path dossier) throws Exception {
        FormatDomaineException erreur = erreur(dossier, "AFFLUENCE;Test\nDEMANDE;V;C\n");

        assertEquals(2, erreur.getLigne());
        assertTrue(erreur.getMessage().contains("nombre de champs"));
    }

    /**
     * Écrit un scénario temporaire puis vérifie qu'il est refusé.
     *
     * @param dossier dossier temporaire fourni par JUnit
     * @param contenu contenu du fichier
     * @return l'exception levée
     * @throws Exception si l'écriture ou le chargement échoue
     */
    private static FormatDomaineException erreur(Path dossier, String contenu) throws Exception {
        Path fichier = dossier.resolve("scenario.txt");
        Files.writeString(fichier, contenu, StandardCharsets.UTF_8);
        return assertThrows(FormatDomaineException.class,
                () -> ChargeurAffluence.charger(fichier, domaine));
    }
}
