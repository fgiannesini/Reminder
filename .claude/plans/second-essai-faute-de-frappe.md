# Second essai en cas de faute de frappe

## But

Une réponse à une lettre près ne doit plus coûter la progression. Au premier essai, l'application répond
« Presque, vérifiez l'orthographe », sans montrer la solution et sans rien enregistrer. Le second essai est noté.

## Règle

- « À une lettre près » : distance de Damerau-Levenshtein de 1 (lettre remplacée, oubliée, ajoutée, ou deux lettres
  voisines inversées), calculée après le nettoyage actuel (casse, ponctuation, espaces) et sans les accents.
- Seulement si la traduction attendue, nettoyée, fait au moins 4 lettres.
- Avec plusieurs traductions, la meilleure correspondance l'emporte, comme aujourd'hui.
- Ordre : `MATCHED`, `CLOSED`, `ALMOST`, `NOT_MATCHED`.

| Essai             | Résultat | Effet                                                  |
|-------------------|----------|--------------------------------------------------------|
| premier           | `ALMOST` | rien n'est enregistré, pas de solution dans la réponse |
| second            | `ALMOST` | noté `NOT_MATCHED`                                     |
| premier ou second | autre    | noté comme aujourd'hui                                 |

La revalidation d'une carte déjà notée reste possible : ce comportement est voulu, on n'y touche pas.

## Étapes (test d'abord à chaque fois)

1. **Correspondance** (`Matching.java`, `Word.java`)
    - Ajouter `ALMOST` entre `CLOSED` et `NOT_MATCHED` (l'ordre des constantes sert à `Matching.from`).
    - Ajouter la distance dans une méthode privée de `Word`, avec le seuil en constante nommée.
    - `WordTest` : un cas par type de faute ; limites à 3 et 4 lettres ; distance 1 et 2 ; accent + une lettre fausse.
    - `MatchingTest` : `CLOSED` l'emporte sur `ALMOST`, `ALMOST` sur `NOT_MATCHED`.
    - Changement de règle assumé : `"c'est à dir"`, aujourd'hui attendu `NOT_MATCHED`, devient `ALMOST`. Le déplacer
      dans un test `ALMOST` et ajouter un cas à deux lettres près dans le test `NOT_MATCHED`.

2. **Logique** (`Dictionary.check`)
    - Nouveau paramètre `secondAttempt`.
    - `ALMOST` au premier essai : retourner le mot inchangé, sans appeler `update`.
    - `ALMOST` au second essai : traiter comme `NOT_MATCHED`.
    - `DictionaryTest` : les deux cas, en vérifiant le mot stocké.

3. **API** (`TranslationDto`, `ReminderController`)
    - `TranslationDto` reçoit `Boolean secondAttempt` ; absent, il vaut faux (une page restée ouverte continue de
      marcher).
    - Pour `ALMOST`, `realTranslation` vaut `null` et `translationPortuguese` vaut `false`.
    - `ReminderControllerIntegrationTest` : réponse `ALMOST` sans solution, puis second essai noté.

4. **Page** (`api.js`, `main.js`, `view.js`, `state.js`, `app.css`)
    - `main.js` garde `secondAttempt` : vrai après un `ALMOST`, remis à faux à chaque mot et après chaque note.
    - Nouvel état `almost` dans le panneau de résultat (orange) : message seul, pas de bouton d'écoute, pas de lecture
      vocale. « Valider » reste affiché, le texte reste dans le champ, qui garde le focus.
    - Point d'attention : `onEnterOutsideInput` passe au mot suivant dès que le panneau est visible. Il faut aussi
      exiger que « Suivant » soit affiché, sinon Entrée saute le mot pendant le second essai.
    - Tests Vitest : `state`, `view`, `api`, `main` (dont Entrée hors du champ pendant le second essai).

5. **Documentation** : dans `CLAUDE.md`, ajouter `ALMOST` à la description de `/check`.

## Vérification

- `./gradlew test` et `npm test`.
- Dans la vraie application, avec `/run-reminder` : une lettre fausse (progression inchangée), correction (note
  normale), deux fautes de suite (remise à zéro), Entrée hors du champ pendant le second essai. Capture de l'état
  orange.
- `NativeHints` : aucun ajout attendu (pas de nouveau type). Le driver ne teste pas l'image native ; vérifier
  `/check` après le déploiement, ou construire l'image avec `docker build`.

## Limites connues

- Deux mots proches (*gato* / *gata*) donnent droit à un second essai.
- `secondAttempt` vient du navigateur : suffisant pour une application personnelle.
