---
name: add-words
description: Vérifie une liste de mots portugais (Portugal) / français (France) et les met au format de dictionary.csv. Utiliser quand l'utilisateur donne des paires "mot;traduction" à vérifier, corriger ou ajouter au dictionnaire.
---

# Vérifier et ajouter des mots au dictionnaire

Fichier : `src/main/resources/dictionary.csv`. Réponds en français.

Entrée : des lignes `portugais;français`.

## 1. Vérifier chaque paire

- Portugais **du Portugal** uniquement (`registo`, pas `registro`), français **de France**.
- Orthographe, accents et sens des deux côtés. Signale les faux amis et les formes brésiliennes.

## 2. Chercher les doublons

Le fichier est gros : utilise Grep, ne le lis pas en entier. Cherche :

- le mot portugais en première colonne, y compris dans une liste (`consertar, reparar`) ;
- chaque traduction française en deuxième colonne, y compris dans une liste (`registre, enregistrement`).

Un mot déjà présent n'est pas ajouté une seconde fois. Si la ligne existante est fautive, propose de la corriger.
Une traduction partagée avec une autre carte (`suportar` et `aguentar` → « supporter ») est permise, mais les phrases
doivent permettre de distinguer les cartes.

## 3. Mettre au format

`mot portugais;traduction française;phrase portugaise;phrase française`

- Une phrase courte et naturelle qui contient le mot, et sa traduction.
- Synonymes séparés par `, `.
- Pas de `;` ni de `"` dans un champ, pas de parenthèses.
- Typographie française : espace avant `?` et `!`.

## 4. Présenter, puis écrire

Présente un tableau des verdicts (correct, faute, déjà présent avec son numéro de ligne), puis les lignes CSV.
Ne modifie le fichier que si l'utilisateur le demande.

Pour écrire : ajoute les lignes à la fin. Le fichier est en LF et ne se termine pas par un saut de ligne ; garde-le
ainsi. Vérifie avec `git diff`.

Avant de modifier le mot ou la traduction d'une carte existante, préviens que `Dictionary.load` identifie les cartes par
ce couple : les deux sens seront supprimés puis recréés au démarrage et leur progression sera perdue. Changer seulement
les phrases conserve la progression.
