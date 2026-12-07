package seg3102.carhms.domain.common

open class DomainException(message: String) : RuntimeException(message)

class EntityNotFoundException(message: String) : DomainException(message)
