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

Dans ce troisième livrable, nous poursuivons le développement de CAR-HMS en ajoutant les éléments pour rendre notre système fonctionnel. Ce document s’adresse au TA et présente nos hypothèses, nos choix architecturaux, le déploiement et la conception de notre interface utilisateur.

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
| H9 | Le club distribue les codes d’invitation en dehors de CAR-HMS. Le système sert à les vérifier.      |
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
| H18 | L’application est déployée localement avec Docker Compose pour la correction du projet. | Cela permet de démarrer tous les services avec une seule commande et de faciliter l’installation du projet.       |

Nous avons aussi pris en compte l’exigence concernant les services externes. Si le service météo est indisponible, le système doit quand même envoyer le rappel de randonnée, mais sans les informations météo.

### 3.3 Modifications du domaine et de la couche applicative

Nous avons conservé les 7 sous-domaines du livrable 2 et apporté les modifications suivantes.

| Élément | Modification apportée | Justification |
|---|---|---|
| CU-03 et CU-04    | Intégrer la connexion et la déconnexion. | Permettre l’accès aux fonctionnalités selon le rôle. |
| CU-12             | Compléter la génération des rapports d’utilisation. | Permettre à l’administrateur de consulter les statistiques des sentiers. |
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

| Attribut de qualité | Solution architecturale | Méthode de vérification |
|---|---|---|
| Authentification         | Le backend vérifie le courriel et le mot de passe de l’utilisateur. Les mots de passe doivent être hachés avant d’être enregistrés dans la base de données. | Tester une connexion valide et invalide et vérifier que les mots de passe ne sont pas enregistrés en texte clair. |
| Autorisation             | Le backend vérifie le rôle de l’utilisateur avant d’autoriser une action. Sans connexion, l’utilisateur peut seulement consulter les randonnées ouvertes, en plus des actions nécessaires à son authentification. | Tester les fonctionnalités avec les différents rôles et sans être connecté.                    |
| Confidentialité          | Le backend retourne seulement les informations nécessaires selon le rôle de l’utilisateur. Les coordonnées privées des randonneurs ne sont pas accessibles aux autres membres.            | Vérifier les informations retournées par l’API pour chaque rôle. |
| Disponibilité des services externes | Les services externes sont séparés du domaine à l’aide d’interfaces et d’adaptateurs. Les erreurs sont gérées pour éviter de bloquer les autres fonctionnalités.           | Rendre le service météo indisponible et vérifier que le rappel est envoyé sans les informations météo.                               |
| Disponibilité des données des sentiers | Si le service de la CCN est indisponible, le système utilise les dernières données enregistrées, selon notre hypothèse H6. | Simuler une panne du service de la CCN et vérifier que les données enregistrées restent accessibles. |
| Fiabilité des notifications | Si l’envoi d’un courriel échoue, le système doit conserver la notification pour réessayer plus tard, sans annuler l’action principale (H15). | Simuler une erreur d’envoi et vérifier que l’action principale est conservée. |
| Intégrité des inscriptions             | Le backend vérifie l’admissibilité, la capacité et les inscriptions existantes. La vérification et l’enregistrement doivent être protégés contre les accès concurrents.     | Tester deux inscriptions en même temps lorsqu’il reste seulement une place. |
| Maintenabilité           | Nous séparons les responsabilités entre les couches et utilisons l’inversion et l’injection des dépendances pour réduire le couplage. | Vérifier que le domaine et la couche applicative ne dépendent pas de l’infrastructure. |
| Testabilité              | Les interfaces permettent de remplacer les dépôts et les services externes par des ébauches pendant les tests Cucumber. | Exécuter les tests des contrats avec ./gradlew test sans démarrer toute l’application. |

Nous avons choisi ces solutions pour respecter les exigences du système tout en gardant une architecture facile à maintenir et à tester. L’architecture propre nous permet aussi de modifier les technologies utilisées sans avoir à changer les règles métier.

### 4.3 Concurrence

Nous avons choisi une application monopage (SPA) avec Angular et TypeScript pour le frontend et Kotlin avec Spring Boot pour le backend. Le frontend s’occupe de l’affichage et des interactions avec l’utilisateur, tandis que le backend s’occupe du traitement des demandes et des règles métier. Cela permet de naviguer entre les différentes vues sans avoir à recharger toute la page.

Notre système doit aussi permettre à plusieurs utilisateurs d’utiliser l’application en même temps. Par exemple, si 2 randonneurs essaient de s’inscrire à une randonnée où il reste seulement une place, le système doit s’assurer qu’une seule inscription est confirmée.

Le planificateur du backend permet de déclencher automatiquement la fermeture des randonnées et l’envoi des rappels sans qu’un utilisateur ait besoin de faire ces actions manuellement.

### 4.4 Déploiement

Nous avons choisi Docker Compose pour faciliter l’installation et le démarrage de notre application. Cela permet de regrouper les différents services dans un même environnement et de les démarrer avec une seule commande : docker compose up.

Diagramme : [01-diagramme-deploiement.puml](../diagrammes/livrable3/01-diagramme-deploiement.puml) ![alt text](image.png)

Notre diagramme de déploiement présente les différents éléments de notre système et comment ils communiquent entre eux. 
- Frontend : utilise Angular et TypeScript pour afficher l’interface et envoyer les demandes au backend. 
- Backend : utilise Kotlin et Spring Boot pour traiter les demandes, exécuter les commandes applicatives et communiquer avec la base de données. 
- Base de données : permet de conserver les informations du système, comme les randonneurs, les randonnées et les inscriptions. 
- Planificateur : se trouve dans le backend et permet de fermer les randonnées et d’envoyer les rappels automatiquement. 
- Services externes : permettent de récupérer les informations météorologiques, les données des sentiers de la CCN et d’envoyer les courriels.

Les conteneurs communiquent entre eux à l’aide du réseau Docker. Nous prévoyons aussi d’utiliser un volume pour conserver les données même si le conteneur est remplacé. Nous avons choisi cette approche pour faciliter le déploiement, la maintenance et les tests de notre application.

## 5. Conception de l’expérience utilisateur


### 5.1 Maquette filaire

![alt text](image-6.png)

Cette maquette montre une version simple de la page des randonnées. En haut, on retrouve la barre de navigation avec les sections principales de l’application. Ensuite, il y a une zone de recherche qui permet de filtrer les randonnées.

Les randonnées disponibles sont affichées dans deux blocs séparés avec les informations importantes, comme le sentier, la date, le niveau et l’état des places. Chaque bloc contient aussi un bouton pour consulter les détails.

En bas de la page, nous avons ajouté les actions qui peuvent être disponibles selon le rôle de l’utilisateur, comme créer une randonnée ou consulter les rapports.


### 5.2 Storyboard - CU-03 : Se connecter

![alt text](connexion.png)

Ce storyboard montre comment un utilisateur peut se connecter à notre application. Il clique sur le bouton Connexion et entre son courriel et son mot de passe. Si les informations sont valides, il retourne à la page des randonnées avec les options disponibles selon son rôle. Sinon, un message d’erreur est affiché et il peut essayer de se connecter à nouveau.

### 5.3 Storyboard - CU-04 : Se déconnecter

![alt text](deconnexion.png)

Ce storyboard montre les étapes pour se déconnecter de notre application. L’utilisateur clique sur le bouton Déconnexion dans son menu. Il est ensuite redirigé vers la page publique des randonnées et peut se reconnecter s’il le souhaite.

### 5.4 Storyboard - CU-10 : Créer une randonnée

![alt text](creation.png)

Ce storyboard montre comment un organisateur peut créer une randonnée dans notre application. Il clique sur le bouton Créer une randonnée et remplit le formulaire avec les informations demandées.

Si toutes les conditions sont respectées, la randonnée est créée et un message de confirmation est affiché. L’organisateur retourne ensuite à la liste des randonnées. Sinon, un message d’erreur est affiché et il peut corriger les informations dans le formulaire.

### 5.5 Storyboard - CU-05 : S’inscrire à une randonnée

![alt text](inscription.png)

Ce storyboard montre comment un randonneur peut s’inscrire à une randonnée. Il commence par consulter la liste des randonnées, puis il ouvre les détails d’une randonnée et clique sur le bouton S’inscrire. Le système vérifie ensuite si le randonneur est admissible. Si ce n’est pas le cas, un message d’erreur est affiché. Si le randonneur est admissible, le système vérifie s’il reste une place. S’il y a encore de la place, l’inscription est confirmée. Sinon, le randonneur est ajouté à la liste d’attente.

## 6. Déclaration relative à l’IA générative

Pour ce travail nous avons utilisé Chatgpt GPT-6 pour corriger les fautes d’orthographe de grammaire de notre rapport afin que le texte soit plus clair.

Pour le code nous avons aussi utilisé Chatgpt lorsque nous avions des erreurs que nous ne comprenions pas. Il nous a aidés à trouver les problèmes et à proposer des corrections. Nous avons ensuite vérifié les solutions et testé le code pour nous assurer que tout fonctionnait.

Pour vérifier les résultats, nous comparons les explications et les diagrammes avec les notes de cours, les exigences du projet et notre implémentation. Nous devons aussi vérifier les corrections du code en exécutant les tests et en utilisant l’application.

J’ai utilisé ChatGPT 5.5 pour corriger une partie importante du code, des tests et de l’interface du livrable 3. J’ai vérifié les résultats avec les tests Gradle et des essais dans le navigateur.

## 7. Démonstration

La vidéo présentera les cas d’utilisation de CAR-HMS ainsi que le comportement du système lorsque le service météo est indisponible.

Lien vers la vidéo : 


## 8. Références

1. Kalala, K. (2026). *Système de gestion des événements de randonnée du Cairn (CAR-HMS) – Document des exigences initiales, CAR-Req-01*. Université d’Ottawa. Référence déjà indiquée dans notre livrable 1.
2. Université d’Ottawa. (2026). *SEG3502 – Projet de l’automne 2026 : Livrable 3 – Infrastructure et système complet*. Énoncé du travail.
3. Somé, S. (2026). *Vue de Concurrence* et *Vue de Déploiement*. Supports de cours fournis. Ces notes portent sur des vues architecturales.
4. PlantUML. (2026). Documentation officielle de PlantUML. https://plantuml.com/fr/ Utilisée pour créer les diagrammes de classes et les diagrammes de séquence UML.
5. [Livrable 2 - Groupe 23](Livrable_2_Groupe_23.md).
