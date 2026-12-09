package ru.nto.team

import org.springframework.stereotype.Service

@Service
class RequestService(
    private val requestRepository: PassRequestRepository,
    private val staffService: StaffService,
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

    fun details(code: String, id: Long): RequestDetailsDto = throw ApiException(501, "Task not implemented")
    fun create(code: String, body: CreateRequestBody): RequestDetailsDto =
        throw ApiException(501, "Task not implemented")

    fun cancel(code: String, id: Long): RequestDetailsDto = throw ApiException(501, "Task not implemented")
    fun decide(id: Long, body: DecisionBody): RequestDetailsDto = throw ApiException(501, "Task not implemented")
}
