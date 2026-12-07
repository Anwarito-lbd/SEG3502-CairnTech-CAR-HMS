# language: fr
Fonctionnalité: Envoyer un rappel de randonnée (Send Hike Reminder)
  En tant que système automatisé du club
  Je veux envoyer un courriel de rappel 24 heures avant le début de la randonnée avec les prévisions météo
  Afin de préparer au mieux les participants et prévenir les risques météo

  Contexte:
    Étant donné une randonnée "Tour du Belvédère" planifiée le "2026-10-25 à 09:00"
    Et que la date actuelle est "2026-10-24" (J-1)
    Et que 8 randonneurs ont une inscription confirmée

  Scénario: Envoi de rappel avec avertissement météorologique (pluie prévue)
    Étant donné que le service météo prévoit "Pluie modérée" au point de départ du sentier
    Quand le système déclenche l'envoi des rappels
    Alors un courriel est envoyé aux 8 randonneurs confirmés
    Et le courriel rappelle la date, l'heure, le sentier et le point de rassemblement
    Et le courriel inclut un encadré d'avertissement météorologique de pluie
    Et un événement de domaine "ReminderSent" est émis

  Scénario: Envoi de rappel en cas d'indisponibilité du service météo
    Étant donné que le service météorologique externe est indisponible (erreur réseau)
    Quand le système déclenche l'envoi des rappels
    Alors les 8 courriels de rappel sont tout de même expédiés aux participants
    Et les courriels ne contiennent pas d'avertissement météo
    Et un événement de domaine "ReminderSent" est émis

  Scénario: Suspension de la randonnée si la certification du chef est invalide à J-1
    Étant donné que la certification de l'organisateur de la randonnée est expirée avant le "2026-10-25"
    Quand le système déclenche l'envoi des rappels
    Alors le statut de la randonnée bascule à "SUSPENDED_NO_LEADER"
    Et aucun courriel de rappel normal n'est envoyé aux participants
    Et un événement de domaine "HikeSuspendedNoLeader" est émis
    Et une alerte administrative est envoyée par courriel
