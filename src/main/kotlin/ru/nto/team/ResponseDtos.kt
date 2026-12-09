package ru.nto.team

import java.time.LocalDateTime

class ProfileDto(
    val name: String,
)

class RequestListDto(
    val id: Long,
    val fullName: String,
    val validFrom: LocalDateTime,
    val validTo: LocalDateTime,
    val status: RequestStatus,
)

class RequestDetailsDto
