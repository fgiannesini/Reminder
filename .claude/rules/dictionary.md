---
paths:
  - "src/main/resources/dictionary.csv"
---

# Règles du dictionnaire

Format d'une ligne : `mot portugais;traduction française;phrase portugaise;phrase française`

## Mot et traduction

- Portugais **du Portugal** uniquement, français **de France**. Entre deux formes correctes, prends la plus courante au
  Portugal.
- Orthographe, accents et majuscules justes des deux côtés. Attention aux faux amis.
- Les synonymes sont séparés par `, `. Chacun doit être une vraie traduction du mot : un seul suffit pour que la réponse
  soit acceptée.
- La virgule sépare toujours des synonymes : jamais de virgule à l'intérieur d'une expression.
- Des sens sans rapport entre eux font des cartes séparées, pas une liste.
- La traduction garde la nature grammaticale du mot.

## Phrases

- Une phrase courte, naturelle et correcte dans chaque langue, qui contient le mot ou sa traduction, conjugué ou accordé
  si besoin.
- Les deux phrases ont le même sens.
- La phrase est affichée avec la question : elle doit aider à deviner le mot. Cache le mot, dans les deux langues : si
  presque n'importe quel autre convient, la phrase est trop vague. Appuie-toi sur ce qui est propre au mot : usage,
  définition, conséquence, fait connu.
- Quand des cartes partagent un mot ou une traduction, chaque phrase doit permettre de savoir de quelle carte il s'agit.

## Écriture

- Pas de `;` ni de `"` dans un champ, pas de parenthèses.
- Typographie française : espace avant `?`, `!` et `:`.
- Fichier en LF, sans saut de ligne final. Une nouvelle carte va à la fin.
- Changer le mot ou la traduction d'une carte existante supprime sa progression dans les deux sens, car
  `Dictionary.load`
  identifie les cartes par ce couple : préviens avant. Changer seulement les phrases la conserve.
