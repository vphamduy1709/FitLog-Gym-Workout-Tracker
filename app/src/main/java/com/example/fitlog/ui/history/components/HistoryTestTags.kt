package com.example.fitlog.ui.history.components

/** Test tags of the History and Session Detail screens, shared with the Compose UI tests. */
object HistoryTestTags {
    const val LOADING = "history_loading"
    const val EMPTY_STATE = "history_empty_state"
    const val SESSION_LIST = "history_session_list"
    const val DETAIL_LIST = "session_detail_list"
    const val SHARE_BUTTON = "session_detail_share_button"
    const val DELETE_BUTTON = "session_detail_delete_button"
    const val DELETE_CONFIRM_BUTTON = "session_detail_delete_confirm_button"

    fun sessionCard(sessionId: Long): String = "history_session_card_$sessionId"
    fun prBadge(exerciseId: String): String = "session_detail_pr_badge_$exerciseId"
}
