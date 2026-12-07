# language: fr
Fonctionnalité: Annuler une randonnée (Cancel Hike)
  En tant qu'organisateur de la randonnée ou administrateur
  Je veux annuler une randonnée avant son début en indiquant un motif
  Afin de notifier immédiatement tous les participants et clore l'événement

  Contexte:
    Étant donné une randonnée "Boucle du Roi" programmée le "2026-11-05"
    Et que cette randonnée compte 12 inscrits confirmés et 3 en liste d'attente

  Scénario: Annulation par l'organisateur avec notification des participants
    Quand l'organisateur annule la randonnée avec le motif "Conditions de sentier impraticables (verglas)"
    Alors le statut de la randonnée devient "CANCELLED"
    Et toutes les 15 inscriptions (confirmées et liste d'attente) passent au statut "CANCELLED"
    Et un courriel d'annulation est envoyé aux 15 randonneurs précisant le motif "Conditions de sentier impraticables (verglas)"
    Et un événement de domaine "HikeCancelled" est émis

  Scénario: Annulation par un administrateur du club
    Quand un administrateur annule la randonnée avec le motif "Fermeture administrative du parc"
    Alors la randonnée est annulée et tous les participants sont notifiés
    Et un événement de domaine "HikeCancelled" est émis

  Scénario: Refus d'annulation par un randonneur non autorisé
    Quand un randonneur non organisateur tente d'annuler la randonnée avec le motif "Empêchement personnel"
    Alors le système refuse l'annulation de la randonnée
    Et la randonnée conserve son statut initial
