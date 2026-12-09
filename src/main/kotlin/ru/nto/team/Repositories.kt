package ru.nto.team

import org.springframework.data.jpa.repository.JpaRepository

interface StaffRepository : JpaRepository<Staff, Long> {
    fun findByCode(code: String): Staff?
}

interface PassRequestRepository : JpaRepository<PassRequest, Long> {
    fun findAllByHost_IdOrderByValidFromAscIdAsc(id: Long): List<PassRequest>
    fun findAllByHost_IdAndStatusOrderByValidFromAscIdAsc(id: Long, status: RequestStatus): List<PassRequest>

    fun findByIdAndHost_Id(id: Long, hostId: Long): PassRequest?

    fun findAllByHost_IdAndPhoneAndStatusIn(host: Long, phone: String, statuses: List<RequestStatus>, ): List<PassRequest>
}
