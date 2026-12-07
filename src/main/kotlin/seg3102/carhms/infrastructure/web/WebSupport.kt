package seg3102.carhms.infrastructure.web

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.common.EntityNotFoundException
import java.util.UUID

data class ErrorBody(val message: String)

class UnauthorizedException(message: String) : RuntimeException(message)

/** Identifiant du membre connecté, lu dans le contexte de sécurité de la session. */
@Component
class CurrentUser {
    fun id(): UUID = optionalId() ?: throw UnauthorizedException("Authentification requise")

    fun optionalId(): UUID? {
        val authentication = SecurityContextHolder.getContext().authentication
        if (authentication == null || !authentication.isAuthenticated || authentication is AnonymousAuthenticationToken) {
            return null
        }
        return runCatching { UUID.fromString(authentication.name) }.getOrNull()
    }
}

@RestControllerAdvice
class ApiExceptionHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(UnauthorizedException::class)
    fun unauthorized(ex: UnauthorizedException): ResponseEntity<ErrorBody> =
        ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ErrorBody(ex.message ?: "Authentification refusée"))

    @ExceptionHandler(EntityNotFoundException::class)
    fun missing(ex: EntityNotFoundException): ResponseEntity<ErrorBody> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorBody(ex.message ?: "Introuvable"))

    @ExceptionHandler(DomainException::class)
    fun domain(ex: DomainException): ResponseEntity<ErrorBody> =
        ResponseEntity.badRequest().body(ErrorBody(ex.message ?: "Règle non respectée"))

    @ExceptionHandler(
        IllegalArgumentException::class,
        HttpMessageNotReadableException::class,
        MissingServletRequestParameterException::class,
        MethodArgumentTypeMismatchException::class
    )
    fun badRequest(ex: Exception): ResponseEntity<ErrorBody> =
        ResponseEntity.badRequest().body(ErrorBody("Requête invalide"))

    @ExceptionHandler(Exception::class)
    fun unexpected(ex: Exception): ResponseEntity<ErrorBody> {
        log.error("Erreur non gérée", ex)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ErrorBody("Erreur interne du serveur"))
    }
}
