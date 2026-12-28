package io.github.johndoe3141.cinedex.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.johndoe3141.cinedex.R
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.data.UserPreferences
import io.github.johndoe3141.cinedex.data.auth.AuthUiState
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.ui.detail.CollectionDetailScreen
import io.github.johndoe3141.cinedex.ui.detail.EpisodeDetailScreen
import io.github.johndoe3141.cinedex.ui.detail.FullCreditsScreen
import io.github.johndoe3141.cinedex.ui.detail.PersonCreditsScreen
import io.github.johndoe3141.cinedex.ui.detail.PersonDetailScreen
import io.github.johndoe3141.cinedex.ui.detail.ReviewsScreen
import io.github.johndoe3141.cinedex.ui.detail.SeasonDetailScreen
import io.github.johndoe3141.cinedex.ui.detail.TitleDetailScreen
import io.github.johndoe3141.cinedex.ui.lists.ListDetailScreen
import io.github.johndoe3141.cinedex.ui.lists.ListsScreen
import io.github.johndoe3141.cinedex.ui.search.SearchScreen
import io.github.johndoe3141.cinedex.ui.search.SearchViewModel
import io.github.johndoe3141.cinedex.ui.settings.SettingsScreen

private enum class TopLevelTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    SEARCH("search", R.string.tab_search, Icons.Default.Search),
    LISTS("lists", R.string.tab_lists, Icons.Default.Bookmarks),
    SETTINGS("settings", R.string.tab_settings, Icons.Default.Settings)
}

/**
 * Defines every screen ("route") in CineDex and how the user moves between them.
 */
@Composable
fun TmdbApp(
    repository: TmdbRepository,
    userPreferences: UserPreferences,
    authUiState: AuthUiState,
    onLanguageChange: (String) -> Unit,
    onSignInClick: () -> Unit,
    onCompleteSignInClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val settings by userPreferences.settings.collectAsStateWithLifecycle()

    val showBottomBar = TopLevelTab.entries.any { it.route == currentRoute }

    // Clicking the CineDex badge from any screen clears stacked detail screens and returns Home.
    val navigateHome: () -> Unit = {
        navController.navigate(TopLevelTab.SEARCH.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = false
            }
            launchSingleTop = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelTab.entries.forEach { tab ->
                        val label = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelTab.SEARCH.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopLevelTab.SEARCH.route) {
                val searchViewModel: SearchViewModel = viewModel(
                    factory = SearchViewModel.provideFactory(
                        repository = repository,
                        settingsFlow = userPreferences.settings
                    )
                )
                SearchScreen(
                    viewModel = searchViewModel,
                    onResultClick = { item ->
                        when (item.mediaType) {
                            MediaType.PERSON -> navController.navigate("person/${item.id}")
                            MediaType.MOVIE, MediaType.TV -> {
                                navController.navigate("title/${item.mediaType.name}/${item.id}")
                            }
                        }
                    },
                    onHomeClick = navigateHome
                )
            }

            composable(TopLevelTab.LISTS.route) {
                ListsScreen(
                    repository = repository,
                    authUiState = authUiState,
                    onSignInClick = onSignInClick,
                    onCompleteSignInClick = onCompleteSignInClick,
                    onSignOutClick = onSignOutClick,
                    onListClick = { listId ->
                        navController.navigate("lists/$listId")
                    },
                    onTitleClick = { titleId, mediaType ->
                        navController.navigate("title/${mediaType.name}/$titleId")
                    },
                    onEpisodeClick = { tvId, seasonNumber, episodeNumber ->
                        navController.navigate("tv/$tvId/season/$seasonNumber/episode/$episodeNumber")
                    },
                    onHomeClick = navigateHome
                )
            }

            composable(
                route = "lists/{listId}",
                arguments = listOf(
                    navArgument("listId") { type = NavType.IntType }
                )
            ) { entry ->
                val listId = entry.arguments?.getInt("listId") ?: 0

                ListDetailScreen(
                    listId = listId,
                    repository = repository,
                    onBackClick = { navController.popBackStack() },
                    onHomeClick = navigateHome,
                    onTitleClick = { titleId, mediaType ->
                        navController.navigate("title/${mediaType.name}/$titleId")
                    },
                    onListDeleted = { navController.popBackStack() }
                )
            }

            composable(TopLevelTab.SETTINGS.route) {
                SettingsScreen(
                    settings = settings,
                    repository = repository,
                    authUiState = authUiState,
                    onSignInClick = onSignInClick,
                    onSignOutClick = onSignOutClick,
                    onThemeModeChange = userPreferences::setThemeMode,
                    onLanguageChange = onLanguageChange,
                    onRegionChange = userPreferences::setRegionOverride,
                    onIncludeAdultChange = userPreferences::setIncludeAdult,
                    onHomeClick = navigateHome
                )
            }

            composable(
                route = "title/{mediaType}/{id}",
                arguments = listOf(
                    navArgument("mediaType") { type = NavType.StringType },
                    navArgument("id") { type = NavType.IntType }
                )
            ) { entry ->
                val mediaTypeName = entry.arguments?.getString("mediaType") ?: MediaType.MOVIE.name
                val mediaType = runCatching { MediaType.valueOf(mediaTypeName) }
                    .getOrDefault(MediaType.MOVIE)
                val id = entry.arguments?.getInt("id") ?: 0

                TitleDetailScreen(
                    titleId = id,
                    mediaType = mediaType,
                    repository = repository,
                    authState = authUiState.authState,
                    onSignInClick = onSignInClick,
                    onBackClick = { navController.popBackStack() },
                    onHomeClick = navigateHome,
                    onPersonClick = { personId ->
                        navController.navigate("person/$personId")
                    },
                    onFullCreditsClick = {
                        navController.navigate("title/${mediaType.name}/$id/credits")
                    },
                    onAllReviewsClick = {
                        navController.navigate("title/${mediaType.name}/$id/reviews")
                    },
                    onSeasonClick = { seasonNumber ->
                        navController.navigate("tv/$id/season/$seasonNumber")
                    },
                    onTitleClick = { recId, recType ->
                        navController.navigate("title/${recType.name}/$recId")
                    },
                    onCollectionClick = { collectionId ->
                        navController.navigate("collection/$collectionId")
                    }
                )
            }

            composable(
                route = "collection/{collectionId}",
                arguments = listOf(
                    navArgument("collectionId") { type = NavType.IntType }
                )
            ) { entry ->
                val collectionId = entry.arguments?.getInt("collectionId") ?: 0

                CollectionDetailScreen(
                    collectionId = collectionId,
                    repository = repository,
                    onBackClick = { navController.popBackStack() },
                    onHomeClick = navigateHome,
                    onTitleClick = { movieId, mediaType ->
                        navController.navigate("title/${mediaType.name}/$movieId")
                    }
                )
            }

            composable(
                route = "title/{mediaType}/{id}/reviews",
                arguments = listOf(
                    navArgument("mediaType") { type = NavType.StringType },
                    navArgument("id") { type = NavType.IntType }
                )
            ) { entry ->
                val mediaTypeName = entry.arguments?.getString("mediaType") ?: MediaType.MOVIE.name
                val mediaType = runCatching { MediaType.valueOf(mediaTypeName) }
                    .getOrDefault(MediaType.MOVIE)
                val id = entry.arguments?.getInt("id") ?: 0

                ReviewsScreen(
                    titleId = id,
                    mediaType = mediaType,
                    repository = repository,
                    onBackClick = { navController.popBackStack() },
                    onHomeClick = navigateHome
                )
            }

            composable(
                route = "title/{mediaType}/{id}/credits",
                arguments = listOf(
                    navArgument("mediaType") { type = NavType.StringType },
                    navArgument("id") { type = NavType.IntType }
                )
            ) { entry ->
                val mediaTypeName = entry.arguments?.getString("mediaType") ?: MediaType.MOVIE.name
                val mediaType = runCatching { MediaType.valueOf(mediaTypeName) }
                    .getOrDefault(MediaType.MOVIE)
                val id = entry.arguments?.getInt("id") ?: 0

                FullCreditsScreen(
                    creditsKey = "title-${mediaType.name}-$id",
                    loadCredits = { repository.getTitleCredits(id, mediaType) },
                    onBackClick = { navController.popBackStack() },
                    onHomeClick = navigateHome,
                    onPersonClick = { personId ->
                        navController.navigate("person/$personId")
                    }
                )
            }

            composable(
                route = "tv/{tvId}/season/{seasonNumber}",
                arguments = listOf(
                    navArgument("tvId") { type = NavType.IntType },
                    navArgument("seasonNumber") { type = NavType.IntType }
                )
            ) { entry ->
                val tvId = entry.arguments?.getInt("tvId") ?: 0
                val seasonNumber = entry.arguments?.getInt("seasonNumber") ?: 1

                SeasonDetailScreen(
                    tvId = tvId,
                    seasonNumber = seasonNumber,
                    repository = repository,
                    onBackClick = { navController.popBackStack() },
                    onHomeClick = navigateHome,
                    onEpisodeClick = { episodeNumber ->
                        navController.navigate("tv/$tvId/season/$seasonNumber/episode/$episodeNumber")
                    }
                )
            }

            composable(
                route = "tv/{tvId}/season/{seasonNumber}/episode/{episodeNumber}",
                arguments = listOf(
                    navArgument("tvId") { type = NavType.IntType },
                    navArgument("seasonNumber") { type = NavType.IntType },
                    navArgument("episodeNumber") { type = NavType.IntType }
                )
            ) { entry ->
                val tvId = entry.arguments?.getInt("tvId") ?: 0
                val seasonNumber = entry.arguments?.getInt("seasonNumber") ?: 1
                val episodeNumber = entry.arguments?.getInt("episodeNumber") ?: 1

                EpisodeDetailScreen(
                    tvId = tvId,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    repository = repository,
                    authState = authUiState.authState,
                    onSignInClick = onSignInClick,
                    onBackClick = { navController.popBackStack() },
                    onHomeClick = navigateHome,
                    onPersonClick = { personId ->
                        navController.navigate("person/$personId")
                    },
                    onFullCreditsClick = {
                        navController.navigate("tv/$tvId/season/$seasonNumber/episode/$episodeNumber/credits")
                    }
                )
            }

            composable(
                route = "tv/{tvId}/season/{seasonNumber}/episode/{episodeNumber}/credits",
                arguments = listOf(
                    navArgument("tvId") { type = NavType.IntType },
                    navArgument("seasonNumber") { type = NavType.IntType },
                    navArgument("episodeNumber") { type = NavType.IntType }
                )
            ) { entry ->
                val tvId = entry.arguments?.getInt("tvId") ?: 0
                val seasonNumber = entry.arguments?.getInt("seasonNumber") ?: 1
                val episodeNumber = entry.arguments?.getInt("episodeNumber") ?: 1

                FullCreditsScreen(
                    creditsKey = "episode-$tvId-$seasonNumber-$episodeNumber",
                    loadCredits = { repository.getEpisodeCredits(tvId, seasonNumber, episodeNumber) },
                    onBackClick = { navController.popBackStack() },
                    onHomeClick = navigateHome,
                    onPersonClick = { personId ->
                        navController.navigate("person/$personId")
                    }
                )
            }

            composable(
                route = "person/{id}",
                arguments = listOf(
                    navArgument("id") { type = NavType.IntType }
                )
            ) { entry ->
                val personId = entry.arguments?.getInt("id") ?: 0

                PersonDetailScreen(
                    personId = personId,
                    repository = repository,
                    onBackClick = { navController.popBackStack() },
                    onHomeClick = navigateHome,
                    onTitleClick = { titleId, mediaType ->
                        navController.navigate("title/${mediaType.name}/$titleId")
                    },
                    onAllCreditsClick = {
                        navController.navigate("person/$personId/credits")
                    }
                )
            }

            composable(
                route = "person/{id}/credits",
                arguments = listOf(
                    navArgument("id") { type = NavType.IntType }
                )
            ) { entry ->
                val personId = entry.arguments?.getInt("id") ?: 0

                PersonCreditsScreen(
                    personId = personId,
                    repository = repository,
                    onBackClick = { navController.popBackStack() },
                    onHomeClick = navigateHome,
                    onTitleClick = { titleId, mediaType ->
                        navController.navigate("title/${mediaType.name}/$titleId")
                    }
                )
            }
        }
    }
}
