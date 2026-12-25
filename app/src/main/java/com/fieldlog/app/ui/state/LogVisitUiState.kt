package com.fieldlog.app.ui.state

import com.fieldlog.app.data.Outcomes

data class LogVisitUiState(
    val shopName: String = "",
    val outcome: String = Outcomes.all.first(),
    val note: String = "",
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
) {
    val shopHasError: Boolean
        get() = errorMessage != null && shopName.isBlank()
}
