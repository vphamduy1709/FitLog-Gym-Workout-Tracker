package com.example.fitlog.ui.logger.components

/** Stable test tags for Compose UI tests of the logger screen (TEST-02). */
object LoggerTestTags {
    const val WORKOUT_TITLE = "logger_workout_title"
    const val ADD_EXERCISE_BUTTON = "logger_add_exercise_button"
    const val ELAPSED_TIME = "logger_elapsed_time"
    const val EXERCISE_CARD = "logger_exercise_card"
    const val PR_BADGE = "logger_pr_badge"
    const val NEW_PR_BADGE = "logger_new_pr_badge"
    const val ADD_SET_BUTTON = "logger_add_set_button"
    const val SET_ROW = "logger_set_row"
    const val SET_WEIGHT_INPUT = "logger_set_weight_input"
    const val SET_REPS_INPUT = "logger_set_reps_input"
    const val SET_COMPLETED_CHECKBOX = "logger_set_completed_checkbox"
    const val SET_REMOVE_BUTTON = "logger_set_remove_button"
    const val PICKER_SEARCH_INPUT = "logger_picker_search_input"
    const val PICKER_ITEM = "logger_picker_item"
    const val REST_TIMER_BAR = "logger_rest_timer_bar"
    const val REST_TIMER_REMAINING = "logger_rest_timer_remaining"
    const val REST_ADD_TIME_BUTTON = "logger_rest_add_time_button"
    const val REST_SKIP_BUTTON = "logger_rest_skip_button"
    const val FINISH_WORKOUT_BUTTON = "logger_finish_workout_button"
    const val FINISH_ERROR = "logger_finish_error"

    fun restDurationChip(seconds: Int): String = "logger_rest_duration_chip_$seconds"
}
