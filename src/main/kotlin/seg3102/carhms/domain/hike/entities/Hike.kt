package seg3102.carhms.domain.hike.entities

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.valueobjects.CancelSignUpOutcome
import seg3102.carhms.domain.hike.valueobjects.CancellationReason
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.hike.valueobjects.SignUpOutcome
import seg3102.carhms.domain.member.valueobjects.MemberEligibility
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDateTime
import java.util.UUID

class Hike(
    val id: UUID,
    val trailId: UUID,
    val hikeLeaderId: UUID,
    val title: String,
    val description: String,
    val difficulty: DifficultyLevel,
    val schedule: HikeSchedule,
    val capacity: Capacity,
    val meetingPoint: MeetingPoint,
    status: HikeStatus = HikeStatus.OPEN,
    closedBy: String? = null,
    cancelledById: UUID? = null,
    cancellationReason: CancellationReason? = null,
    initialRegistrations: List<Registration> = emptyList(),
    reminderSentAt: LocalDateTime? = null
) {
    var status: HikeStatus = status
        private set

    var closedBy: String? = closedBy
        private set

    var cancelledById: UUID? = cancelledById
        private set

    var cancellationReason: CancellationReason? = cancellationReason
        private set

    var reminderSentAt: LocalDateTime? = reminderSentAt
        private set

    private val _registrations: MutableList<Registration> = initialRegistrations.toMutableList()
    val registrations: List<Registration> get() = _registrations.toList()

    private var orderCounter: Long = initialRegistrations.maxOfOrNull { it.registrationOrder } ?: 0L

    init {
        if (title.isBlank()) {
            throw DomainException("Le titre de la randonnée est obligatoire.")
        }
        val confirmedCount = _registrations.count { it.status == RegistrationStatus.CONFIRMED }
        if (confirmedCount > capacity.maximumParticipants) {
            throw DomainException("La capacité confirmée de la randonnée est dépassée.")
        }
    }

    fun initializeAndValidate(now: LocalDateTime) {
        if (title.isBlank()) {
            throw DomainException("Le titre de la randonnée est obligatoire.")
        }
        if (!now.isBefore(schedule.registrationDeadline)) {
            throw DomainException("La randonnée doit être créée avant la date limite d'inscription.")
        }
        if (!now.isBefore(schedule.startDateTime)) {
            throw DomainException("La randonnée doit être planifiée dans le futur.")
        }
        status = HikeStatus.OPEN
    }

    fun nextRegistrationOrder(): Long {
        orderCounter += 1
        return orderCounter
    }

    fun validateSignUp(member: MemberEligibility, now: LocalDateTime) {
        if (!member.active) {
            throw DomainException("L'adhésion du randonneur n'est pas active : inscription refusée.")
        }
        if (!member.skillLevel.canAttempt(difficulty)) {
            throw DomainException(
                "La difficulté du sentier ($difficulty) dépasse le niveau autorisé pour le randonneur (${member.skillLevel})."
            )
        }
        if (status != HikeStatus.OPEN && status != HikeStatus.FULL) {
            throw DomainException("Les inscriptions sont fermées pour cette randonnée (statut : $status).")
        }
        if (schedule.isDeadlinePassed(now)) {
            throw DomainException("La date limite d'inscription est dépassée : aucune nouvelle inscription n'est autorisée.")
        }
        if (_registrations.any { it.memberId == member.memberId && it.isActive() }) {
            throw DomainException("Le membre possède déjà une inscription active pour cette randonnée.")
        }
    }

    fun signUp(registration: Registration, now: LocalDateTime): SignUpOutcome {
        if (status != HikeStatus.OPEN && status != HikeStatus.FULL) {
            throw DomainException("Impossible de s'inscrire : la randonnée n'accepte plus d'inscriptions ($status).")
        }
        if (schedule.isDeadlinePassed(now)) {
            throw DomainException("La date limite d'inscription est dépassée.")
        }
        if (_registrations.any { it.memberId == registration.memberId && it.isActive() }) {
            throw DomainException("Le membre possède déjà une inscription active pour cette randonnée.")
        }

        val becameFull: Boolean
        val waitlistPos: Int?

        if (getAvailablePlaces() > 0) {
            if (registration.status != RegistrationStatus.CONFIRMED) {
                registration.confirm()
            }
            _registrations.add(registration)
            if (getAvailablePlaces() == 0 && status == HikeStatus.OPEN) {
                status = HikeStatus.FULL
                becameFull = true
            } else {
                becameFull = false
            }
            waitlistPos = null
        } else {
            _registrations.add(registration)
            becameFull = false
            waitlistPos = getWaitlistPosition(registration.memberId)
        }

        return SignUpOutcome(
            registration = registration,
            waitlistPosition = waitlistPos,
            hikeBecameFull = becameFull
        )
    }

    fun cancelSignUp(memberId: UUID, now: LocalDateTime): CancelSignUpOutcome {
        if (status == HikeStatus.CLOSED || status == HikeStatus.CANCELLED || status == HikeStatus.COMPLETED || status == HikeStatus.SUSPENDED_NO_LEADER) {
            throw DomainException("La randonnée est fermée ou inactive : aucune annulation individuelle n'est acceptée.")
        }
        if (schedule.isDeadlinePassed(now)) {
            throw DomainException("La date limite d'inscription est passée : la randonnée est fermée aux annulations individuelles.")
        }

        val activeReg = _registrations.firstOrNull { it.memberId == memberId && it.isActive() }
            ?: throw DomainException("Aucune inscription active trouvée pour ce membre.")

        val wasConfirmed = activeReg.status == RegistrationStatus.CONFIRMED
        activeReg.cancel()

        var promoted: Registration? = null
        var reopened = false

        if (wasConfirmed) {
            val nextInQueue = waitlistedRegistrations().firstOrNull()
            if (nextInQueue != null) {
                nextInQueue.confirm()
                promoted = nextInQueue
            } else if (status == HikeStatus.FULL && getAvailablePlaces() > 0) {
                status = HikeStatus.OPEN
                reopened = true
            }
        }

        return CancelSignUpOutcome(
            cancelledRegistration = activeReg,
            promotedRegistration = promoted,
            hikeReopened = reopened
        )
    }

    fun close(actor: String, now: LocalDateTime): List<Registration> {
        if (status != HikeStatus.OPEN && status != HikeStatus.FULL) {
            throw DomainException("Seule une randonnée OPEN ou FULL peut être fermée (statut actuel : $status).")
        }
        if (!schedule.isDeadlinePassed(now)) {
            throw DomainException("La date limite d'inscription n'est pas encore atteinte.")
        }
        if (actor.isBlank()) {
            throw DomainException("L'auteur ou le processus déclencheur de la fermeture doit être consigné.")
        }

        status = HikeStatus.CLOSED
        closedBy = actor

        val expired = mutableListOf<Registration>()
        for (reg in waitlistedRegistrations()) {
            reg.expire()
            expired.add(reg)
        }
        return expired
    }

    fun cancel(
        actorId: UUID,
        isAdmin: Boolean,
        reason: CancellationReason,
        now: LocalDateTime
    ): List<Registration> {
        if (actorId != hikeLeaderId && !isAdmin) {
            throw DomainException("Seul l'organisateur assigné ou un administrateur peut annuler cette randonnée.")
        }
        if (status == HikeStatus.CANCELLED || status == HikeStatus.COMPLETED) {
            throw DomainException("Cette randonnée ne peut plus être annulée (statut : $status).")
        }
        if (!now.isBefore(schedule.startDateTime)) {
            throw DomainException("Impossible d'annuler une randonnée déjà commencée.")
        }

        status = HikeStatus.CANCELLED
        cancelledById = actorId
        cancellationReason = reason

        val cancelledRegs = mutableListOf<Registration>()
        // H06 : seules les inscriptions actives (CONFIRMED ou WAITLISTED) sont annulées ; les expirées/annulées restent intactes
        for (reg in _registrations) {
            if (reg.isActive()) {
                reg.cancel()
                cancelledRegs.add(reg)
            }
        }
        return cancelledRegs
    }

    fun suspendNoLeader() {
        if (status == HikeStatus.CANCELLED || status == HikeStatus.COMPLETED) {
            throw DomainException("Impossible de suspendre une randonnée déjà annulée ou terminée.")
        }
        status = HikeStatus.SUSPENDED_NO_LEADER
    }

    fun markReminderSent(now: LocalDateTime) {
        if (status == HikeStatus.CANCELLED || status == HikeStatus.SUSPENDED_NO_LEADER) {
            throw DomainException("Impossible d'envoyer un rappel pour une randonnée annulée ou suspendue.")
        }
        if (reminderSentAt != null) {
            throw DomainException("Le rappel J-1 a déjà été envoyé pour cette randonnée.")
        }
        reminderSentAt = now
    }

    fun getAvailablePlaces(): Int =
        (capacity.maximumParticipants - confirmedRegistrations().size).coerceAtLeast(0)

    fun confirmedRegistrations(): List<Registration> =
        _registrations.filter { it.status == RegistrationStatus.CONFIRMED }

    fun waitlistedRegistrations(): List<Registration> =
        _registrations
            .filter { it.status == RegistrationStatus.WAITLISTED }
            .sortedBy { it.registrationOrder }

    fun getConfirmedParticipants(): List<UUID> =
        confirmedRegistrations().map { it.memberId }

    fun getWaitlistPosition(memberId: UUID): Int? {
        val index = waitlistedRegistrations().indexOfFirst { it.memberId == memberId }
        return if (index >= 0) index + 1 else null
    }

    fun activeRegistrationOf(memberId: UUID): Registration? =
        _registrations.firstOrNull { it.memberId == memberId && it.isActive() }
}
