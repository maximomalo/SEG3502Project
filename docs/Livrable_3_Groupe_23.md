<div align="center">

# Livrable 3 : Infrastructure et système complet

## Système de gestion des événements de randonnée du Cairn (CAR-HMS)

**SEG3502 - Architecture et Conception de logiciels**

**Université d’Ottawa - Automne 2026**

**Professeur : Kalonji Kalala**

**Groupe 23**

**Nicola Baker - 300360908 - [GitHub](https://github.com/NicolaBaker)**

**Maxime Malouf - 300238380 - [GitHub](https://github.com/maximomalo)**

**9 décembre 2026**

</div>

## 1. Sommaire exécutif

Dans ce troisième livrable, nous poursuivons le développement de CAR-HMS en ajoutant les éléments nécessaires pour rendre notre système fonctionnel.

## 2. Description de l’équipe et des rôles

Pour ce livrable, nous avons prévu de séparer le travail en 2 parties. Nicola s’occupe de la documentation, du déploiement et de la démonstration, tandis que Maxime s’occupe de l’implémentation du système.

| Membre | Travail effectué pour ce livrable | Contribution |
|---|---|---|
| Nicola Baker | Rapport, diagramme de déploiement, maquettes, storyboards, Docker Compose, README et vidéo de démonstration. | 50 % |
| Maxime Malouf | Implémentation du frontend, du backend, de la persistance, de la sécurité, des services externes et des tests. | 50 % |

Nous voulons aussi vérifier ensemble que le code correspond à la conception et que l’application fonctionne avant la remise. 

## 3. Hypothèses et modifications

### 3.1 Hypothèses reprises

Nous conservons comme base les hypothèses H1 à H16 du [livrable 2](Livrable_2_Groupe_23.md).

| ID | Hypothèse |
|---|---|
| H1 | Un code d’invitation fonctionne une seule fois. Nous le marquons comme utilisé seulement quand le compte est bien créé. |
| H2 | Un randonneur ne peut pas avoir 2 inscriptions actives pour la même randonnée. Après une annulation, il peut se réinscrire si les conditions le permettent. |
| H3 | Une randonnée complète reste affichée parce qu’un membre peut quand même rejoindre la liste d’attente. |
| H4 | Nous conservons les randonnées et les inscriptions annulées pour garder un historique et préparer les rapports. |
| H5 | Les rappels partent à une heure fixe la veille de la randonnée, selon l’heure d’Ottawa-Gatineau. |
| H6 | Si la Commission de la capitale nationale ne répond pas, nous utilisons les dernières informations enregistrées. S’il manque des informations sur un sentier, nous ne pouvons pas créer de randonnée sur ce sentier. |
| H7 | Avant de donner une place à quelqu’un sur la liste d’attente, nous vérifions encore son admissibilité. Sinon, nous passons à la personne suivante. |
| H8 | Les administrateurs voient seulement les renseignements personnels nécessaires à la gestion. Les autres randonneurs n’ont pas accès aux coordonnées privées. |
| H9 | Le club distribue les codes d’invitation en dehors de CAR-HMS. Le système sert à les vérifier. |
| H10 | CAR-HMS suit le statut d’adhésion mais ne gère pas les paiements, les renouvellements ou l’adhésion au club elle-même. |
| H11 | Un membre peut choisir une randonnée de son niveau, plus facile, ou d’un niveau au-dessus. Les niveaux sont débutant, intermédiaire, avancé et expert. |
| H12 | Une certification qui expire le jour d’une randonnée reste valide jusqu’à la fin de cette journée. |
| H13 | Pour les changements automatiques, nous enregistrons le système comme responsable. |
| H14 | Le nombre de participants dans les rapports correspond aux inscriptions confirmées des randonnées non annulées, pas aux présences sur place. |
| H15 | Si un courriel ne part pas, nous gardons le message pour pouvoir réessayer sans annuler l’action principale. |
| H16 | La date limite d’inscription doit être dans les 14 jours avant la randonnée, ne pas dépasser son début et ne pas être passée au moment de la création. |

Elles concernent entre autres les codes d’invitation, les inscriptions, la liste d’attente, les niveaux des randonneurs, les rappels et les rapports.

### 3.2 Hypothèses supplémentaires

Pour le livrable 3, nous avons ajouté deux hypothèses en lien avec l’utilisation et le déploiement de notre application.

| ID | Hypothèse | Justification |
|---|---|---|
| H17 | L’application est accessible à partir d’un navigateur Web. | Les utilisateurs peuvent utiliser l’application sans avoir à l’installer sur leur appareil. |
| H18 | L’application est déployée localement avec Docker Compose pour la correction du projet. | Cela permet de démarrer tous les services avec une seule commande et de faciliter l’installation du projet. |

Nous avons aussi pris en compte l’exigence concernant les services externes. Si le service météo est indisponible, le système doit quand même envoyer le rappel de randonnée, mais sans les informations météo.

### 3.3 Modifications du domaine et de la couche applicative

Nous avons conservé les 7 sous-domaines du livrable 2 et apporté les modifications suivantes.

| Élément | Modification attendue | Justification |
|---|---|---|
| CU-03 et CU-04 | Intégrer la connexion et la déconnexion. | Permettre l’accès aux fonctionnalités selon le rôle. |
| CU-12 | Compléter la génération des rapports d’utilisation. | Permettre à l’administrateur de consulter les statistiques des sentiers. |
| Fermeture et rappels | Relier les commandes existantes à un planificateur. | Exécuter les actions automatiquement au moment prévu. |
| Fabriques et dépôts | Ajouter les implémentations de persistance dans l’infrastructure. | Enregistrer les données sans rendre le domaine dépendant de la base de données. |

Les 2 dernières lignes concernent l’infrastructure.

## 4. Justification architecturale

### 4.1 Architecture propre

Nous avons gardé la même architecture que dans le livrable 2 pour continuer le développement de notre application. Le but est de séparer les règles métier de la partie technique. La couche domaine contient les règles métier, la couche applicative s’occupe de l’exécution des cas d’utilisation à l’aide des façades et la couche infrastructure s’occupe des communications Web, de la base de données et des services externes.

Les contrôleurs passent par les commandes applicatives au lieu d’accéder directement aux dépôts. Nous utilisons des interfaces ainsi que l’inversion et l’injection des dépendances pour pouvoir changer une implémentation sans avoir à modifier les règles métier.

Cette architecture nous permet aussi de réutiliser les tests Cucumber et les ébauches du livrable 2 pour vérifier nos contrats sans avoir à démarrer toute l’application.

### 4.2 Attributs de qualité

Le tableau présente les attributs de qualité de notre système, les solutions prévues dans notre architecture et les tests à effectuer pour vérifier leur fonctionnement.

| Attribut de qualité | Solution prévue | Vérification |
|---|---|---|
| Authentification | Vérifier l’identité de l’utilisateur dans le backend et protéger les mots de passe avec un mécanisme de hachage. | Tester une connexion avec des informations valides et invalides. |
| Autorisation | Limiter les actions de chaque utilisateur selon son rôle. | Essayer d’accéder à une fonctionnalité réservée à un autre rôle. |
| Confidentialité | Afficher seulement les informations auxquelles l’utilisateur a le droit d’accéder. | Vérifier les informations retournées par l’API selon le rôle. |
| Disponibilité des services externes | Gérer les erreurs des services externes pour éviter de bloquer le fonctionnement de l’application. | Désactiver le service météo et vérifier que le rappel est quand même envoyé. |
| Disponibilité des données des sentiers | Utiliser les dernières données enregistrées de la CCN lorsque le service est indisponible (H6). | Simuler une panne du service des sentiers. |
| Fiabilité des notifications | Conserver les notifications qui n’ont pas été envoyées pour réessayer plus tard (H15). | Simuler une erreur lors de l’envoi d’une notification. |
| Intégrité des inscriptions | Vérifier les conditions d’inscription et éviter que 2 randonneurs obtiennent la dernière place en même temps. | Tester 2 inscriptions au même moment. |
| Maintenabilité et testabilité | Séparer les responsabilités entre les couches et utiliser des interfaces pour les dépôts et les services. | Exécuter les tests avec ./gradlew test et vérifier les dépendances entre les couches. |

### 4.3 Concurrence

Nous avons choisi une application monopage (SPA) avec Angular et TypeScript pour le frontend et Kotlin avec Spring Boot pour le backend. Le frontend s’occupe de l’affichage et des interactions avec l’utilisateur, tandis que le backend s’occupe du traitement des demandes et des règles métier. Cela permet de naviguer entre les différentes vues sans avoir à recharger toute la page.

Notre système doit aussi permettre à plusieurs utilisateurs d’utiliser l’application en même temps. Par exemple, si 2 randonneurs essaient de s’inscrire à une randonnée où il reste seulement une place, le système doit s’assurer qu’une seule inscription est confirmée.

Le planificateur du backend permet de déclencher automatiquement la fermeture des randonnées et l’envoi des rappels sans qu’un utilisateur ait besoin de faire ces actions manuellement.

### 4.4 Déploiement

Nous proposons Docker Compose pour regrouper les services nécessaires et faciliter le démarrage du projet avec docker compose up. Le diagramme suivant représente le déploiement cible. Les noms des conteneurs, les ports, le type de base de données et les communications.

Diagramme : [01-diagramme-deploiement.puml](../diagrammes/livrable3/01-diagramme-deploiement.puml) ![alt text](image.png)

Ce diagramme montre comment nous voulons séparer le frontend, le backend et la base de données dans Docker Compose. Le navigateur charge Angular et envoie les demandes au backend. Le backend communique avec la base de données et les services externes. Le planificateur se trouve dans le backend pour lancer les rappels et fermer les randonnées automatiquement.

Nous proposons aussi un volume pour garder les données même si le conteneur de la base de données est remplacé.

## 5. Conception de l’expérience utilisateur


### 5.1 Maquette filaire proposée


### 5.2 Storyboard - CU-03 : Se connecter


### 5.3 Storyboard - CU-04 : Se déconnecter


### 5.4 Storyboard - CU-10 : Créer une randonnée


### 5.5 Storyboard - CU-05 : S’inscrire à une randonnée


## 6. Déclaration relative à l’IA générative

Pour ce travail nous avons utilisé Chatgpt GPT-6 pour corriger les fautes d’orthographe de grammaire de notre rapport afin que le texte soit plus clair.

Pour le code nous avons aussi utilisé Chatgpt lorsque nous avions des erreurs que nous ne comprenions pas. Il nous a aidés à trouver les problèmes et à proposer des corrections. Nous avons ensuite vérifié les solutions et testé le code pour nous assurer que tout fonctionnait.

## 7. Démonstration

La vidéo présentera les cas d’utilisation de CAR-HMS ainsi que le comportement du système lorsque le service météo est indisponible.

Lien vers la vidéo : 

## 8. Références

1. Kalala, K. (2026). *Système de gestion des événements de randonnée du Cairn (CAR-HMS) – Document des exigences initiales, CAR-Req-01*. Université d’Ottawa. Référence déjà indiquée dans notre livrable 1.
2. Université d’Ottawa. (2026). *SEG3502 – Projet de l’automne 2026 : Livrable 2 – Domaine*. Énoncé du travail.
3. Somé, S. (2026). *Vue de Concurrence* et *Vue de Déploiement*. Supports de cours fournis. Ces notes portent sur des vues architecturales.
4. PlantUML. (2026). Documentation officielle de PlantUML. https://plantuml.com/fr/ Utilisée pour créer les diagrammes de classes et les diagrammes de séquence UML.
5. [Livrable 2 - Groupe 23](Livrable_2_Groupe_23.md).
