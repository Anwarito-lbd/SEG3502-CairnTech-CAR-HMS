# CAR-HMS — Système de gestion des événements de randonnée du Cairn

**Équipe CairnTech (Équipe 12)** — SEG 3502, Automne 2026, Université d'Ottawa  
Membres : **Anwar Issaoui** (`Anwarito-lbd`, `300463845`) et **Manassé Biaya** (`mxnsbiaya`, `300421324`)

---

## Aperçu des livrables

- **Livrable 2 (Modélisation et implémentation du domaine)** : [`docs/livrable2.md`](docs/livrable2.md)
- **Livrable 3 (Infrastructure, système complet et bonus Carte de randonnée)** : [`docs/livrable3.md`](docs/livrable3.md)
- **Vidéo de démonstration (Livrable 3)** : https://youtu.be/YKtwgmTj_00?si=X0LV1f4yZyMla9HA

L'application complète respecte les principes de **Clean Architecture** :
- `src/main/kotlin/seg3102/carhms/domain/` : modèle tactique DDD pur (agrégats, entités, objets-valeurs, événements, interfaces de fabriques et dépôts, services de domaine, façades — zéro dépendance Spring/JPA).
- `src/main/kotlin/seg3102/carhms/application/` : cas d'utilisation UC01 à UC12, DTOs et ports de services externes (`EmailService`, `WeatherPort`, `NccTrailPort`, `PasswordHasher`, `TokenService`, `DomainEventPublisher`).
- `src/main/kotlin/seg3102/carhms/infrastructure/` : persistance Spring Data JPA / PostgreSQL, sécurité Spring Security (JWT stateless + révocation au `signOut` + hachage `BCrypt`), adaptateurs externes (Open-Meteo, Mailpit SMTP, ArcGIS CCN avec réplique locale), planificateur `@Scheduled`, contrôleurs REST (appelant exclusivement les commandes `application.usecases`).
- `frontend/` : application monopage **Angular 20 + TypeScript** avec adaptateur cartographique isolé (`MapProviderAdapter` → `LeafletMapAdapter` + OpenStreetMap) pour visualiser l'itinéraire des sentiers CCN et sélectionner/consulter le point de rencontre sur la carte (**Bonus +15 %**).

---

## 1. Exécution avec Docker Compose (recommandé)

Prérequis : **Docker Desktop** (ou Docker Engine + Docker Compose v2).

À la racine du dépôt :

```bash
docker compose up --build
```

Une fois les 4 conteneurs démarrés :
- **Interface Web Angular (CAR-HMS)** : http://localhost:4200
- **API Backend Spring Boot** : http://localhost:8080/api/health
- **Boîte de réception des courriels (Mailpit Web UI)** : http://localhost:8025
- **Base de données PostgreSQL 16** : `localhost:5432` (base `carhms`, utilisateur `carhms`)

Pour arrêter l'environnement :

```bash
docker compose down
```

---

## 2. Compilation, exécution des contrats Cucumber et mode local (sans Docker)

### Exécuter tous les contrats Cucumber et tests unitaires / d'intégration
Les ébauches (*stubs*) du livrable 2 sont conservées dans `src/test/kotlin/seg3102/carhms/stubs/` et tous les contrats s'exécutent via :

```bash
./gradlew test
```
*(Sous Windows PowerShell : `.\gradlew.bat test`)*

### Démarrer en mode développement local (H2 en mémoire + proxy Angular)
1. **Terminal 1 — Backend Spring Boot (JDK 21)** :
   ```bash
   ./gradlew bootRun
   ```
2. **Terminal 2 — Frontend Angular (Node.js 20+)** :
   ```bash
   cd frontend
   npm install
   npm start
   ```
   Ouvrir ensuite http://localhost:4200.

---

## 3. Comptes de test préconfigurés

Au démarrage, `DemoDataSeeder` initialise automatiquement les sentiers CCN (avec leurs tracés GPS réels) et les comptes suivants :

| Rôle dans le club | Nom | Courriel | Mot de passe | Niveau / Particularité |
|---|---|---|---|---|
| **Administrateur** (+ chef certifié) | Ava Kami | `admin@cairn.ca` | `Admin2026!` | `ADMIN`, `HIKE_LEADER`, `HIKER` — certifiée `EXPERT` |
| **Organisateur de randonnée** | Éric Tremblay | `organisateur@cairn.ca` | `Orga2026!` | `HIKE_LEADER`, `HIKER` — certifié `ADVANCED` (valide) |
| **Organisateur (certif. expirée)** | Luc Bouchard | `chef.expire@cairn.ca` | `Orga2026!` | Certification expirée (illustre la suspension J-1 `SUSPENDED_NO_LEADER`) |
| **Randonneuse (débutante)** | Alice Dupont | `randonneur@cairn.ca` | `Hiker2026!` | `HIKER` — niveau `BEGINNER` (`D ≤ L + 1`) |
| **Randonneur (intermédiaire)** | Bob Martin | `bob@cairn.ca` | `Hiker2026!` | `HIKER` — niveau `INTERMEDIATE` |
| **Randonneuse (avancée)** | Chloé Lavoie | `chloe@cairn.ca` | `Hiker2026!` | `HIKER` — niveau `ADVANCED` |

---

## 4. Codes d'invitation pour enregistrer un nouveau randonneur (UC06)

Chaque code d'invitation est à usage unique et lié à l'adresse courriel indiquée :

| Code d'invitation | Courriel associé | Cas de test recommandé |
|---|---|---|
| `CAIRN-2026-NEW1` | `nouveau.membre@cairn.ca` | Enregistrement d'un nouveau randonneur majeur |
| `CAIRN-2026-NEW2` | `sophie.roy@cairn.ca` | Second code majeur disponible |
| `CAIRN-2026-MINOR` | `leo.mineur@cairn.ca` | Enregistrement d'un randonneur mineur (< 18 ans, tuteur légal requis) |

> L'administrateur (`admin@cairn.ca`) peut également créer de nouveaux codes d'invitation à tout moment depuis **Administration → Codes d'invitation & Sync CCN**.

---

## 5. Déclencher « Fermer une randonnée » (UC02) et « Envoyer un rappel » (UC09) sans attendre

En production, le composant `HikeLifecycleScheduler` exécute automatiquement :
- **UC02 (Fermeture à l'échéance)** toutes les 15 minutes (`0 */15 * * * *`, fuseau `America/Toronto`).
- **UC09 (Rappel J-1 avec météo)** chaque matin à 08 h 00 (`0 0 8 * * *`, fuseau `America/Toronto`).

**Pour tester immédiatement depuis l'interface utilisateur sans attendre l'échéance :**
1. Connectez-vous en tant qu'administrateur (`admin@cairn.ca` / `Admin2026!`).
2. Ouvrez **Administration → Planificateurs & Actions (UC02 / UC09)**.
3. Cliquez sur :
   - **« Exécuter UC02 — Fermer les randonnées échues »** : ferme immédiatement la randonnée de démonstration *« Tourbière de la Mer Bleue (échéance atteinte — UC02) »*, fait passer sa liste d'attente à `WAITLIST_EXPIRED` et envoie l'avis d'expiration dans Mailpit (`http://localhost:8025`).
   - **« Exécuter UC09 — Envoyer les rappels J-1 »** : traite immédiatement les sorties prévues le lendemain (*« Sortie de demain — Sentier des Loups »* → interroge Open-Meteo et envoie les courriels aux participants confirmés ; *« Ruines Carbide-Willson »* → détecte la certification expirée du chef, passe la sortie à `SUSPENDED_NO_LEADER` et alerte l'administrateur).

---

## 6. Tester la résilience lorsque le service météorologique est injoignable

Pour démontrer l'attribut de qualité *« L'indisponibilité d'un service externe ne doit pas empêcher le fonctionnement du système »*, redirigez l'URL météo vers un hôte invalide :

```bash
WEATHER_API_URL=http://meteo-injoignable.invalid docker compose up -d backend
```
*(Sous PowerShell : `$env:WEATHER_API_URL="http://meteo-injoignable.invalid"; docker compose up -d backend`)*

Déclenchez ensuite **UC09 — Envoyer les rappels J-1** dans l'interface d'administration : l'adaptateur `OpenMeteoWeatherAdapter` lève `WeatherServiceUnavailableException`, le domaine intercepte la panne de façon non bloquante et **expédie quand même les courriels de rappel aux participants confirmés** (consultables dans Mailpit sur http://localhost:8025), simplement sans bloc d'avertissement météo.
