---
name: add-words
description: Vérifie une liste de mots portugais (Portugal) / français (France) et les met au format de dictionary.csv. Utiliser quand l'utilisateur donne des paires "mot;traduction" à vérifier, corriger ou ajouter au dictionnaire.
---

# Vérifier et ajouter des mots au dictionnaire

Fichier : `src/main/resources/dictionary.csv`. Réponds en français.

Entrée : des lignes `portugais;français`.

Lis d'abord `.claude/rules/dictionary.md` : ce sont les règles de contenu et de format à respecter.

## 1. Vérifier chaque paire

Contrôle le mot et la traduction avec ces règles. Signale les fautes, les faux amis et les formes brésiliennes.

## 2. Chercher les doublons

Le fichier est gros : utilise Grep, ne le lis pas en entier. Cherche :

- le mot portugais en première colonne, y compris dans une liste (`consertar, reparar`) ;
- chaque traduction française en deuxième colonne, y compris dans une liste (`registre, enregistrement`).

Un mot déjà présent dans le même sens n'est pas ajouté une seconde fois. Si la ligne existante est fautive, propose de
la corriger. Une traduction partagée avec une autre carte (`suportar` et `aguentar` → « supporter ») est permise.

## 3. Présenter, puis écrire

Présente un tableau des verdicts (correct, faute, déjà présent avec son numéro de ligne), puis les lignes CSV avec leurs
phrases. Ne modifie le fichier que si l'utilisateur le demande. Après l'écriture, vérifie avec `git diff`.
