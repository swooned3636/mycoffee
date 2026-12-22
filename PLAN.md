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
- Choix de la date/heure d'un brew
- Ratio cible de la méthode → calcule l'eau à partir de la dose
- Blends (composants + pourcentages)
- Photos du sac / de la tasse
- Autocomplétion torréfacteur / pays / process depuis l'historique

## Phase 3 — Recherche & stats
- Filtres combinés (grain, torréfacteur, méthode, moulin, note, période)
- Graphiques : note dans le temps, réglage moulin vs note, conso de grains
- Comparaison côte à côte de 2 brews

## Phase 4 — Données (= Premium d'iBrewCoffee, gratuit ici) ✅
- ✅ Sauvegarde / restauration JSON complète (onglet Données)
- ✅ Journal PDF (une page par brew) + fiche de dégustation vierge
- ✅ Export CSV (séparateur « ; », BOM UTF-8 → Excel FR)
- ✅ Partage d'un brew en image, export PDF d'un brew
- Sauvegarde automatique périodique (WorkManager vers un dossier choisi)

## Phase 5 — Bonus
- Widget écran d'accueil « nouveau brew »
- Scan d'étiquette (ML Kit OCR) pour pré-remplir un grain
- Balance Bluetooth (Acaia, etc.)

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

## Idées restantes
- Assistant de réglage (dial-in), minuteur de shot plein écran, stats & graphiques, alertes fraîcheur/stock,
  comparaison de 2 shots, widget, profils d'eau, liste « à essayer », sauvegarde automatique
