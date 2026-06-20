package com.indianservers.busdriver.utils

import com.indianservers.busdriver.domain.model.SafetyEventType

object SafetyValidationUtils {
    private const val MAX_MESSAGE_LENGTH = 500

    fun validateSafetyEvent(
        isLoggedIn: Boolean,
        hasAssignedBus: Boolean,
        type: SafetyEventType?,
        message: String?
    ): Result<Unit> {
        if (!isLoggedIn) return Result.failure(IllegalStateException("Please login before sending safety event."))
        if (!hasAssignedBus) return Result.failure(IllegalStateException("No bus assigned. Please contact school/admin."))
        if (type == null) return Result.failure(IllegalArgumentException("Select a safety event type."))
        if ((message?.length ?: 0) > MAX_MESSAGE_LENGTH) {
            return Result.failure(IllegalArgumentException("Message must be 500 characters or less."))
        }
        if (type == SafetyEventType.OTHER && message.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Message is required for Other."))
        }
        return Result.success(Unit)
    }
}
