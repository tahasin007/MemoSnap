package com.android.memosnap.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.android.memosnap.core.screens.Screen
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteScreen
import com.android.memosnap.feature.note.presentation.archivednotes.ArchivedNotesScreen
import com.android.memosnap.feature.note.presentation.categories.CategoriesScreen
import com.android.memosnap.feature.note.presentation.notes.HomeScreen

private const val TRANSITION_MILLIS = 300

/** Screens move a quarter of the width: enough to show the direction without feeling slow. */
private fun quarter(fullOffset: Int) = fullOffset / 4

@Composable
fun MyAppNavHost(navController: NavHostController) {
    val slide: FiniteAnimationSpec<IntOffset> = tween(TRANSITION_MILLIS)
    val fade: FiniteAnimationSpec<Float> = tween(TRANSITION_MILLIS)

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        enterTransition = {
            slideIntoContainer(SlideDirection.Start, slide, ::quarter) + fadeIn(fade)
        },
        exitTransition = {
            slideOutOfContainer(SlideDirection.Start, slide, ::quarter) + fadeOut(fade)
        },
        // Going back reverses the direction.
        popEnterTransition = {
            slideIntoContainer(SlideDirection.End, slide, ::quarter) + fadeIn(fade)
        },
        popExitTransition = {
            slideOutOfContainer(SlideDirection.End, slide, ::quarter) + fadeOut(fade)
        }
    ) {
        composable(Screen.Home.route) { HomeScreen(navController) }
        composable(Screen.ArchivedNotes.route) { ArchivedNotesScreen(navController) }
        composable(Screen.Categories.route) { CategoriesScreen(navController) }
        composable(
            route = Screen.AddEditNote.route + "?noteId={noteId}&noteType={noteType}&createMode={createMode}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.IntType; defaultValue = -1
                },
                navArgument("noteType") {
                    type = NavType.StringType; defaultValue = "REGULAR"
                },
                navArgument("createMode") {
                    type = NavType.StringType; defaultValue = "NOTE"
                }
            )
        ) {
            AddEditNoteScreen(navController)
        }
    }
}
