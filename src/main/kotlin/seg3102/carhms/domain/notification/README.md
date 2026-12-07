# Sous-domaine générique : `notification`

Conception : Manassé (Équipe CairnTech) et intégration UC09 avec Anwar.

- **Racine d'agrégat** : `Notification`
- **Objets-valeurs** : `EmailMessage`, `WeatherForecast`, `NotificationType`, `NotificationStatus`
- **Fabrique (interface)** : `NotificationFactory`
- **Dépôt (interface)** : `NotificationRepository`
- **Service de domaine** : `NotificationMessageComposer`
- **Façade** : `NotificationFacade` / `NotificationFacadeImpl`
- **Événements** : `NotificationSent`, `NotificationFailed`, `ReminderSent`

## Hypothèses associées

- **HM06** : chaque notification possède un identifiant `UUID` propre et suit explicitement son statut d'expédition (`PENDING`, `SENT`, `FAILED`).
- **HM08** : les événements `NotificationSent`, `NotificationFailed` et `ReminderSent` ne sont publiés qu'après sauvegarde de l'état dans `NotificationRepository`.
- **HM09** : `hikeId` est facultatif (`0..1`) afin de prendre en charge des notifications qui ne sont pas liées à une randonnée particulière.

## Invariants métier

- **`Notification`** : créée initialement au statut `PENDING` avec `sentAt = null` ; `markAsSent(sentTime)` fait passer le statut à `SENT` et renseigne `sentAt` ; `markAsFailed()` fait passer le statut à `FAILED` sans renseigner `sentAt`.
- **`EmailMessage`** : adresse courriel destinataire valide (contenant `@`), objet non vide et contenu non vide obligatoires.
- **`WeatherForecast`** : `hasWarning()` est vrai si et seulement si `rainExpected` ou `snowExpected` est vrai.
- **Politique météo non bloquante (UC09)** : si `WeatherPort.forecast(...)` lève `WeatherServiceUnavailableException`, le rappel J-1 est tout de même composé et envoyé aux participants confirmés sans avertissement météorologique.

## Décisions de conception

- `Notification` est modélisée comme racine d'agrégat autonome, référençant uniquement `recipientId` et facultativement `hikeId` par `UUID`, afin de découpler le suivi des envois des agrégats `Member` et `Hike`.
- La mise en forme des courriels (confirmations, liste d'attente, repêchage, expiration, annulation, rappel J-1 avec ou sans avertissement météo, alerte de certification, avertissement de niveau) est centralisée dans le service de domaine `NotificationMessageComposer`.
- `NotificationFacadeImpl.dispatchSingle(...)` persiste la notification en `PENDING` avant d'invoquer `EmailService.send(...)`, puis enregistre son passage à `SENT` ou `FAILED` avant d'émettre `NotificationSent` ou `NotificationFailed` ; une erreur d'expédition est ainsi capturée, tracée et n'interrompt pas l'envoi aux autres destinataires d'un rappel.
