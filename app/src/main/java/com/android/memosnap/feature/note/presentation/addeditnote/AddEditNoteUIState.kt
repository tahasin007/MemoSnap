package com.android.memosnap.feature.note.presentation.addeditnote

import androidx.annotation.StringRes

data class AddEditNoteUIState(
    val isColorPickerOpen: Boolean = false,
    val openImagePickerOnStart: Boolean = false,
    val focusTitleOnStart: Boolean = false,
    @param:StringRes val userMessage: Int? = null
)
