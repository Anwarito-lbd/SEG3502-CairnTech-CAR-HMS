package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.RegisterHikerDto
import java.util.UUID

interface RegisterHiker {
    fun registerHiker(command: RegisterHikerDto): UUID
}
