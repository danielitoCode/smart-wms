package com.tecnotactil.smartwms.feature.auth.data.mapper

import com.tecnotactil.smartwms.feature.auth.data.dto.UserDto
import com.tecnotactil.smartwms.feature.auth.domain.entity.User

object AuthMapper {
    fun toUser(dto: UserDto): User {
        val warehouseIds =
            dto.warehouseIds.ifEmpty {
                listOfNotNull(dto.warehouseId)
            }
        return User(
            userId = dto.userId,
            username = dto.username,
            fullName = dto.fullName,
            role = dto.role,
            warehouseId = dto.warehouseId ?: warehouseIds.firstOrNull(),
            warehouseIds = warehouseIds,
            allowedFunctions = dto.allowedFunctions,
            isActive = dto.isActive,
            requirePacking = dto.requirePacking,
        )
    }
}
