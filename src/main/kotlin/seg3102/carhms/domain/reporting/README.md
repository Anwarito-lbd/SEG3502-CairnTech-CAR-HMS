# Sous-domaine de support : `reporting`

Conception & mise en œuvre Livrable 3 : Manassé (Équipe CairnTech).

Ajouté au Livrable 3 pour le cas d'utilisation **UC12 — Générer un rapport d'utilisation des sentiers** (réservé aux administrateurs).

- **Objets-valeurs** : `DateRange`, `TrailUsageReport`
- **Service de domaine** : `TrailUsageCalculator`
- **Façade** : `ReportingFacade` / `ReportingFacadeImpl`

## Hypothèses et invariants métier

- **Contrôle d'accès administrateur** : `ReportingFacadeImpl.generateTrailUsageReport` vérifie `IdentityFacade.isAdmin(requestedBy)` avant toute consultation et lève une `DomainException` pour tout autre rôle (défense en profondeur en complément de Spring Security `hasRole("ADMIN")` sur `/api/reports/**`).
- **Validité de la période (`DateRange`)** : `endDate` ne peut pas précéder `startDate` ; l'appartenance d'une randonnée à la période est évaluée sur l'intervalle fermé `[startDate, endDate]`.
- **Calcul des statistiques (HL3-06)** : `TrailUsageCalculator` isole les randonnées correspondant au sentier ciblé (`trail.id`) et à la période demandée, ventile les compteurs par statut (`OPEN`/`FULL`/`CLOSED`, `COMPLETED`, `CANCELLED`, `SUSPENDED_NO_LEADER`), et totalise dans `totalParticipantsCount` exclusivement les inscriptions `CONFIRMED` des randonnées **non annulées**.
- **Résolution flexible du sentier** : `TrailFacade.getTrailByIdentifier` accepte indifféremment l'`UUID` interne, le code CCN (`nccId`, ex. `NCC-GP-62`) ou le nom exact du sentier, et lève `EntityNotFoundException` (`404 Not Found`) s'il est introuvable.
