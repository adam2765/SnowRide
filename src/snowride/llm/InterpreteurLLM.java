package snowride.llm;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import snowride.modele.Critere;
import snowride.modele.Domaine;
import snowride.modele.Niveau;
import snowride.modele.Point;

/**
 * Interprète une demande libre à l'aide d'une API de chat compatible OpenAI.
 *
 * <p>Configuration par variables d'environnement : {@code SNOWRIDE_API_KEY} (obligatoire),
 * {@code SNOWRIDE_API_URL} (défaut {@value #URL_DEFAUT}) et {@code SNOWRIDE_MODEL} (défaut
 * {@value #MODELE_DEFAUT}). La clé n'est jamais journalisée ni écrite dans le dépôt.</p>
 *
 * <p>Tout fournisseur compatible OpenAI (OpenRouter, DeepSeek, Google, OpenAI) fonctionne en
 * changeant ces deux variables.</p>
 */
public final class InterpreteurLLM implements InterpreteurRequete {

    /** URL par défaut de l'API. */
    public static final String URL_DEFAUT = "https://openrouter.ai/api/v1/chat/completions";

    /** Modèle par défaut. */
    public static final String MODELE_DEFAUT = "anthropic/claude-haiku-5.5";

    private final String cle;
    private final String url;
    private final String modele;
    private final HttpClient client;

    /**
     * Crée un interpréteur configuré par l'environnement.
     */
    public InterpreteurLLM() {
        this(System.getenv("SNOWRIDE_API_KEY"),
                System.getenv("SNOWRIDE_API_URL"),
                System.getenv("SNOWRIDE_MODEL"));
    }

    /**
     * Crée un interpréteur avec des paramètres explicites (tests et usage avancé).
     *
     * @param cle    clé d'API, ou {@code null}
     * @param url    URL de l'API, ou {@code null} pour la valeur par défaut
     * @param modele modèle, ou {@code null} pour la valeur par défaut
     */
    InterpreteurLLM(String cle, String url, String modele) {
        this.cle = cle;
        this.url = url == null || url.isBlank() ? URL_DEFAUT : url;
        this.modele = modele == null || modele.isBlank() ? MODELE_DEFAUT : modele;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * Traduit une demande libre en critères.
     *
     * @param texte   demande de l'usager
     * @param domaine domaine utilisé pour vérifier les points
     * @return la demande validée
     * @throws InterpretationException si la demande ou le service est invalide
     */
    @Override
    public DemandeInterpretee interpreter(String texte, Domaine domaine)
            throws InterpretationException {
        if (texte == null || texte.isBlank()) {
            throw new InterpretationException(InterpretationException.MESSAGE_REJET);
        }
        if (cle == null || cle.isBlank()) {
            throw new InterpretationException(InterpretationException.MESSAGE_INDISPONIBLE);
        }

        String contenu;
        try {
            contenu = extraireContenu(envoyer(texte, domaine));
        } catch (IOException e) {
            throw new InterpretationException(InterpretationException.MESSAGE_INDISPONIBLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InterpretationException(InterpretationException.MESSAGE_INDISPONIBLE);
        } catch (IllegalArgumentException e) {
            throw InterpretationException.rejet("réponse sans contenu");
        }

        Map<String, Object> objet;
        try {
            objet = JsonPlat.parserObjet(contenu);
        } catch (IllegalArgumentException e) {
            throw InterpretationException.rejet("JSON invalide");
        }

        DemandeInterpretee demande;
        try {
            demande = convertir(objet);
        } catch (IllegalArgumentException e) {
            throw InterpretationException.rejet("champ invalide");
        }
        demande.valider(domaine);
        return demande;
    }

    /**
     * Indique que l'interprétation vient du LLM.
     *
     * @return « LLM »
     */
    @Override
    public String source() {
        return "LLM";
    }

    /**
     * Retourne le modèle utilisé.
     *
     * @return le nom du modèle
     */
    @Override
    public String modele() {
        return modele;
    }

    /**
     * Envoie la requête à l'API et retourne le corps de la réponse.
     *
     * @param texte   demande de l'usager
     * @param domaine domaine fournissant les points
     * @return le corps JSON de la réponse
     * @throws IOException          en cas de réseau ou de statut HTTP incorrect
     * @throws InterruptedException si l'appel est interrompu
     */
    private String envoyer(String texte, Domaine domaine)
            throws IOException, InterruptedException {
        String prompt = promptSysteme(domaine);
        String corps = "{\"model\":" + JsonPlat.chaine(modele)
                + ",\"messages\":[{\"role\":\"system\",\"content\":" + JsonPlat.chaine(prompt)
                + "},{\"role\":\"user\",\"content\":" + JsonPlat.chaine(texte)
                + "}],\"temperature\":0}";

        HttpRequest requete = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + cle)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corps, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> reponse = client.send(requete,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (reponse.statusCode() < 200 || reponse.statusCode() >= 300) {
            throw new IOException("statut HTTP " + reponse.statusCode());
        }
        return reponse.body();
    }

    /**
     * Extrait le contenu du message de la réponse de chat.
     *
     * @param corps corps JSON de la réponse
     * @return le contenu texte du message
     */
    private String extraireContenu(String corps) {
        return JsonPlat.extraireChaine(corps, "content");
    }

    /**
     * Construit le prompt système avec les points du domaine.
     *
     * @param domaine domaine fournissant les points
     * @return le prompt système
     */
    private String promptSysteme(Domaine domaine) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Tu traduis une demande de skieur en critères, sans calculer d'itinéraire.\n");
        prompt.append("Points du domaine (id;nom) :\n");
        for (Point point : domaine.points()) {
            prompt.append(point.id()).append(';').append(point.nom()).append('\n');
        }
        prompt.append("Réponds uniquement par un objet JSON plat, sans texte autour, avec les clés :\n");
        prompt.append("type (ITINERAIRE ou PARCOURS), depart (id), arrivee (id ou null), ");
        prompt.append("critere (DUREE ou DISTANCE), niveauMax (VERT, BLEU, ROUGE, NOIR ou null), ");
        prompt.append("dureeMax (entier ou null), retour (true ou false).\n");
        prompt.append("Le critère est DUREE par défaut ; choisis DISTANCE seulement si la demande ");
        prompt.append("parle explicitement de distance ou de kilomètres.\n");
        prompt.append("Déduis le niveau : « débutant » → BLEU, « pas de noire » → ROUGE. ");
        prompt.append("N'invente aucun point : si un lieu demandé n'est pas exactement dans la liste, ");
        prompt.append("mets son texte tel quel dans arrivee ou depart, sans le remplacer par un point proche. ");
        prompt.append("Pour un parcours, arrivee vaut null et dureeMax est positive. ");
        prompt.append("Pour un itinéraire, arrivee est un id et dureeMax vaut null.");
        return prompt.toString();
    }

    /**
     * Convertit l'objet JSON plat en demande.
     *
     * @param objet champs JSON
     * @return la demande
     * @throws InterpretationException si un champ est invalide
     */
    private DemandeInterpretee convertir(Map<String, Object> objet)
            throws InterpretationException {
        Object typeValeur = objet.get("type");
        if (!(typeValeur instanceof String typeTexte) || typeTexte.isBlank()) {
            throw InterpretationException.rejet("type manquant ou invalide");
        }
        TypeDemande type;
        try {
            type = TypeDemande.valueOf(typeTexte.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw InterpretationException.rejet("type invalide : " + typeTexte);
        }

        Object departValeur = objet.get("depart");
        if (!(departValeur instanceof String depart) || depart.isBlank()) {
            throw InterpretationException.rejet("départ manquant");
        }
        String arrivee = arrivee(objet.get("arrivee"));

        Object critereValeur = objet.get("critere");
        if (!(critereValeur instanceof String critereTexte) || critereTexte.isBlank()) {
            throw InterpretationException.rejet("critère manquant");
        }
        Critere critere;
        try {
            critere = Critere.valueOf(critereTexte.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw InterpretationException.rejet("critère invalide : " + critereTexte);
        }

        Niveau niveau = null;
        Object niveauValeur = objet.get("niveauMax");
        if (niveauValeur instanceof String niveauTexte && !niveauTexte.isBlank()) {
            try {
                niveau = Niveau.valueOf(niveauTexte.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw InterpretationException.rejet("niveau invalide : " + niveauTexte);
            }
        } else if (niveauValeur != null) {
            throw InterpretationException.rejet("niveau invalide");
        }

        Integer dureeMax;
        try {
            dureeMax = entier(objet.get("dureeMax"));
        } catch (IllegalArgumentException e) {
            throw InterpretationException.rejet("durée invalide");
        }
        boolean retour = objet.get("retour") instanceof Boolean valeur && valeur;
        try {
            return new DemandeInterpretee(type, depart, arrivee, critere, niveau, dureeMax, retour);
        } catch (IllegalArgumentException e) {
            throw InterpretationException.rejet("départ manquant");
        }
    }

    /**
     * Lit une arrivée optionnelle.
     *
     * @param valeur valeur JSON
     * @return l'identifiant, ou {@code null}
     * @throws InterpretationException si la valeur n'est pas un texte
     */
    private String arrivee(Object valeur) throws InterpretationException {
        if (valeur == null) {
            return null;
        }
        if (valeur instanceof String texte) {
            return texte.isBlank() ? null : texte;
        }
        throw InterpretationException.rejet("arrivée invalide");
    }

    /**
     * Convertit une valeur JSON en texte.
     *
     * @param valeur valeur JSON
     * @return le texte, ou {@code null}
     */
    private String texte(Object valeur) {
        if (valeur == null) {
            return null;
        }
        if (valeur instanceof String texte) {
            return texte;
        }
        throw new IllegalArgumentException("texte attendu");
    }

    /**
     * Convertit une valeur JSON en entier.
     *
     * @param valeur valeur JSON
     * @return l'entier, ou {@code null}
     */
    private Integer entier(Object valeur) {
        if (valeur == null) {
            return null;
        }
        if (valeur instanceof Number nombre) {
            double reel = nombre.doubleValue();
            if (reel != Math.rint(reel) || reel < Integer.MIN_VALUE || reel > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("entier attendu");
            }
            return (int) reel;
        }
        throw new IllegalArgumentException("entier attendu");
    }
}
