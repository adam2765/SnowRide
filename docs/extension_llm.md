# Extension E2 — demande en langage naturel

Les classes de l'extension sont dans le paquet `snowride.llm` ; le contrôleur est dans
`snowride.controleur`.

1. L'usager saisit un texte libre en console (menu usager « d ») ou dans le champ « Demande libre » de JavaFX.
2. Le contrôleur appelle `InterpreteurLLM` si `SNOWRIDE_API_KEY` est définie, sinon le repli local `InterpreteurMotsCles`.
3. Le prompt système contient la liste des points du domaine (id et nom) et impose un objet JSON plat.
4. Le LLM ne calcule jamais d'itinéraire : il renvoie seulement `type`, `depart`, `arrivee`, `critere`, `niveauMax`, `dureeMax` et `retour`.
5. `JsonPlat` lit cette réponse plate, puis `DemandeInterpretee.valider` vérifie les points, le type, le niveau et la durée.
6. Si la réponse est invalide : « critères rejetés, reformulez ou utilisez la saisie classique ».
7. Si la clé manque, le réseau échoue ou le délai de 10 s expire : « service indisponible, utilisez la saisie classique des critères ».
8. `ControleurUsager.rechercherParDemande` transmet ensuite aux méthodes existantes `rechercherItineraire` ou `rechercherParcours`.
9. Les algorithmes (`PlusCourtChemin`, `ParcoursGlisse`) font le calcul, comme pour une saisie classique.
10. La clé `SNOWRIDE_API_KEY` n'est jamais écrite dans le dépôt ni dans les logs.
11. Valeurs par défaut : OpenRouter (`https://openrouter.ai/api/v1/chat/completions`) et le modèle `anthropic/claude-haiku-5.5` ; tout fournisseur compatible OpenAI (OpenRouter, DeepSeek, Google, OpenAI) fonctionne en changeant `SNOWRIDE_API_URL` et `SNOWRIDE_MODEL`.
12. La source est affichée : « interprété par LLM (modèle X, N s) » ou « interprété par mots-clés (repli) ».
13. Le niveau maximal renvoyé (ex. « débutant » → BLEU) est reporté dans le menu Niveau maximal.
14. Le LLM ne remplace pas un lieu inconnu par un point proche : un lieu absent de la liste est rejeté avec sa raison (« point inconnu : restaurant »).
15. Le critère est `DUREE` par défaut ; `DISTANCE` n'est choisi que si la demande parle explicitement de distance ou de kilomètres.
16. Les coûts sont affichés avec l'unité du critère : « min » pour `DUREE`, « m » pour `DISTANCE`.

## Captures d'écran (OpenRouter, `anthropic/claude-haiku-5.5`)

- [e2_llm_reussi.png](captures/e2_llm_reussi.png) : « débutant » du Front de neige au Refuge, source LLM, niveau BLEU, 14 min.
- [e2_llm_rejet.png](captures/e2_llm_rejet.png) : « au restaurant » rejeté, raison « point inconnu : restaurant ».
- [e2_llm_col_front.png](captures/e2_llm_col_front.png) : Col vers Front de neige sans noire, source LLM, niveau ROUGE, 8 min.
