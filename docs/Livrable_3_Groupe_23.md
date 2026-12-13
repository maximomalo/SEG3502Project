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
| Nicola Baker | Rapport, diagramme de déploiement, maquettes, storyboards, README et vidéo de démonstration. | 50 % |
| Maxime Malouf | Implémentation du frontend, du backend, de la persistance, de la sécurité, des services externes et des tests, Docker Compose. | 50 % |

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

| Élément | Classes et interfaces concernées | Modification apportée | Justification |
|---|---|---|---|
| Authentification          | AuthFacade, SignIn, SignInImpl, SignInDto, SignedInUser | Compléter la connexion et la gestion des informations de l’utilisateur connecté. | Permettre aux utilisateurs de se connecter et d’accéder aux fonctionnalités selon leur rôle. |
| Gestion des randonneurs   | RandonneurFacade, GetHikerProfile, AdministrationQueries | Adapter la gestion et la consultation des informations des membres. | Permettre aux randonneurs et aux administrateurs d’accéder aux informations nécessaires. |
| Gestion des randonnées    | Randonnee, RandonneeFacade, FicheRandonnee, PublicBrowseHikes | Adapter la consultation, la création, l’annulation et la fermeture des randonnées. | Permettre l’utilisation de ces fonctionnalités à partir de l’interface Web. |
| Gestion des inscriptions  | Inscription, InscriptionFacade, ListMyRegistrations | Adapter la gestion des inscriptions, des annulations et de la liste d’attente. | Respecter les conditions d’inscription et la capacité des randonnées. |
| Notifications             | Notification, NotificationFacade | Adapter l’envoi des notifications et des rappels avec les services externes. | Informer les randonneurs et permettre l’envoi des rappels même si la météo est indisponible. |
| Gestion des sentiers      | SentierFacade, SentierRepository | Adapter la récupération, l’enregistrement et la consultation des données de la CCN. | Permettre l’utilisation des données des sentiers dans notre application. |
| Rapports d’utilisation    | RapportFacade, GenerateTrailUsageReport | Compléter la génération des rapports d’utilisation. | Permettre à l’administrateur de consulter les statistiques des sentiers. |

Nous avons aussi ajouté les éléments nécessaires dans la couche infrastructure, comme les dépôts JDBC, les fabriques, les contrôleurs Web, la sécurité et le planificateur HikingScheduler. Ces ajouts nous permettent de conserver l’architecture propre du livrable 2 sans rendre le domaine dépendant des technologies utilisées dans l’infrastructure.

## 4. Justification architecturale

### 4.1 Architecture propre

Nous avons gardé la même architecture que dans le livrable 2 pour continuer le développement de notre application. Le but est de séparer les règles métier de la partie technique. La couche domaine contient les règles métier, la couche applicative s’occupe de l’exécution des cas d’utilisation à l’aide des façades et la couche infrastructure s’occupe des communications Web, de la base de données et des services externes.

Les contrôleurs passent par les commandes applicatives au lieu d’accéder directement aux dépôts. Nous utilisons des interfaces ainsi que l’inversion et l’injection des dépendances pour pouvoir changer une implémentation sans avoir à modifier les règles métier.

Cette architecture nous permet aussi de réutiliser les tests Cucumber et les ébauches du livrable 2 pour vérifier nos contrats sans avoir à démarrer toute l’application.

### 4.2 Attributs de qualité

Lors de l’implémentation de notre application, nous avons utiliser différents mécanismes pour respecter les attributs de qualité du système. Le tableau suivant présente nos solutions et les méthodes pour vérifier leur fonctionnement.

| Attribut de qualité | Solution architecturale | Méthode de vérification |
|---|---|---|
| Authentification | Nous utilisons Spring Security et des sessions HTTP pour gérer la connexion. Les mots de passe sont hachés avec BCrypt dans la classe BCryptServiceHachage avant d’être enregistrés. | Tester une connexion valide et invalide et vérifier que les mots de passe ne sont pas enregistrés en texte clair. |
| Autorisation     | La classe SecurityConfiguration permet de limiter l’accès aux fonctionnalités selon le rôle de l’utilisateur. | Tester les fonctionnalités avec les 3 rôles et sans être connecté. |
| Confidentialité  | Les données retournées par le backend sont adaptées aux fonctionnalités et aux permissions des utilisateurs. Les actions protégées nécessitent une authentification. | Vérifier les informations retournées par l’API avec les différents rôles. |
| Disponibilité des services externes    | Nous utilisons OpenMeteoService pour récupérer la météo. Si le service ne répond pas, NotificationFacade continue la préparation du rappel sans les avertissements météo. | Rendre le service météo indisponible et vérifier le rappel dans Mailpit. |
| Disponibilité des données des sentiers | Nous utilisons une réplication des données de la CCN avec CcnReplicationSource. Les données sont enregistrées dans PostgreSQL avec JdbcSentierRepository. Si la récupération échoue, le système peut utiliser les données déjà enregistrées (H6). | Simuler une erreur de récupération des sentiers et vérifier que les données enregistrées restent accessibles. |
| Fiabilité des notifications            | Nous utilisons SmtpServiceCourriel pour envoyer les courriels. Les notifications sont enregistrées dans la base de données et leur statut est mis à jour selon le résultat de l’envoi. En cas d’échec, la notification est conservée (H15). | Simuler une erreur d’envoi et vérifier que la notification et l’action principale sont conservées. |
| Intégrité des inscriptions             | Nous utilisons des transactions et un verrouillage des lignes dans PostgreSQL avec FOR UPDATE dans JdbcRandonneeRepository. Cela permet de gérer les inscriptions simultanées sans dépasser la capacité. | Utiliser ConcurrencyIntegrationTest pour vérifier les accès concurrents. |
| Maintenabilité                         | Nous conservons la séparation des couches et utilisons les interfaces, l’inversion et l’injection des dépendances avec Spring Boot. | Vérifier les dépendances entre le domaine, la couche applicative et l’infrastructure. |
| Testabilité                            | Nous conservons les ébauches et les tests Cucumber des livrables précédents. Nous avons aussi ajouté des tests d’intégration pour vérifier la sécurité, la persistance et les fonctionnalités du système. | Exécuter les tests avec ./gradlew test integrationTest avec les prérequis indiqués dans le README. |
| Portabilité                            | Nous utilisons Docker Compose pour démarrer le frontend, le backend, PostgreSQL et Mailpit dans un même environnement. | Vérifier le démarrage de l’application avec docker compose up --build -d. |

Nous avons choisi ces solutions pour respecter les exigences du système tout en gardant une architecture facile à maintenir et à tester. L’architecture propre nous permet aussi de modifier les technologies utilisées sans avoir à changer les règles métier.

### 4.3 Concurrence

Nous avons choisi une application monopage (SPA) avec Angular et TypeScript pour le frontend et Kotlin avec Spring Boot pour le backend. Le frontend s’occupe de l’affichage et des interactions avec l’utilisateur, tandis que le backend s’occupe du traitement des demandes et des règles métier. Cela permet de naviguer entre les différentes vues sans avoir à recharger toute la page.

Notre système doit aussi permettre à plusieurs utilisateurs d’utiliser l’application en même temps. Par exemple, si 2 randonneurs essaient de s’inscrire à une randonnée où il reste seulement une place, le système doit s’assurer qu’une seule inscription est confirmée.

Le planificateur du backend permet de déclencher automatiquement la fermeture des randonnées et l’envoi des rappels sans qu’un utilisateur ait besoin de faire ces actions manuellement.

### 4.4 Déploiement

Nous avons choisi Docker Compose pour faciliter l’installation et le démarrage de notre application. Cela permet de regrouper les différents services dans un même environnement et de les démarrer avec une seule commande : docker compose up.

Diagramme : [01-diagramme-deploiement.puml](../diagrammes/livrable3/01-diagramme-deploiement.puml) <img width="1609" height="1133" alt="image" src="https://github.com/user-attachments/assets/f85e620a-d164-45d8-801e-6db1725d2ac9" />

Notre diagramme de déploiement présente les différents éléments de notre système et comment ils communiquent entre eux.

- Frontend : utilise Angular et TypeScript avec Nginx pour afficher l’interface utilisateur et communiquer avec le backend.
- Backend : utilise Kotlin, Java 21 et Spring Boot pour traiter les demandes, exécuter les commandes applicatives et communiquer avec la base de données.
- Base de données : utilise PostgreSQL 17 pour conserver les informations des randonneurs, des randonnées et des inscriptions. Nous utilisons aussi Flyway pour gérer la structure de la base de données.
- **Planificateur : se trouve dans le backend et permet de fermer les randonnées et d’envoyer les rappels automatiquement.
- Mailpit : permet de recevoir et de consulter les courriels envoyés par notre application pendant les tests.
- Services externes : permettent de récupérer les informations météorologiques et les données des sentiers de la CCN.

Les conteneurs communiquent entre eux à l’aide du réseau Docker. Nous utilisons le volume cairn_postgres pour conserver les données même si le conteneur de la base de données est remplacé. Nous avons choisi cette approche pour faciliter le déploiement, la maintenance et les tests de notre application.

## 5. Conception de l’expérience utilisateur


### 5.1 Maquette filaire

<img width="760" height="734" alt="image" src="https://github.com/user-attachments/assets/9e27d5e6-362b-4fec-9b82-8809035a1054" />

Cette interface montre la page principale de notre application CAR-HMS. En haut, on retrouve la barre de navigation qui permet de consulter les randonnées, de se connecter et de créer un compte.

Nous avons ajouter des filtres pour permettre aux utilisateurs de rechercher des randonnées selon le sentier, la date et le niveau de difficulté. 

Les randonnées disponibles sont affichées dans un tableau avec les informations importantes, comme le titre, le sentier, la date, la difficulté, le statut et le nombre de places disponibles. Chaque randonnée contient aussi un bouton pour consulter ses détails. Les fonctionnalités disponibles dans l’interface changent selon le rôle de l’utilisateur.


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


## 7. Démonstration

Dans cette vidéo, nous présentons les 12 cas d'utilisation de notre application CAR-HMS ainsi que le comportement du système lorsque le service météorologique est indisponible.

Lien vers la vidéo : [Vidéo de démonstration - Groupe 23](https://uottawa-my.sharepoint.com/personal/nbake013_uottawa_ca/_layouts/15/guestaccess.aspx?share=IQBXgBDdXlieR4xA4dve_-ApAaUbxulOTXl8JZHpf6xMP-s&e=YRBNtT)


## 8. Références

1. Kalala, K. (2026). *Système de gestion des événements de randonnée du Cairn (CAR-HMS) – Document des exigences initiales, CAR-Req-01*. Université d’Ottawa. Référence déjà indiquée dans notre livrable 1.
2. Université d’Ottawa. (2026). *SEG3502 – Projet de l’automne 2026 : Livrable 3 – Infrastructure et système complet*. Énoncé du travail.
3. Somé, S. (2026). *Vue de Concurrence* et *Vue de Déploiement*. Supports de cours fournis. Ces notes portent sur des vues architecturales.
4. PlantUML. (2026). Documentation officielle de PlantUML. https://plantuml.com/fr/ Utilisée pour créer les diagrammes de classes et les diagrammes de séquence UML.
5. [Livrable 2 - Groupe 23](Livrable_2_Groupe_23.md).
