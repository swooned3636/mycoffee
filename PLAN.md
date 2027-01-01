# MyCoffee — feuille de route

Journal **espresso** Android perso inspiré d'iBrewCoffee, toutes fonctions incluses (pas de Premium).
Depuis le 2026-10-09 : 100 % espresso (shots), plus de méthodes filtre (les anciens brews restent consultables).
Stack : Kotlin · Jetpack Compose (Material 3) · Room · Navigation Compose. 100 % local.

## Phase 1 — MVP ✅
- Grains : fiche complète (origine, process, variété, altitude, torréfaction, poids, prix, décaf, archivage), stock restant calculé
- Matériel : moulins, machines, brewers, porte-filtres, filtres, balances…
- Méthodes : 22 intégrées + méthodes perso avec ratio par défaut
- Brews : setup, dose/eau/boisson/temp/temps/TDS, chrono, ratio + extraction calculés en direct,
  dégustation (arôme, douceur, acidité, amertume, corps), note, notes ; pré-rempli depuis le dernier brew ;
  « Refaire ce brew » ; recherche plein texte

## DA iBrewCoffee ✅
- En-tête terracotta, onglets pilule, tuiles blanches, icônes de méthodes au trait, radar, note /10, police Source Sans 3

## Phase 2 — Confort
- ✅ Radar de dégustation (Canvas)
- ✅ Photos du sac / de la tasse
- Blends (composants + pourcentages)
- Ratio cible de la méthode → calcule l'eau à partir de la dose (filtre, peu utile depuis le passage à l'espresso)

## Phase 3 — Recherche & stats
- ✅ Graphiques : note dans le temps, réglage moulin vs note, conso de grains
- ✅ Comparaison côte à côte de 2 shots

## Phase 4 — Données (= Premium d'iBrewCoffee, gratuit ici) ✅
- ✅ Sauvegarde / restauration JSON complète (onglet Données)
- ✅ Journal PDF (une page par brew) + fiche de dégustation vierge
- ✅ Export CSV (séparateur « ; », BOM UTF-8 → Excel FR)
- ✅ Partage d'un brew en image, export PDF d'un brew
- ✅ Sauvegarde automatique hebdomadaire (WorkManager vers un dossier choisi, 5 dernières gardées)

## Phase 5 — Bonus
- ✅ Widget écran d'accueil « nouveau shot »
- ✅ Scan d'étiquette (ML Kit OCR) pour pré-remplir un grain

## Espresso ✅
- Shots : dose (in) → rendement (out), temps, ratio, préinfusion, température, pression, profil de pression, TDS/EY
- Recette cible par café + écarts colorés dans le formulaire
- Matériel : moulin / machine / panier, un défaut par emplacement ; température + pression par défaut par machine
- Dégustation espresso sur 6 axes (arôme, douceur, acidité, amertume, corps, crema)

## Fait aussi ✅
- Photos (grains + shots), sauvegarde .zip avec photos
- Mode sombre (Système / Clair / Sombre)
- Scan d'étiquette (ML Kit hors ligne + analyseur testé)
- Comparateur de profils de pression (moyennes de 2 profils côte à côte, filtre par café)
- Assistant de réglage : un seul conseil à la fois (dose, rendement, temps, puis goût)
- Minuteur de shot plein écran, avec fin de préinfusion et temps cible
- Alertes dans l'onglet Grains : trop frais (< 7 j), à finir (> 45 j), stock bas (< 3 shots), sac vide
- Profils d'eau (type de matériel « Eau », GH / KH)
- Liste « À essayer »
- Contrastes 4,5:1 vérifiés par un test, libellés TalkBack, zones à toucher de 48 dp, clavier et encoches gérés

## À faire

Ordre conseillé : protéger les données (1 à 4), puis les petits gains de chaque jour (5 à 7).

### Protéger les données
1. ✅ Formulaires : confirmer avant de quitter une saisie non enregistrée, garder le brouillon si Android ferme l'app
2. Restauration : sauvegarde automatique juste avant de tout remplacer
3. ✅ Choix de la date et de l'heure d'un shot
4. Tests des migrations de la base et de la restauration

### Au quotidien
5. Racheter un café : dupliquer un sac avec sa recette cible
6. Chrono : vibrer à l'entrée dans la cible et à son dépassement
7. « Utiliser comme recette cible » depuis un shot réussi
8. Autocomplétion torréfacteur / pays / process / variété depuis l'historique
9. Filtres des shots combinés (café, torréfacteur, moulin, note, période)
10. Stock réel : corriger le poids restant, compter la mouture purgée
11. Congélation : mettre en pause l'âge du café congelé

### Réglage et analyse
12. Assistant : proposer un réglage de moulin chiffré à partir des shots passés
13. Stats : coût par shot, note selon l'âge du café, note selon l'eau
14. Entretien : rappels de détartrage, joint et meules selon le nombre de shots
15. Balance Bluetooth (Acaia, etc.) : poids et temps enregistrés tout seuls

### Technique
16. Version release : signature, R8, `versionCode` à augmenter
17. CI GitHub : build et tests à chaque push
18. Sauvegarde Google : exclure les photos (limite de 25 Mo)
