package com.android.memosnap.core.di

import javax.inject.Qualifier

/** A CoroutineScope for work that must outlive the screen that started it. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
