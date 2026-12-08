package seg3102.carhms.domain.hike.facade

import seg3102.carhms.application.services.DomainEventPublisher
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.common.EntityNotFoundException
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.events.HikeCancelled
import seg3102.carhms.domain.hike.events.HikeClosed
import seg3102.carhms.domain.hike.events.HikeCreated
import seg3102.carhms.domain.hike.events.HikeFull
import seg3102.carhms.domain.hike.events.HikeReopened
import seg3102.carhms.domain.hike.events.HikeSuspendedNoLeader
import seg3102.carhms.domain.hike.events.RegistrationCancelled
import seg3102.carhms.domain.hike.events.RegistrationConfirmed
import seg3102.carhms.domain.hike.events.RegistrationPromoted
import seg3102.carhms.domain.hike.events.RegistrationWaitlistExpired
import seg3102.carhms.domain.hike.events.RegistrationWaitlisted
import seg3102.carhms.domain.hike.factories.HikeFactory
import seg3102.carhms.domain.hike.factories.RegistrationFactory
import seg3102.carhms.domain.hike.repositories.HikeRepository
import seg3102.carhms.domain.hike.services.HikeEligibilityService
import seg3102.carhms.domain.hike.valueobjects.CancelSignUpOutcome
import seg3102.carhms.domain.hike.valueobjects.CancellationReason
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeCatalogItem
import seg3102.carhms.domain.hike.valueobjects.HikeFilter
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.hike.valueobjects.SignUpOutcome
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.member.facade.MemberFacade
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.notification.facade.NotificationFacade
import seg3102.carhms.domain.notification.facade.ReminderDispatchSummary
import seg3102.carhms.domain.trail.facade.TrailFacade
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class HikeFacadeImpl(
    private val hikeRepository: HikeRepository,
    private val hikeFactory: HikeFactory,
    private val registrationFactory: RegistrationFactory,
    private val eligibilityService: HikeEligibilityService,
    private val memberFacade: MemberFacade,
    private val trailFacade: TrailFacade,
    private val identityFacade: IdentityFacade,
    private val notificationFacade: NotificationFacade,
    private val eventPublisher: DomainEventPublisher,
    private val clock: Clock
) : HikeFacade {

    override fun createHike(
        hikeLeaderId: UUID,
        trailIdentifier: String,
        title: String,
        description: String,
        schedule: HikeSchedule,
        capacity: Capacity,
        meetingPoint: MeetingPoint?
    ): UUID {
        val now = LocalDateTime.now(clock)
        val leader = memberFacade.findMember(hikeLeaderId)
        val certification = memberFacade.getLeaderCertification(hikeLeaderId)
        val trail = trailFacade.getTrailByIdentifier(trailIdentifier)

        eligibilityService.validateCreation(
            leader = leader,
            certification = certification,
            trail = trail,
            hikeDate = schedule.startDateTime.toLocalDate()
        )

        val effectiveMeetingPoint = meetingPoint
            ?: MeetingPoint(trail.coordinates.latitude, trail.coordinates.longitude)
        val hike = hikeFactory.create(
            hikeLeaderId = hikeLeaderId,
            trail = trail,
            title = title,
            description = description,
            schedule = schedule,
            capacity = capacity,
            meetingPoint = effectiveMeetingPoint
        )
        hike.initializeAndValidate(now)
        hikeRepository.save(hike)

        eventPublisher.publish(
            HikeCreated(
                hikeId = hike.id,
                trailId = hike.trailId,
                hikeLeaderId = hike.hikeLeaderId,
                startDateTime = hike.schedule.startDateTime,
                occurredAt = now
            )
        )
        return hike.id
    }

    override fun closeHike(hikeId: UUID, actor: String): Boolean {
        val now = LocalDateTime.now(clock)
        val hike = getHike(hikeId)
        val expiredRegistrations = hike.close(actor, now)
        hikeRepository.save(hike)

        eventPublisher.publish(
            HikeClosed(
                hikeId = hike.id,
                closedBy = actor,
                occurredAt = now
            )
        )
        for (expired in expiredRegistrations) {
            eventPublisher.publish(
                RegistrationWaitlistExpired(
                    hikeId = hike.id,
                    registrationId = expired.id,
                    memberId = expired.memberId,
                    occurredAt = now
                )
            )
            val member = memberFacade.findMember(expired.memberId)
            notificationFacade.notifyWaitlistExpired(
                memberId = member.id,
                recipientEmail = member.email,
                hikeId = hike.id,
                hikeTitle = hike.title
            )
        }
        return true
    }

    override fun closeDueHikes(actor: String): List<UUID> {
        val now = LocalDateTime.now(clock)
        val dueHikes = hikeRepository.findOpenHikes()
            .filter { it.schedule.isDeadlinePassed(now) }
        val closedIds = mutableListOf<UUID>()
        for (hike in dueHikes) {
            closeHike(hike.id, actor)
            closedIds.add(hike.id)
        }
        return closedIds
    }

    override fun signUpForHike(hikeId: UUID, memberId: UUID): SignUpOutcome {
        val now = LocalDateTime.now(clock)
        val eligibility = memberFacade.getEligibility(memberId)
        val hike = getHike(hikeId)
        hike.validateSignUp(eligibility, now)

        val initialStatus = if (hike.getAvailablePlaces() > 0) {
            RegistrationStatus.CONFIRMED
        } else {
            RegistrationStatus.WAITLISTED
        }
        val registration = registrationFactory.create(
            memberId = memberId,
            registeredAt = now,
            registrationOrder = hike.nextRegistrationOrder(),
            initialStatus = initialStatus
        )
        val outcome = hike.signUp(registration, now)
        hikeRepository.save(hike)

        if (outcome.registration.status == RegistrationStatus.CONFIRMED) {
            eventPublisher.publish(
                RegistrationConfirmed(
                    hikeId = hike.id,
                    registrationId = outcome.registration.id,
                    memberId = memberId,
                    occurredAt = now
                )
            )
        } else {
            eventPublisher.publish(
                RegistrationWaitlisted(
                    hikeId = hike.id,
                    registrationId = outcome.registration.id,
                    memberId = memberId,
                    waitlistPosition = outcome.waitlistPosition ?: 1,
                    occurredAt = now
                )
            )
        }

        if (outcome.hikeBecameFull) {
            eventPublisher.publish(
                HikeFull(
                    hikeId = hike.id,
                    occurredAt = now
                )
            )
        }

        notificationFacade.notifyConfirmationOrWaitlist(
            memberId = memberId,
            recipientEmail = eligibility.email,
            hikeId = hike.id,
            hikeTitle = hike.title,
            confirmed = outcome.registration.status == RegistrationStatus.CONFIRMED,
            waitlistPosition = outcome.waitlistPosition
        )

        return outcome
    }

    override fun cancelSignUp(hikeId: UUID, memberId: UUID): CancelSignUpOutcome {
        val now = LocalDateTime.now(clock)
        val hike = getHike(hikeId)
        val outcome = hike.cancelSignUp(memberId, now)
        hikeRepository.save(hike)

        eventPublisher.publish(
            RegistrationCancelled(
                hikeId = hike.id,
                registrationId = outcome.cancelledRegistration.id,
                memberId = memberId,
                occurredAt = now
            )
        )

        outcome.promotedRegistration?.let { promoted ->
            eventPublisher.publish(
                RegistrationPromoted(
                    hikeId = hike.id,
                    registrationId = promoted.id,
                    memberId = promoted.memberId,
                    occurredAt = now
                )
            )
            val promotedMember = memberFacade.findMember(promoted.memberId)
            notificationFacade.notifyPromotion(
                memberId = promotedMember.id,
                recipientEmail = promotedMember.email,
                hikeId = hike.id,
                hikeTitle = hike.title
            )
        }

        if (outcome.hikeReopened) {
            eventPublisher.publish(
                HikeReopened(
                    hikeId = hike.id,
                    occurredAt = now
                )
            )
        }

        return outcome
    }

    override fun cancelHike(hikeId: UUID, actorId: UUID, reason: CancellationReason): Boolean {
        val now = LocalDateTime.now(clock)
        val hike = getHike(hikeId)
        val isAdmin = identityFacade.isAdmin(actorId)
        val cancelledRegistrations = hike.cancel(actorId, isAdmin, reason, now)
        hikeRepository.save(hike)

        eventPublisher.publish(
            HikeCancelled(
                hikeId = hike.id,
                cancelledById = actorId,
                reason = reason.description,
                occurredAt = now
            )
        )

        for (reg in cancelledRegistrations) {
            eventPublisher.publish(
                RegistrationCancelled(
                    hikeId = hike.id,
                    registrationId = reg.id,
                    memberId = reg.memberId,
                    reason = reason.description,
                    occurredAt = now
                )
            )
            val member = memberFacade.findMember(reg.memberId)
            notificationFacade.notifyHikeCancellation(
                memberId = member.id,
                recipientEmail = member.email,
                hikeId = hike.id,
                hikeTitle = hike.title,
                reason = reason.description
            )
        }
        return true
    }

    override fun sendHikeReminder(hikeId: UUID): ReminderDispatchSummary {
        val hike = getHike(hikeId)
        val today = LocalDate.now(clock)
        val expectedHikeDate = today.plusDays(1)
        if (hike.schedule.startDateTime.toLocalDate() != expectedHikeDate) {
            throw DomainException("Le rappel ne peut être envoyé qu'à J-1 (la veille de la randonnée).")
        }
        if (hike.status == HikeStatus.CANCELLED || hike.status == HikeStatus.SUSPENDED_NO_LEADER) {
            throw DomainException("Aucun rappel ne peut être envoyé pour une randonnée annulée ou suspendue.")
        }
        return processReminderForHike(hike)
    }

    override fun sendHikeRemindersForDate(date: LocalDate): List<ReminderDispatchSummary> {
        val dueHikes = hikeRepository.findDueForReminder(date)
        return dueHikes.map { processReminderForHike(it) }
    }

    private fun processReminderForHike(hike: Hike): ReminderDispatchSummary {
        val now = LocalDateTime.now(clock)
        val leader = memberFacade.findMember(hike.hikeLeaderId)
        val certification = memberFacade.getLeaderCertification(hike.hikeLeaderId)
        val hikeDate = hike.schedule.startDateTime.toLocalDate()

        if (!eligibilityService.isLeaderCertificationValidOn(leader, certification, hikeDate)) {
            // H07 : suspension SUSPENDED_NO_LEADER et alerte administrateur, rappel normal différé
            hike.suspendNoLeader()
            hikeRepository.save(hike)
            eventPublisher.publish(
                HikeSuspendedNoLeader(
                    hikeId = hike.id,
                    hikeLeaderId = hike.hikeLeaderId,
                    occurredAt = now
                )
            )
            val admin = identityFacade.findFirstAdmin()
            if (admin != null) {
                notificationFacade.alertAdministrator(
                    hikeId = hike.id,
                    hikeTitle = hike.title,
                    leaderName = leader.fullName(),
                    adminId = admin.memberId,
                    adminEmail = admin.email
                )
            }
            return ReminderDispatchSummary(
                hikeId = hike.id,
                emailsSentCount = 0,
                weatherWarningIncluded = false,
                weatherForecastSummary = null
            )
        }

        val trail = trailFacade.getTrail(hike.trailId)
        val participants = hike.getConfirmedParticipants().map { memberId ->
            val member = memberFacade.findMember(memberId)
            member.id to member.email
        }

        val summary = notificationFacade.sendReminder(
            hikeId = hike.id,
            hikeTitle = hike.title,
            trailName = trail.name,
            startDateTime = hike.schedule.startDateTime,
            meetingPoint = hike.meetingPoint,
            participants = participants
        )

        hike.markReminderSent(now)
        hikeRepository.save(hike)
        return summary
    }

    override fun browseHikes(filter: HikeFilter): List<HikeCatalogItem> {
        val matchingTrailIds: Set<UUID>? = filter.trailName
            ?.takeIf { it.isNotBlank() }
            ?.let { trailFacade.findTrailIdsByName(it) }

        val memberSkill: SkillLevel? = filter.connectedMemberId?.let { memberFacade.getSkillLevel(it) }

        val candidates = hikeRepository.findOpenHikes()
            .filter { hike ->
                val matchesTrail = matchingTrailIds == null || matchingTrailIds.contains(hike.trailId)
                val matchesDate = filter.date == null || hike.schedule.startDateTime.toLocalDate() == filter.date
                val matchesDifficulty = filter.difficulty == null || hike.difficulty == filter.difficulty
                val matchesSkill = memberSkill == null || memberSkill.canAttempt(hike.difficulty)
                matchesTrail && matchesDate && matchesDifficulty && matchesSkill
            }
            .sortedBy { it.schedule.startDateTime }

        return candidates.map { hike ->
            val trail = trailFacade.findTrail(hike.trailId)
            val organizer = memberFacade.findMember(hike.hikeLeaderId)
            HikeCatalogItem(
                id = hike.id,
                title = hike.title,
                description = hike.description,
                trailName = trail.name,
                organizerName = organizer.fullName(),
                startDateTime = hike.schedule.startDateTime,
                difficulty = hike.difficulty,
                remainingSeats = hike.getAvailablePlaces(),
                status = hike.status,
                trailId = hike.trailId,
                organizerId = hike.hikeLeaderId,
                registrationDeadline = hike.schedule.registrationDeadline,
                plannedDurationMinutes = hike.schedule.duration.toMinutes().toInt(),
                capacity = hike.capacity.maximumParticipants,
                meetingPointLatitude = hike.meetingPoint.latitude,
                meetingPointLongitude = hike.meetingPoint.longitude,
                trailRoute = trail.routePoints.ifEmpty { listOf(trail.coordinates) },
                trailSector = trail.sector,
                trailSurface = trail.surface,
                parkingInfo = trail.parkingInformation?.description,
                closedBy = hike.closedBy,
                cancellationReason = hike.cancellationReason?.description,
                reminderSentAt = hike.reminderSentAt
            )
        }
    }

    override fun findAllHikes(): List<Hike> =
        hikeRepository.findAll().sortedBy { it.schedule.startDateTime }

    override fun findHikesByTrailInPeriod(trailId: UUID, startDate: LocalDate, endDate: LocalDate): List<Hike> =
        hikeRepository.findAll()
            .filter { hike ->
                val d = hike.schedule.startDateTime.toLocalDate()
                hike.trailId == trailId && !d.isBefore(startDate) && !d.isAfter(endDate)
            }
            .sortedBy { it.schedule.startDateTime }

    override fun warnMemberIfRegisteredAboveLevel(memberId: UUID, newLevel: SkillLevel) {
        val member = memberFacade.findMember(memberId)
        val now = LocalDateTime.now(clock)
        val affectedHikes = hikeRepository.findAll().filter { hike ->
            hike.schedule.startDateTime.isAfter(now) &&
                hike.status != HikeStatus.CANCELLED &&
                hike.status != HikeStatus.COMPLETED &&
                hike.activeRegistrationOf(memberId) != null &&
                !newLevel.canAttempt(hike.difficulty)
        }
        for (hike in affectedHikes) {
            notificationFacade.notifySkillLevelWarning(
                memberId = member.id,
                recipientEmail = member.email,
                hikeId = hike.id,
                hikeTitle = hike.title
            )
        }
    }

    override fun getHike(hikeId: UUID): Hike =
        hikeRepository.findById(hikeId)
            ?: throw EntityNotFoundException("Randonnée introuvable : $hikeId")
}
