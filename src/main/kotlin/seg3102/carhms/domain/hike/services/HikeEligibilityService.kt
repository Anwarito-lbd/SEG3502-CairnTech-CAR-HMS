package seg3102.carhms.domain.hike.services

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.trail.entities.Trail
import java.time.LocalDate

class HikeEligibilityService {

    fun validateCreation(
        leader: Member,
        certification: LeaderCertification?,
        trail: Trail,
        hikeDate: LocalDate
    ) {
        if (!leader.isActive()) {
            throw DomainException("L'adhésion de l'organisateur doit être active pour créer une randonnée.")
        }
        if (certification == null) {
            throw DomainException("L'organisateur doit posséder une certification de chef de randonnée.")
        }
        if (!certification.isValidOn(hikeDate)) {
            throw DomainException(
                "La certification de l'organisateur (${certification.certificationNumber}) sera expirée ou non valide à la date prévue ($hikeDate)."
            )
        }
        if (!trail.hikingAllowed) {
            throw DomainException("La randonnée pédestre n'est pas autorisée sur le sentier « ${trail.name} ».")
        }
        if (!trail.isOpenOn(hikeDate)) {
            throw DomainException("Le sentier « ${trail.name} » est fermé hors saison à la date prévue ($hikeDate).")
        }
        if (!certification.maximumLevel.canLead(trail.difficulty)) {
            throw DomainException(
                "La difficulté du sentier (${trail.difficulty}) dépasse le niveau certifié de l'organisateur (${certification.maximumLevel})."
            )
        }
    }

    fun isLeaderCertificationValidOn(leader: Member, certification: LeaderCertification?, hikeDate: LocalDate): Boolean =
        leader.isActive() && certification != null && certification.isValidOn(hikeDate)
}
