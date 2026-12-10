package io.github.mossener.dailyhexagram.reminder

data class ReminderPreferences(
    val morningEnabled: Boolean = false,
    val morningHour: Int = DEFAULT_MORNING_HOUR,
    val morningMinute: Int = DEFAULT_MORNING_MINUTE,
    val eveningEnabled: Boolean = false,
    val eveningHour: Int = DEFAULT_EVENING_HOUR,
    val eveningMinute: Int = DEFAULT_EVENING_MINUTE,
) {
    init {
        require(morningHour in 0..23) { "morningHour must be 0..23, got $morningHour" }
        require(morningMinute in 0..59) { "morningMinute must be 0..59, got $morningMinute" }
        require(eveningHour in 0..23) { "eveningHour must be 0..23, got $eveningHour" }
        require(eveningMinute in 0..59) { "eveningMinute must be 0..59, got $eveningMinute" }
    }

    companion object {
        const val DEFAULT_MORNING_HOUR = 8
        const val DEFAULT_MORNING_MINUTE = 0
        const val DEFAULT_EVENING_HOUR = 21
        const val DEFAULT_EVENING_MINUTE = 0
    }
}
