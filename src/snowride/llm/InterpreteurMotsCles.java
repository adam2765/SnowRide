package snowride.llm;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import snowride.modele.Critere;
import snowride.modele.Domaine;
import snowride.modele.Niveau;
import snowride.modele.Point;

/**
 * Interpréteur local de secours, sans réseau.
 *
 * <p>Il reconnaît les noms des points du domaine, les expressions « plus court / rapide »,
 * « distance », « pas de noire », « au plus rouge/bleu/vert », « boucle de N min » et
 * « retour ». Il sert quand aucune clé d'API n'est configurée ou pour les démonstrations hors
 * ligne.</p>
 */
public final class InterpreteurMotsCles implements InterpreteurRequete {

    private static final Pattern DUREE =
            Pattern.compile("(\\d+)\\s*(?:min|minutes?)");

    /**
     * Crée un interpréteur local.
     */
    public InterpreteurMotsCles() {
    }

    /**
     * Traduit une demande libre avec des mots-clés.
     *
     * @param texte   demande de l'usager
     * @param domaine domaine fournissant les points
     * @return la demande validée
     * @throws InterpretationException si la demande ne peut pas être comprise
     */
    @Override
    public DemandeInterpretee interpreter(String texte, Domaine domaine)
            throws InterpretationException {
        if (texte == null || texte.isBlank()) {
            throw new InterpretationException(InterpretationException.MESSAGE_REJET);
        }
        String normalise = normaliser(texte);
        List<Point> points = pointsTrouves(normalise, domaine);
        boolean parcours = normalise.contains("boucle")
                || normalise.contains("parcours")
                || normalise.contains("retour");
        Integer duree = duree(normalise);
        Niveau niveau = niveau(normalise);
        Critere critere = normalise.contains("distance") ? Critere.DISTANCE : Critere.DUREE;

        if (parcours) {
            if (points.isEmpty()) {
                throw InterpretationException.rejet("point de départ manquant");
            }
            if (duree == null) {
                throw InterpretationException.rejet("durée manquante");
            }
            if (duree <= 0) {
                throw InterpretationException.rejet("durée invalide");
            }
            DemandeInterpretee demande = new DemandeInterpretee(TypeDemande.PARCOURS,
                    points.get(0).id(), null, critere, niveau, duree, true);
            demande.valider(domaine);
            return demande;
        }

        if (points.isEmpty()) {
            throw InterpretationException.rejet("point de départ manquant");
        }
        if (points.size() < 2) {
            throw InterpretationException.rejet("arrivée manquante");
        }
        DemandeInterpretee demande = new DemandeInterpretee(TypeDemande.ITINERAIRE,
                points.get(0).id(), points.get(1).id(), critere, niveau, null, false);
        demande.valider(domaine);
        return demande;
    }

    /**
     * Retrouve les points cités dans le texte, dans l'ordre d'apparition.
     *
     * @param texteNormalise texte normalisé
     * @param domaine        domaine fournissant les points
     * @return les points trouvés
     */
    private List<Point> pointsTrouves(String texteNormalise, Domaine domaine) {
        Map<String, Integer> positions = new LinkedHashMap<>();
        Map<String, Point> points = new LinkedHashMap<>();
        for (Point point : domaine.points()) {
            String nom = normaliser(point.nom());
            if (nom.isEmpty()) {
                continue;
            }
            int position = texteNormalise.indexOf(nom);
            if (position >= 0) {
                positions.putIfAbsent(point.id(), position);
                points.putIfAbsent(point.id(), point);
            }
        }
        List<String> ids = new ArrayList<>(positions.keySet());
        ids.sort(Comparator.comparingInt(positions::get));
        List<Point> resultat = new ArrayList<>();
        for (String id : ids) {
            resultat.add(points.get(id));
        }
        return resultat;
    }

    /**
     * Reconnaît le niveau maximal demandé.
     *
     * @param texteNormalise texte normalisé
     * @return le niveau maximal, ou {@code null}
     */
    private Niveau niveau(String texteNormalise) {
        if (texteNormalise.contains("pas de noire") || texteNormalise.contains("sans noire")) {
            return Niveau.ROUGE;
        }
        if (texteNormalise.contains("debutant") || texteNormalise.contains("débutant")) {
            return Niveau.BLEU;
        }
        if (texteNormalise.contains("au plus rouge") || texteNormalise.contains("niveau rouge")) {
            return Niveau.ROUGE;
        }
        if (texteNormalise.contains("au plus bleu") || texteNormalise.contains("niveau bleu")) {
            return Niveau.BLEU;
        }
        if (texteNormalise.contains("au plus vert") || texteNormalise.contains("niveau vert")) {
            return Niveau.VERT;
        }
        return null;
    }

    /**
     * Extrait une durée en minutes.
     *
     * @param texteNormalise texte normalisé
     * @return la durée, ou {@code null}
     */
    private Integer duree(String texteNormalise) {
        Matcher matcher = DUREE.matcher(texteNormalise);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Normalise un texte : minuscules, sans accents.
     *
     * @param texte texte à normaliser
     * @return le texte normalisé
     */
    private String normaliser(String texte) {
        String sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sansAccents.toLowerCase(Locale.ROOT).trim();
    }
}
