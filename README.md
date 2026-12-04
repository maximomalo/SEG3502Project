# CAR-HMS - Livrable 2

## SEG3502 - Architecture et Conception de logiciels

**Université d'Ottawa - Automne 2026**

Professeur : Kalonji Kalala

**Groupe 23**
- Nicola Baker - 300360908
- Maxime Malouf - 300238380

## Description du projet

Pour ce projet, nous travaillons sur CAR-HMS (Cairn Hiking Management System). C'est un système qui permet au Club de randonnée Cairn de gérer ses randonnées, ses membres et les inscriptions.

Les randonneurs peuvent consulter les randonnées disponibles, s'inscrire, annuler une inscription et modifier leur profil. Les organisateurs peuvent créer et annuler des randonnées. Les administrateurs peuvent gérer les membres et consulter les rapports d'utilisation.

Le système utilise aussi les informations de la CCN pour les sentiers et un service météo pour envoyer des rappels aux participants.

## Objectif du livrable 2

Pour consulter le rapport du livrable 2 :

[**Rapport du livrable 2 - Groupe 23**](https://github.com/maximomalo/SEG3502Project/blob/main/docs/Livrable_2_Groupe_23.md)

Le rapport contient les hypothèses, les décisions de conception, les diagrammes UML et les explications des cas d'utilisation.

Nous avons créé les diagrammes de classes pour les 7 sous-domaines ainsi que les diagrammes de séquence de niveau 1 et 2 pour les cas d'utilisation demandés.

Nous avons aussi travaillé sur le code et les tests Cucumber pour vérifier que les fonctionnalités respectent les contrats définis dans le livrable 1.

## Contenu du projet

Le livrable comprend :

- Le rapport du livrable 2 avec les hypothèses et les décisions de conception.
- Les 7 diagrammes de classes UML.
- Les diagrammes de séquence de niveau 1 et 2.
- L'implémentation du domaine en Kotlin.
- Les façades, les fabriques, les dépôts et les événements de domaine.

## Documentation

Pour consulter le rapport du livrable 2, allez dans le dossier docs, puis ouvrez le fichier du Livrable 2.

Le rapport contient les hypothèses, les décisions de conception, les diagrammes UML et les explications des cas d'utilisation.

Les fichiers PlantUML (.puml) sont aussi disponibles dans le dossier diagrammes pour consulter le code des diagrammes.

## Exécuter les tests

Pour exécuter les tests du projet, ouvrez un terminal dans le dossier principal du projet et utilisez :

./gradlew test

Sur Windows, utilisez :

.\gradlew.bat test

Cette commande permet d'exécuter les tests du projet.
