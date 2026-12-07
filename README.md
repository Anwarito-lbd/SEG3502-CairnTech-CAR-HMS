# CAR-HMS — Système de gestion des événements de randonnée du Cairn

**Équipe CairnTech (Équipe 12)** — SEG 3502, Automne 2026, Université d'Ottawa  
Membres : **Anwar** (`Anwarito-lbd`, 300254189) et **Manassé** (`mxnsbiaya`, 300268472)

Livrable 3 : application complète (Angular, Spring Boot Kotlin, PostgreSQL) construite autour du domaine et de la couche application du livrable 2.

- Document du livrable 3 : [`docs/livrable3.md`](docs/livrable3.md) · livrable 2 : [`docs/livrable2.md`](docs/livrable2.md)
- Domaine et application : `src/main/kotlin/seg3102/carhms/domain/`, `src/main/kotlin/seg3102/carhms/application/`
- Infrastructure : `src/main/kotlin/seg3102/carhms/infrastructure/` (`persistence`, `security`, `web`, `external`, `scheduling`, `config`, `seed`)
- Interface Angular : `frontend/`
- Contrats Cucumber et ébauches du livrable 2 : `src/test/`

## Compiler et exécuter

### Avec Docker Compose (recommandé)

Prérequis : Docker avec Compose v2.

```bash
docker compose up --build
```

| Service | Adresse |
|---|---|
| Application (interface Angular servie par nginx) | http://localhost:8080 |
| API (accès direct pour les tests) | http://localhost:8081/api |
| Courriels envoyés (Mailpit) | http://localhost:8025 |

Les conteneurs communiquent par leur nom de service sur le réseau interne `carhms` (nginx → `backend:8080`, backend → `db:5432` et `mailpit:1025`). PostgreSQL n'est pas publié sur la machine hôte.

Arrêt : `docker compose down` (les données restent dans le volume `carhms-pg`). Repartir de zéro, avec de nouvelles données de démonstration : `docker compose down -v && docker compose up --build`.

Les heures saisies dans l'interface sont les heures du club (`America/Toronto`).

### Sans Docker (développement)

1. PostgreSQL local avec une base `carhms` (utilisateur et mot de passe `carhms`), ou `SPRING_DATASOURCE_URL` vers une autre base.
2. Facultatif : Mailpit (ou un serveur SMTP) sur le port 1025.
3. Backend : `SERVER_PORT=8081 ./gradlew bootRun`
4. Interface : `cd frontend && npm ci && npm start`, puis http://localhost:4200 (le proxy `/api` vise le port 8081).

### Tests et build

```bash
./gradlew test                          # contrats Cucumber + tests unitaires (Windows : .\gradlew.bat test)
cd frontend && npm ci && npm run build  # build de production de l'interface
```

## Comptes de test

Créés automatiquement au premier démarrage (base vide).

| Rôle | Courriel | Mot de passe |
|---|---|---|
| Administrateur | `admin@cairn.ca` | `Admin2026!` |
| Organisateur de randonnée (certifié, niveau avancé) | `organisateur@cairn.ca` | `Organisateur2026!` |
| Randonneur (Alex, niveau intermédiaire) | `randonneur@cairn.ca` | `Randonneur2026!` |
| Randonneur (Camille, niveau débutant) | `camille@cairn.ca` | `Randonneur2026!` |

## Codes d'invitation

Chaque code est à usage unique et n'est valable que pour le courriel indiqué (page **S'inscrire**, mot de passe d'au moins 8 caractères).

| Code | Courriel à utiliser |
|---|---|
| `CAIRN-DEMO-01` | `nouveau1@cairn.ca` |
| `CAIRN-DEMO-02` | `nouveau2@cairn.ca` |
| `CAIRN-DEMO-03` | `nouveau3@cairn.ca` |
| `CAIRN-MINEUR-01` | `jeune@cairn.ca` (date de naissance de moins de 18 ans : le nom du tuteur légal est obligatoire) |

## Déclencher le planificateur sans attendre

« Fermer une randonnée » (UC02) et « Envoyer un rappel de randonnée » (UC09) sont exécutés par un planificateur du backend toutes les 5 minutes (premier passage 5 minutes après le démarrage). Pour les tester tout de suite, connectez-vous comme **administrateur** et ouvrez **Administration** :

- **Fermer les randonnées échues** : ferme toutes les randonnées OPEN ou FULL dont la date limite d'inscription est passée (même passe que le planificateur). Les inscrits en liste d'attente passent à « attente expirée » et reçoivent un courriel.
- **Envoyer les rappels J-1** : envoie le rappel des randonnées de demain qui ne l'ont pas encore reçu.
- Sur chaque ligne du tableau des randonnées, **Fermer** et **Rappel** visent une seule randonnée. Les règles du domaine s'appliquent : la date limite doit être passée pour fermer ; le rappel n'est possible que la veille de la randonnée, une seule fois.

Données préparées au premier démarrage :

- « Sentier Lauriault (inscriptions bientôt closes) » : date limite 2 minutes après le premier démarrage, une place, Alex confirmé et Camille en liste d'attente → à fermer.
- « Lever du jour au Belvédère Champlain » : a lieu le lendemain du premier démarrage → rappel J-1.
- Un autre jour, l'organisateur peut créer une randonnée qui commence demain (rappel) ou dont la date limite est dans quelques minutes (fermeture).

Équivalents HTTP (session administrateur) :

```bash
curl -c cookies.txt -H 'Content-Type: application/json' \
  -d '{"email":"admin@cairn.ca","password":"Admin2026!"}' http://localhost:8080/api/auth/login
curl -b cookies.txt -X POST http://localhost:8080/api/admin/maintenance/close-due
curl -b cookies.txt -X POST http://localhost:8080/api/admin/maintenance/send-reminders
curl -b cookies.txt -X POST http://localhost:8080/api/admin/hikes/<id>/close
curl -b cookies.txt -X POST http://localhost:8080/api/admin/hikes/<id>/reminder
```

Pour accélérer le planificateur lui-même : `CARHMS_SCHEDULER_INITIAL_DELAY_MS=15000` et `CARHMS_SCHEDULER_DELAY_MS=15000` (dans `docker-compose.yml`), puis redémarrer le backend.

## Panne du service météo

Le rappel J-1 inclut une alerte si Open-Meteo prévoit de la pluie ou de la neige. Si le service est injoignable, le rappel part quand même, sans alerte météo.

Pour la démontrer :

- page **Administration** : bouton **Simuler une panne** (l'adresse du service devient invalide), puis **Rétablir Open-Meteo** ;
- ou `PUT /api/admin/weather` avec `{"baseUrl":"http://127.0.0.1:9/forecast"}` ;
- ou au démarrage : `CARHMS_WEATHER_BASE_URL=http://meteo.invalid/v1/forecast docker compose up`.

Envoyez ensuite le rappel d'une randonnée de demain et ouvrez le courriel dans Mailpit (http://localhost:8025).

## Carte (bonus)

Le tracé des sentiers provient d'une réplique des données publiées par la CCN (`src/main/resources/ncc/gatineau-trails.geojson`, couche *Paths and Trails*). La carte est affichée par un adaptateur Leaflet/OpenStreetMap dans `frontend/src/app/map/`. À la création d'une randonnée, un clic sur la carte choisit le point de rencontre ; les autres utilisateurs le voient avec le tracé dans le catalogue et la fiche.

Source : https://services2.arcgis.com/WLyMuW006nKOfa5Z/arcgis/rest/services/NCC_Paths_and_Trails/FeatureServer/1
