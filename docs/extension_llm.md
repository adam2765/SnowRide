# Extension E2 — demande en langage naturel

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
