package com.android.memosnap.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.memosnap.feature.note.domain.model.DeletedNote
import com.android.memosnap.feature.note.domain.usecase.note.NoteDeletion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UndoDeleteViewModel @Inject constructor(
    private val noteDeletion: NoteDeletion
) : ViewModel() {

    val undoable: StateFlow<DeletedNote?> = noteDeletion.undoable

    fun undo() {
        viewModelScope.launch { noteDeletion.undo() }
    }

    fun dismiss(deleted: DeletedNote) = noteDeletion.dismissUndo(deleted)
}
