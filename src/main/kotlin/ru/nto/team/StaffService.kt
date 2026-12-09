package ru.nto.team

import org.springframework.stereotype.Service

private val codeRegex = Regex("[A-Za-z0-9]{4}")

@Service
class StaffService(
    private val staffRepository: StaffRepository
) {
    fun profile(code: String): ProfileDto {
        if (!codeRegex.matches(code)) {
            throw ApiException(400, "Invalid code format")
        }

        return ProfileDto((staffRepository.findByCode(code) ?: throw ApiException(401, "Unauthorized")).fullName)
    }
}
