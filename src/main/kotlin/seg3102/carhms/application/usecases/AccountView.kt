package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.AccountViewDto
import seg3102.carhms.application.dtos.queries.HikerAdminDto
import java.util.UUID

interface AccountView {
    fun me(memberId: UUID): AccountViewDto
}

interface ListHikers {
    fun listHikers(requestedBy: UUID): List<HikerAdminDto>
}
