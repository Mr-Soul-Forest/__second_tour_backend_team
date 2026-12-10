package ru.nto.team

import jakarta.transaction.Transactional
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

@Service
class RequestService(
    private val requestRepository: PassRequestRepository,
    private val staffService: StaffService,
    private val clock: Clock
) {
    fun list(code: String, status: String?): List<RequestListDto> {
        val staffId = requireNotNull(staffService.getStaff(code).id)

        if (status == null) {
            return requestRepository.findAllByHost_IdOrderByValidFromAscIdAsc(staffId).map {
                RequestListDto(
                    requireNotNull(it.id),
                    it.fullName,
                    it.validFrom,
                    it.validTo,
                    it.status
                )
            }
        }

        val statusEnum =
            RequestStatus.entries.firstOrNull { it.name == status } ?: throw ApiException(400, "Invalid status")

        return requestRepository.findAllByHost_IdAndStatusOrderByValidFromAscIdAsc(staffId, statusEnum).map {
            RequestListDto(
                requireNotNull(it.id),
                it.fullName,
                it.validFrom,
                it.validTo,
                it.status
            )
        }
    }

    fun details(code: String, id: Long): RequestDetailsDto {
        val staffId = requireNotNull(staffService.getStaff(code).id)

        val it = (requestRepository.findByIdAndHost_Id(id, staffId) ?: throw ApiException(404, "Request not found"))
        return RequestDetailsDto(
            id = requireNotNull(it.id),
            fullName = it.fullName,
            phone = it.phone,
            organization = it.organization,
            purpose = it.purpose,
            validFrom = it.validFrom,
            validTo = it.validTo,
            status = it.status,
            comment = it.comment,
            createdAt = it.createdAt,
            updatedAt = it.updatedAt
        )
    }

    @Transactional
    fun create(code: String, body: CreateRequestBody): RequestDetailsDto {
        val staff = staffService.getStaff(code)
        val staffId = requireNotNull(staff.id)

        val errors = linkedMapOf<String, String>()

        var name = body.fullName?.trim()
        if (name.isNullOrEmpty()) {
            errors["fullName"] = "отсутствует ФИО"
        } else if (name.length !in 5..150) {
            errors["fullName"] = "неправильный формат ФИО"
        }

        val phone = body.phone?.trim()
        if (phone.isNullOrEmpty()) {
            errors["phone"] = "отсутствует телефон"
        } else if (!Regex("""\+7[0-9]{10}""").matches(phone)) {
            errors["phone"] = "неправильный формат телефона"
        }

        val organization = body.organization?.trim()?.takeIf { it.isNotEmpty()}
        if (!organization.isNullOrEmpty() && organization.length > 150) {
            errors["organization"] = "неправильный формат организации"
        }

        var purpose = body.purpose?.trim()
        if (purpose.isNullOrEmpty()) {
            errors["purpose"] = "отсутствует цель"
        } else if (purpose.length !in 5..200) {
            errors["purpose"] = "неправильный формат цели"
        }

        val dateReg = Regex("""[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}""")

        val validFrom = body.validFrom?.trim()
        var validFromDate = runCatching {
            LocalDateTime.parse(
                validFrom!!, DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss").withResolverStyle(
                    ResolverStyle.STRICT
                )
            )
        }.getOrNull()
        if (validFrom.isNullOrEmpty()) {
            errors["validFrom"] = "отсутствует дата начала доступа"
        } else if (!dateReg.matches(validFrom) || validFromDate == null || validFromDate.isBefore(LocalDateTime.now(clock))) {
            errors["validFrom"] = "неправильный формат даты"
        }

        val validTo = body.validTo?.trim()
        var validToDate = runCatching {
            LocalDateTime.parse(
                validTo!!, DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss").withResolverStyle(
                    ResolverStyle.STRICT
                )
            )
        }.getOrNull()
        if (validTo.isNullOrEmpty()) {
            errors["validTo"] = "отсутствует дата окончания доступа"
        } else if (!dateReg.matches(validTo) || validToDate == null) {
            errors["validTo"] = "неправильный формат даты"
        } else if (
            validFromDate != null && (!validToDate.isAfter(validFromDate) || validToDate.toLocalDate() != validFromDate.toLocalDate())
        ) {
            errors["validTo"] = "неправильный формат даты"
        }

        if (errors.isNotEmpty()) {
            throw ApiExceptions(400, errors)
        }

        if (requestRepository.findAllByHost_IdAndPhoneAndStatusIn(staffId, phone!!, listOf(RequestStatus.PENDING,
                RequestStatus.APPROVED)).any {
                    validFromDate!!.isBefore(it.validTo) && validToDate!!.isAfter(it.validFrom)
            }) {
            throw ApiException(409, "Duplicate request")
        }

        name = requireNotNull(name)
        purpose = requireNotNull(purpose)
        validFromDate = requireNotNull(validFromDate)
        validToDate = requireNotNull(validToDate)

        val savedAt = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)
        val savesRq = requestRepository.save(
            PassRequest(
                host = staff,
                fullName = name,
                phone = phone,
                organization = organization,
                purpose = purpose,
                validFrom = validFromDate,
                validTo = validToDate,
                status = RequestStatus.PENDING,
                comment = null,
                createdAt = savedAt,
                updatedAt = savedAt,
            )
        )

        return RequestDetailsDto(
            id = requireNotNull(savesRq.id),
            fullName = name,
            phone = phone,
            organization = organization,
            purpose = purpose,
            validFrom = validFromDate,
            validTo = validToDate,
            status = RequestStatus.PENDING,
            comment = null,
            createdAt = savedAt,
            updatedAt = savedAt,
        )
    }

    @Transactional
    fun cancel(code: String, id: Long): RequestDetailsDto {
        val staff = staffService.getStaff(code)
        val staffId = requireNotNull(staff.id)

        val pass = requestRepository.findByIdAndHost_Id(id, staffId) ?: throw ApiException(404, "Request not found")
        if (pass.status != RequestStatus.PENDING) {
            throw ApiException(409, "Invalid status transition")
        }

        pass.status = RequestStatus.CANCELLED
        pass.updatedAt = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)
        val it = requestRepository.save(pass)

        return RequestDetailsDto(
            id = requireNotNull(it.id),
            fullName = it.fullName,
            phone = it.phone,
            organization = it.organization,
            purpose = it.purpose,
            validFrom = it.validFrom,
            validTo = it.validTo,
            status = it.status,
            comment = it.comment,
            createdAt = it.createdAt,
            updatedAt = it.updatedAt,
        )
    }

    @Transactional
    fun decide(id: Long, body: DecisionBody): RequestDetailsDto {
        val req = requestRepository.findById(id).orElse(null) ?: throw ApiException(404, "Request not found")
        val status = body.status?.trim()
        val comment = body.comment?.trim()

        val errors = linkedMapOf<String, String>()

        if (status == null || status != RequestStatus.APPROVED.name && status != RequestStatus.REJECTED.name) {
            errors["status"] = "недопустимый статус"
        }
        if (status == RequestStatus.REJECTED.name && (comment == null || comment.length !in 1..500)) {
            errors["comment"] = "неправильный формат комментария"
        }

        if (errors.isNotEmpty()) {
            throw ApiExceptions(400, errors)
        }

        if (req.status != RequestStatus.PENDING) {
            throw ApiException(409, "Invalid status transition")
        }

        req.status = if (status == RequestStatus.APPROVED.name) RequestStatus.APPROVED else RequestStatus.REJECTED
        req.comment = if (req.status == RequestStatus.APPROVED) null else comment
        req.updatedAt = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)

        val it = requestRepository.save(req)
        return RequestDetailsDto(
            id = requireNotNull(it.id),
            fullName = it.fullName,
            phone = it.phone,
            organization = it.organization,
            purpose = it.purpose,
            validFrom = it.validFrom,
            validTo = it.validTo,
            status = it.status,
            comment = it.comment,
            createdAt = it.createdAt,
            updatedAt = it.updatedAt,
        )
    }
}
