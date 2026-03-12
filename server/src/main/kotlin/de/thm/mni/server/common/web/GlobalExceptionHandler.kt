package de.thm.mni.server.common.web

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.ConstraintViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.server.ResponseStatusException

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(ResponseStatusException::class)
    fun handleResponseStatus(ex: ResponseStatusException, req: HttpServletRequest): ResponseEntity<ApiError> {
        val status = ex.statusCode
        return ResponseEntity
            .status(status)
            .body(
                ApiError(
                    status = status.value(),
                    error = status.toString(),
                    message = ex.reason ?: "Anfrage konnte nicht verarbeitet werden.",
                    path = req.requestURI
                )
            )
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException, req: HttpServletRequest): ResponseEntity<ApiError> {
        val errors = ex.bindingResult.fieldErrors.map {
            ValidationError(
                field = it.field,
                message = translateValidationMessage(it.field, it.defaultMessage)
            )
        }

        val status = HttpStatus.BAD_REQUEST
        val mainMessage = errors.firstOrNull()?.message ?: "Bitte überprüfen Sie Ihre Eingaben."

        return ResponseEntity
            .status(status)
            .body(
                ApiError(
                    status = status.value(),
                    error = status.toString(),
                    message = mainMessage,
                    path = req.requestURI,
                    validationErrors = errors
                )
            )
    }

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(ex: ConstraintViolationException, req: HttpServletRequest): ResponseEntity<ApiError> {
        val errors = ex.constraintViolations.map {
            val field = it.propertyPath.toString()
            ValidationError(
                field = field,
                message = translateValidationMessage(field, it.message)
            )
        }

        val status = HttpStatus.BAD_REQUEST
        val mainMessage = errors.firstOrNull()?.message ?: "Bitte überprüfen Sie Ihre Eingaben."

        return ResponseEntity
            .status(status)
            .body(
                ApiError(
                    status = status.value(),
                    error = status.toString(),
                    message = mainMessage,
                    path = req.requestURI,
                    validationErrors = errors
                )
            )
    }

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleBadRequest(ex: IllegalArgumentException, req: HttpServletRequest): ResponseEntity<ApiError> {
        val status = HttpStatus.BAD_REQUEST
        return ResponseEntity
            .status(status)
            .body(
                ApiError(
                    status = status.value(),
                    error = status.toString(),
                    message = ex.message ?: "Ungültige Anfrage.",
                    path = req.requestURI
                )
            )
    }

    @ExceptionHandler(IllegalStateException::class)
    fun handleConflict(ex: IllegalStateException, req: HttpServletRequest): ResponseEntity<ApiError> {
        val status = HttpStatus.CONFLICT
        return ResponseEntity
            .status(status)
            .body(
                ApiError(
                    status = status.value(),
                    error = status.toString(),
                    message = ex.message ?: "Aktion konnte im aktuellen Zustand nicht ausgeführt werden.",
                    path = req.requestURI
                )
            )
    }

    @ExceptionHandler(AccessDeniedException::class)
    fun handleForbidden(ex: AccessDeniedException, req: HttpServletRequest): ResponseEntity<ApiError> {
        val status = HttpStatus.FORBIDDEN
        return ResponseEntity
            .status(status)
            .body(
                ApiError(
                    status = status.value(),
                    error = status.toString(),
                    message = "Sie haben keinen Zugriff auf diese Ressource.",
                    path = req.requestURI
                )
            )
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception, req: HttpServletRequest): ResponseEntity<ApiError> {
        val status = HttpStatus.INTERNAL_SERVER_ERROR
        return ResponseEntity
            .status(status)
            .body(
                ApiError(
                    status = status.value(),
                    error = status.toString(),
                    message = "Es ist ein unerwarteter Fehler aufgetreten.",
                    path = req.requestURI
                )
            )
    }

    private fun translateValidationMessage(field: String, originalMessage: String?): String {
        val message = originalMessage ?: return "Bitte überprüfen Sie Ihre Eingaben."

        return when {
            message.contains("must be a valid email", ignoreCase = true) &&
                    field.contains("replyTo", ignoreCase = true) ->
                "Bitte geben Sie bei Reply-To eine gültige E-Mail-Adresse an."

            message.contains("must be a valid email", ignoreCase = true) &&
                    field.contains("to", ignoreCase = true) ->
                "Bitte geben Sie beim Empfänger eine gültige E-Mail-Adresse an."

            message.contains("must be a valid email", ignoreCase = true) &&
                    field.contains("cc", ignoreCase = true) ->
                "Bitte geben Sie bei Cc eine gültige E-Mail-Adresse an."

            message.contains("must be a valid email", ignoreCase = true) &&
                    field.contains("bcc", ignoreCase = true) ->
                "Bitte geben Sie bei Bcc eine gültige E-Mail-Adresse an."

            message.contains("must be a valid email", ignoreCase = true) ->
                "Bitte geben Sie eine gültige E-Mail-Adresse an."

            message.contains("must not be blank", ignoreCase = true) &&
                    field.contains("subject", ignoreCase = true) ->
                "Bitte geben Sie einen Betreff ein."

            message.contains("must not be blank", ignoreCase = true) &&
                    field.contains("content", ignoreCase = true) ->
                "Bitte geben Sie einen Inhalt ein."

            message.contains("must not be blank", ignoreCase = true) ->
                "Dieses Feld darf nicht leer sein."

            else -> message
        }
    }
}