# CAR-HMS — Système de gestion des événements de randonnée du Cairn

**Équipe CairnTech (Équipe 12)** — SEG 3502, Automne 2026, Université d'Ottawa  
Membres : **Anwar** (`Anwarito-lbd`, 300254189) et **Manassé** (`mxnsbiaya`, 300268472)

## Livrable 2 : Modélisation et implémentation du domaine

Ce dépôt contient :
- **Document du livrable 2** : [`docs/livrable2.md`](docs/livrable2.md) (conception tactique DDD d'Anwar et Manassé : hypothèses et décisions, diagrammes de classes UML Mermaid par sous-domaine, diagrammes de séquence niveaux 1 et 2 pour UC01 à UC09, déclaration d'utilisation de l'IA générative et références).
- **Modèle du domaine Kotlin** : `src/main/kotlin/seg3102/carhms/domain/` (`hike`, `trail`, `member`, `identity`, `notification`, `common`) avec entités, objets-valeurs, événements de domaine, interfaces de fabriques et de dépôts, services de domaine et façades.
- **Couche application** : `src/main/kotlin/seg3102/carhms/application/` (`dtos`, `services`, `usecases` et `usecases/implementation`).
- **Contrats exécutables Cucumber et stubs** : `src/test/resources/seg3102/carhms/contracts/*.feature`, `src/test/kotlin/seg3102/carhms/contracts/steps/`, `src/test/kotlin/seg3102/carhms/stubs/`.
- **Bonus TDD & intégration continue** : `.github/workflows/contrats.yml` (déclenchement manuel `workflow_dispatch` uniquement, avec délai d'expiration).

## Exécution des contrats

```bash
./gradlew test
```

Sous Windows :

```powershell
.\gradlew.bat test
```
