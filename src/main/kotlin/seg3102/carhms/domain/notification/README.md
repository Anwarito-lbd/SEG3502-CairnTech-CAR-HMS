# Sous-domaine générique : `notification`

Conception : Manassé (Équipe CairnTech) et intégration UC09 avec Anwar.

- **Racine d'agrégat** : `Notification`
- **Objets-valeurs** : `EmailMessage`, `WeatherForecast`, `NotificationType`, `NotificationStatus`
- **Fabrique (interface)** : `NotificationFactory`
- **Dépôt (interface)** : `NotificationRepository`
- **Service de domaine** : `NotificationMessageComposer`
- **Façade** : `NotificationFacade` / `NotificationFacadeImpl`
- **Événements** : `NotificationSent`, `NotificationFailed`, `ReminderSent`
