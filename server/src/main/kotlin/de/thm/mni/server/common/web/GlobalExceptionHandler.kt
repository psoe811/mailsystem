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
                    message = ex.reason,
                    path = req.requestURI
                )
            )
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException, req: HttpServletRequest): ResponseEntity<ApiError> {
        val errors = ex.bindingResult.fieldErrors.map {
            ValidationError(field = it.field, message = it.defaultMessage)
        }

        val status = HttpStatus.BAD_REQUEST
        return ResponseEntity
            .status(status)
            .body(
                ApiError(
                    status = status.value(),
                    error = status.toString(),
                    message = "Validation failed",
                    path = req.requestURI,
                    validationErrors = errors
                )
            )
    }

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(ex: ConstraintViolationException, req: HttpServletRequest): ResponseEntity<ApiError> {
        val errors = ex.constraintViolations.map {
            ValidationError(
                field = it.propertyPath.toString(),
                message = it.message
            )
        }

        val status = HttpStatus.BAD_REQUEST
        return ResponseEntity
            .status(status)
            .body(
                ApiError(
                    status = status.value(),
                    error = status.toString(),
                    message = "Validation failed",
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
                    message = ex.message,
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
                    message = ex.message,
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
                    message = "Forbidden",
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
                    message = "Unexpected error",
                    path = req.requestURI
                )
            )
    }
}