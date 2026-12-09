package ru.nto.team

import org.springframework.stereotype.Service

@Service
class StaffService(
    private val staffRepository: StaffRepository
) {
    fun profile(code: String): ProfileDto {
        if (!Constants.staffCodeRegex.matches(code)) {
            throw ApiException(400, "Invalid code format")
        }

        return ProfileDto((staffRepository.findByCode(code) ?: throw ApiException(401, "Unauthorized")).fullName)
    }

    fun getStaff(code: String): Staff {
        if (!Constants.staffCodeRegex.matches(code)) {
            throw ApiException(400, "Invalid code format")
        }

        return staffRepository.findByCode(code) ?: throw ApiException(401, "Unauthorized")
    }
}
