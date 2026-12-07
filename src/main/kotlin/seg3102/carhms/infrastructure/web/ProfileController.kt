package seg3102.carhms.infrastructure.web

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import seg3102.carhms.application.dtos.queries.AccountViewDto
import seg3102.carhms.application.dtos.queries.HikeSummaryDto
import seg3102.carhms.application.dtos.queries.MyRegistrationDto
import seg3102.carhms.application.dtos.queries.UpdateHikerProfileDto
import seg3102.carhms.application.usecases.AccountView
import seg3102.carhms.application.usecases.ConsultHikes
import seg3102.carhms.application.usecases.UpdateHiker

/** UC07 Mettre à jour son profil, et lectures personnelles (mes inscriptions, mes randonnées organisées). */
@RestController
@RequestMapping("/api/me")
class ProfileController(
    private val accountView: AccountView,
    private val updateHiker: UpdateHiker,
    private val consultHikes: ConsultHikes,
    private val currentUser: CurrentUser
) {
    @GetMapping
    fun me(): AccountViewDto = accountView.me(currentUser.id())

    @PutMapping
    fun update(@RequestBody body: ProfileRequest): AccountViewDto {
        val id = currentUser.id()
        updateHiker.updateHikerProfile(
            UpdateHikerProfileDto(
                hikerId = id,
                firstName = body.firstName.trim(),
                lastName = body.lastName.trim(),
                phone = body.phone.trim(),
                homeAddress = body.homeAddress.trim(),
                emergencyContactName = body.emergencyContactName.trim(),
                emergencyContactPhone = body.emergencyContactPhone.trim(),
                skillLevel = body.skillLevel
            )
        )
        return accountView.me(id)
    }

    @GetMapping("/registrations")
    fun registrations(): List<MyRegistrationDto> = consultHikes.mine(currentUser.id())

    @GetMapping("/hikes")
    fun organized(): List<HikeSummaryDto> = consultHikes.manageable(currentUser.id())
}
