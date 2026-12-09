package ru.nto.team

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

class ApiException(val status: Int, message: String) : RuntimeException(message)

class ApiExceptions(val status: Int, val errors: Map<String, String>) : RuntimeException()

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(ApiException::class)
    fun unfinished(error: ApiException): ResponseEntity<Map<String, String>> =
        ResponseEntity.status(error.status).body(mapOf("error" to error.message!!))

    @ExceptionHandler(ApiExceptions::class)
    fun validation(error: ApiExceptions): ResponseEntity<Map<String, Map<String, String>>> =
        ResponseEntity.status(error.status).body(mapOf("errors" to error.errors))
}
