package com.android.memosnap.core.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The snackbars of the whole app. Every screen shows them in its own Scaffold, which moves its
 * floating button out of their way.
 */
val LocalSnackbarHostState = staticCompositionLocalOf { SnackbarHostState() }
