package seg3x02.carhms.infrastructure.web

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.HandlerInterceptor
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import org.springframework.web.servlet.resource.NoResourceFoundException
import seg3x02.carhms.application.dtos.queries.AddressCreateDto
import seg3x02.carhms.application.dtos.queries.EmergencyContactCreateDto
import seg3x02.carhms.application.usecases.UseCaseOutcome
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/** Corps d'une réponse d'erreur. */
data class ApiError(val message: String)

data class IdResponse(val id: UUID)

data class CountResponse(val processed: Int)

/** Réponse 422 avec la raison du refus donnée par la commande d'application. */
fun refused(default: String): ResponseEntity<Any> =
    ResponseEntity.unprocessableEntity().body(ApiError(UseCaseOutcome.lastRefusalReason() ?: default))

fun forbidden(): ResponseEntity<Any> = ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiError("Accès refusé"))

fun notFound(): ResponseEntity<Any> = ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError("Introuvable"))

// ----------------------- Requêtes (sans identifiant d'utilisateur : il vient de la session) -----------------------

data class LoginRequest(val email: String, val password: String)

data class HikeCreateRequest(
    val trailId: UUID,
    val title: String,
    val description: String = "",
    val startDateTime: LocalDateTime,
    val expectedDurationMinutes: Int,
    val registrationDeadline: LocalDateTime,
    val capacity: Int,
    val meetingPointLatitude: Double? = null,
    val meetingPointLongitude: Double? = null
)

data class CancelHikeRequest(val reason: String = "")

data class ProfileUpdateRequest(
    val firstName: String,
    val lastName: String,
    val phone: String,
    val address: AddressCreateDto,
    val emergencyContact: EmergencyContactCreateDto,
    val newPassword: String? = null
)

data class AdminHikerUpdateRequest(val membershipStatus: String? = null, val skillLevel: String? = null)

data class CertificationRequest(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: String
)

data class InvitationCodeRequest(val code: String? = null)

// ----------------------- Configuration Web -----------------------

@Configuration
class WebConfig : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(object : HandlerInterceptor {
            override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
                UseCaseOutcome.clear()
                return true
            }
        })
    }
}

@RestControllerAdvice
class ApiExceptionHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(HttpMessageNotReadableException::class, MethodArgumentTypeMismatchException::class, MissingServletRequestParameterException::class)
    fun badRequest(e: Exception) = ResponseEntity.badRequest().body(ApiError("Données invalides ou incomplètes"))

    @ExceptionHandler(NoResourceFoundException::class)
    fun noResource(e: NoResourceFoundException) = ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError("Introuvable"))

    @ExceptionHandler(Exception::class)
    fun unexpected(e: Exception): ResponseEntity<ApiError> {
        log.error("Erreur inattendue", e)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiError("Erreur interne du serveur"))
    }
}
