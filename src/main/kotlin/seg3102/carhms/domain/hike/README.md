# Sous-domaine cœur : `hike`

Conception : Anwar (Équipe CairnTech).

- **Racine d'agrégat** : `Hike`
- **Entité interne** : `Registration`
- **Objets-valeurs** : `HikeSchedule`, `Capacity`, `MeetingPoint`, `CancellationReason`, `HikeStatus`, `RegistrationStatus`, `SignUpOutcome`, `CancelSignUpOutcome`
- **Fabriques (interfaces)** : `HikeFactory`, `RegistrationFactory`
- **Dépôt (interface)** : `HikeRepository`
- **Service de domaine** : `HikeEligibilityService`
- **Façade** : `HikeFacade` / `HikeFacadeImpl`
- **Événements** : `HikeCreated`, `HikeClosed`, `RegistrationWaitlistExpired`, `RegistrationConfirmed`, `RegistrationWaitlisted`, `HikeFull`, `RegistrationCancelled`, `RegistrationPromoted`, `HikeReopened`, `HikeCancelled`, `HikeSuspendedNoLeader`
