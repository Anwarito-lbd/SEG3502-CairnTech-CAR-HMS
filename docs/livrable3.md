<div align="center">

# CAR-HMS — Système de gestion des événements de randonnée du Cairn

## Livrable 3 : Infrastructure et système complet

**Équipe CairnTech (Équipe 12)**

</div>

---

## 1. Page couverture

| Élément | Information |
|---|---|
| **Équipe** | CairnTech (Équipe 12) |
| **Produit / Projet** | CAR-HMS (Cairn Hiking Management System) |
| **Numéro du livrable** | Livrable 3 : Infrastructure et système complet |
| **Date** | Décembre 2026 |
| **Cours** | SEG 3502 — Architecture et conception logicielle (Automne 2026, Université d'Ottawa) |
| **Professeurs** | Prof. Boqi Chen et Prof. Kalonji Kalala |
| **Dépôt GitHub** | https://github.com/Anwarito-lbd/SEG3502-CairnTech-CAR-HMS |

| Membre | Numéro d'étudiant | Nom d'utilisateur GitHub |
|---|---|---|
| Anwar | 300254189 | `Anwarito-lbd` |
| Manassé | 300268472 | `mxnsbiaya` |

---

## 2. Résumé

> **[Section rédigée par l'équipe]** Objectif du document, public visé, contenu en une ou deux phrases.

## 3. Description de l'équipe et des rôles

> **[Section rédigée par l'équipe]** Tableau : membre, tâches de ce livrable, heures, pourcentage (et explication si la répartition est inégale).

## 4. Hypothèses

> **[Section rédigée par l'équipe]** Hypothèses formulées, puis chaque modification du domaine ou de la couche application avec sa justification. La liste factuelle des modifications faites dans le code est à l'[annexe A](#annexe-a--modifications-du-domaine-et-de-la-couche-application).

## 5. Justification architecturale

### 5.1 Attributs de qualité

> **[Section rédigée par l'équipe]** Pour chaque attribut de qualité (authentification et autorisation, confidentialité des randonneurs, indisponibilité des services externes, etc.), le mécanisme qui le satisfait. Les faits techniques sont à l'[annexe B](#annexe-b--faits-techniques-de-linfrastructure).

### 5.2 Concurrence et déploiement

> **[Section rédigée par l'équipe]** Style d'architecture choisi et justification, puis le diagramme de déploiement des conteneurs Docker Compose (voir le tableau des conteneurs à l'annexe B).

## 6. Conception de l'expérience utilisateur

Maquette filaire de la coquille commune : en-tête selon le rôle, filtres du catalogue, liste des sorties, carte du sentier sélectionné. Les noms et courriels dans les maquettes sont fictifs.

![Maquette de la coquille et du catalogue](ux/wireframe.svg)

Storyboards des quatre parcours demandés.

![Storyboard Connexion](ux/storyboard-connexion.svg)

![Storyboard Déconnexion](ux/storyboard-deconnexion.svg)

![Storyboard Créer une randonnée](ux/storyboard-creer-randonnee.svg)

![Storyboard S'inscrire à une randonnée](ux/storyboard-inscription-randonnee.svg)

## 7. Déclaration relative à l'IA générative

> **[Section rédigée par l'équipe]** Outils (nom et version), parties du code concernées, tâches effectuées, méthode de vérification. Voir https://llm-guidelines.org/guidelines/declare-usage/.

## 8. Démonstration

> **[Section rédigée par l'équipe]** Lien vers la vidéo (environ 10 minutes : tous les cas d'utilisation, la panne du service météo, la carte dans « Créer » et « Parcourir »).

## 9. Fonctionnalité bonus : Carte de randonnée

> **[Section rédigée par l'équipe]** Chaque modification de conception nécessaire à la carte, avec sa justification (lignes « bonus » de l'annexe A).

## 10. Références

1. Commission de la capitale nationale, couche « Paths and Trails », ArcGIS FeatureServer. https://services2.arcgis.com/WLyMuW006nKOfa5Z/arcgis/rest/services/NCC_Paths_and_Trails/FeatureServer/1 (extrait dans `src/main/resources/ncc/gatineau-trails.geojson`, relevé du 6 décembre 2026).
2. Open-Meteo, API de prévisions météorologiques. https://open-meteo.com/
3. OpenStreetMap, tuiles et droits. https://www.openstreetmap.org/copyright
4. Leaflet. https://leafletjs.com/
5. Mailpit. https://mailpit.axllent.org/
6. Exemple du cours : https://github.com/SEG3102-Fall2026/auction-system-spring-mvc

---

## Annexe A : modifications du domaine et de la couche application

| # | Modification (code) | Raison |
|---|---|---|
| A1 | `HikeFacade.createHike` reçoit un `meetingPoint: MeetingPoint?` ; `CreateHikeDto` reçoit `meetingPointLatitude` / `meetingPointLongitude`. Sans point, le départ du sentier est utilisé comme au livrable 2. | **Bonus carte** : l'organisateur choisit le point de rencontre sur la carte. |
| A2 | `create_hike.feature` : le scénario nominal vérifie le point par défaut ; deux scénarios ajoutés (point choisi enregistré, point hors coordonnées refusé). | **Bonus carte** : l'énoncé exige la mise à jour du contrat `createHike`. |
| A3 | Service applicatif `TrailRouteCatalog` (tracé d'un sentier), implémenté par la réplique GeoJSON de la CCN. | **Bonus carte** : le tracé est une donnée publiée par la CCN, hors des règles du domaine. La carte elle-même est un adaptateur Angular (`frontend/src/app/map/`, port `TrailMapPort`, adaptateur Leaflet/OpenStreetMap). |
| A4 | `Hike` accepte `reminderSentAt` au constructeur. | Reconstituer l'agrégat depuis la base sans perdre l'information « rappel déjà envoyé ». |
| A5 | `HikeFacadeImpl.sendHikeReminder` refuse un rappel déjà envoyé **avant** d'envoyer les courriels. | Sinon un second déclenchement renvoyait les courriels, puis échouait ; l'envoi d'un courriel n'est pas annulé par la transaction. |
| A6 | Requêtes de lecture ajoutées aux façades : `HikeFacade.listHikes`, `MemberFacade.listMembers`, `TrailFacade.listTrails`, `IdentityFacade.findAccountByEmail` / `findAccountByMemberId`. | Écrans de gestion, catalogue des sentiers, connexion et rapport, sans que les contrôleurs touchent aux dépôts. |
| A7 | `RegisterHikerDto.password` (facultatif) et service `PasswordHasher` ; `RegisterHikerImpl` hache le mot de passe avant la façade. | Ouvrir un vrai compte avec un mot de passe stocké en BCrypt. Les contrats du livrable 2 (sans mot de passe) passent sans changement. |
| A8 | Nouvelles commandes applicatives : `SignIn` (UC10), `GenerateTrailUsageReport` (UC12), `ScheduledHikeMaintenance` (passe du planificateur pour UC02 et UC09), `ConsultHikes`, `AccountView`, `ListHikers`, `ListTrails`. `HikeSummaryDto` reçoit des champs facultatifs pour les écrans de gestion. | Cas d'utilisation de bout en bout et lectures de l'interface ; UC11 (déconnexion) est l'invalidation de la session dans l'adaptateur de sécurité. |

Les ébauches du livrable 2 restent dans `src/test/kotlin/seg3102/carhms/stubs/` (ajout de `StubPasswordHasher`).

## Annexe B : faits techniques de l'infrastructure

| Élément | Implémentation |
|---|---|
| Conteneurs (`docker-compose.yml`, réseau interne `carhms`) | `frontend` : nginx sert l'application Angular, port publié 8080, relaie `/api/` vers `backend:8080`. `backend` : Spring Boot (port 8080 interne, publié en 8081 pour les tests). `db` : PostgreSQL 16, **aucun port publié**. `mailpit` : SMTP 1025 interne, interface web publiée en 8025. Les conteneurs se joignent par leur nom de service. |
| Persistance | JPA / Hibernate sur PostgreSQL (`infrastructure/persistence`) : les dépôts et fabriques du domaine sont implémentés par `Jpa*Repository` et `Persistent*Factory`. Schéma généré par JPA (`ddl-auto=update`), contraintes d'unicité sur les courriels, le code d'invitation et l'identifiant CCN. Une transaction par commande applicative (`UseCaseTransactions`), sans annotation Spring dans la couche application. |
| Authentification | Session HTTP (cookie `HttpOnly`, `SameSite=Lax`), mots de passe hachés avec BCrypt, nouvelle session à chaque connexion. Déconnexion : invalidation de la session (`POST /api/auth/logout`). |
| Autorisation | Règles par route dans `SecurityConfig` : sans connexion, seulement `GET /api/hikes` et `GET /api/hikes/{id}` (randonnées OPEN ou FULL). `HIKE_LEADER` crée ; `HIKE_LEADER` ou `ADMIN` annule ; `HIKER` s'inscrit ; `/api/admin/**` réservé à `ADMIN`. Le domaine revérifie (organisateur assigné, administrateur). Les rôles sont relus à chaque requête. |
| Confidentialité | La liste des participants d'une randonnée n'est renvoyée qu'à son organisateur et aux administrateurs ; les autres ne voient que leur propre inscription. Les réponses d'erreur ne contiennent ni trace ni détail interne. |
| Météo (Open-Meteo) | `OpenMeteoWeatherAdapter` implémente `WeatherPort` (délais de 4 s). Toute erreur devient `WeatherServiceUnavailableException` ; la façade de notification envoie alors le rappel sans alerte météo. L'adresse est modifiable à chaud depuis la page Administration ou par la variable `CARHMS_WEATHER_BASE_URL`. |
| Courriel | `SmtpEmailService` implémente `EmailService` (Mailpit). Un échec d'envoi marque la notification `FAILED` sans bloquer le cas d'utilisation. |
| Sentiers CCN | Réplique GeoJSON de 8 sentiers du parc de la Gatineau, chargée dans la table `trails` au démarrage. |
| Planificateur | `HikeMaintenanceScheduler` toutes les 5 minutes : fermeture des randonnées dont la date limite est passée (UC02), rappels J-1 (UC09). Mêmes commandes accessibles par les boutons de la page Administration. |
