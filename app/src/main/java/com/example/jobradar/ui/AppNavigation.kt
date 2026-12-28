package com.example.jobradar.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.jobradar.R
import com.example.jobradar.Language
import com.example.jobradar.feature.auth.AuthScreen
import com.example.jobradar.feature.auth.AuthViewModel
import com.example.jobradar.feature.auth.Session
import com.example.jobradar.feature.profile.ProfileScreen
import com.example.jobradar.feature.profile.ProfileActions
import com.example.jobradar.feature.profile.ProfileViewModel
import com.example.jobradar.feature.ARG_VACANCY_ID
import com.example.jobradar.feature.AppViewModelFactory
import com.example.jobradar.feature.applications.ApplicationsScreen
import com.example.jobradar.feature.applications.ApplicationsViewModel
import com.example.jobradar.feature.applications.FavoritesScreen
import com.example.jobradar.feature.details.DetailsScreen
import com.example.jobradar.feature.details.DetailsViewModel
import com.example.jobradar.feature.search.SearchScreen
import com.example.jobradar.feature.search.SearchViewModel
import com.example.jobradar.model.VacancyItem

private enum class Tab(
    val route: String,
    @StringRes val title: Int,
    val icon: ImageVector,
) {
    SEARCH("search", R.string.tab_search, Icons.Filled.Search),
    FAVORITES("favorites", R.string.tab_favorites, Icons.Filled.Favorite),
    APPLICATIONS("applications", R.string.tab_applications, Icons.Filled.Email),
    PROFILE("profile", R.string.tab_profile, Icons.Filled.Person),
}

private const val DETAILS = "details"

/** На телефоне вкладки снизу, на широком экране (от 600 dp) сбоку. */
@Composable
fun AppRoot(language: Language, onLanguageChange: (Language) -> Unit) {
    val auth: AuthViewModel = viewModel(factory = AppViewModelFactory)
    val session by auth.session.collectAsStateWithLifecycle()
    val state by auth.uiState.collectAsStateWithLifecycle()
    when (session) {
        Session.LOADING -> LoadingCards(Modifier.fillMaxSize())
        Session.SIGNED_OUT -> AuthScreen(
            state = state,
            language = language,
            onLanguageChange = onLanguageChange,
            onLogin = auth::login,
            onRegister = auth::register,
            onGuest = auth::continueAsGuest,
            onEdit = auth::clearError,
        )
        Session.ACTIVE -> AppNavigation(language, onLanguageChange)
    }
}

@Composable
fun AppNavigation(language: Language, onLanguageChange: (Language) -> Unit) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route

    val showTabs = Tab.entries.any { it.route == currentRoute }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
            ),
            bottomBar = {
                if (!isWide && showTabs) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Tab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = { navController.openTab(tab) },
                                icon = {
                                    Icon(tab.icon, contentDescription = null)
                                },
                                label = {
                                    Text(stringResource(tab.title))
                                },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWide && showTabs) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top,
                        ),
                    ) {
                        Tab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = { navController.openTab(tab) },
                                icon = {
                                    Icon(tab.icon, contentDescription = null)
                                },
                                label = {
                                    Text(stringResource(tab.title))
                                },
                            )
                        }
                    }
                }

                Screens(
                    navController = navController,
                    modifier = Modifier.weight(1f),
                    language = language,
                    onLanguageChange = onLanguageChange,
                )
            }
        }
    }
}

/** Здесь экраны соединяются со своими ViewModel. */
@Composable
private fun Screens(
    navController: NavHostController,
    modifier: Modifier,
    language: Language,
    onLanguageChange: (Language) -> Unit,
) {
    val context = LocalContext.current

    val openDetails = { id: String ->
        navController.navigate("$DETAILS/${Uri.encode(id)}") {
            launchSingleTop = true
        }
    }

    val openVacancy = { item: VacancyItem, onRespond: (String) -> Unit ->
        if (openSite(context, item.vacancy.url)) {
            onRespond(item.vacancy.id)

            Toast.makeText(
                context,
                R.string.respond_marked,
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    NavHost(
        navController = navController,
        startDestination = Tab.SEARCH.route,
        modifier = modifier,
    ) {
        composable(Tab.SEARCH.route) {
            val viewModel: SearchViewModel =
                viewModel(factory = AppViewModelFactory)

            val state by viewModel.uiState.collectAsStateWithLifecycle()

            SearchScreen(
                state = state,
                onTextChange = viewModel::onTextChange,
                onFilterChange = viewModel::onFilterChange,
                onRefresh = viewModel::refresh,
                onLoadMore = viewModel::loadMore,
                onVacancyClick = { id ->
                    viewModel.rememberSearch()
                    openDetails(id)
                },
                language = language,
                onLanguageChange = onLanguageChange,
                onProfileClick = { navController.openTab(Tab.PROFILE) },
                onSearchDone = viewModel::rememberSearch,
                onClearHistory = viewModel::clearHistory,
                onFavoriteClick = viewModel::onFavoriteClick,
                onRespond = {
                    openVacancy(it, viewModel::onRespond)
                },
            )
        }

        composable(Tab.FAVORITES.route) {
            val viewModel: ApplicationsViewModel =
                viewModel(factory = AppViewModelFactory)

            val state by viewModel.uiState.collectAsStateWithLifecycle()

            FavoritesScreen(
                state = state,
                onVacancyClick = openDetails,
                onRemove = viewModel::removeFavorite,
                onRespond = {
                    openVacancy(it, viewModel::onRespond)
                },
            )
        }

        composable(Tab.APPLICATIONS.route) {
            val viewModel: ApplicationsViewModel =
                viewModel(factory = AppViewModelFactory)

            val state by viewModel.uiState.collectAsStateWithLifecycle()

            ApplicationsScreen(
                state,
                viewModel::select,
                openDetails,
            )
        }

        composable(Tab.PROFILE.route) {
            val profile: ProfileViewModel = viewModel(factory = AppViewModelFactory)
            val state by profile.uiState.collectAsStateWithLifecycle()
            ProfileScreen(
                state = state,
                language = language,
                actions = ProfileActions(
                    onLanguageChange = onLanguageChange,
                    onSourceClick = profile::setSource,
                    onNotificationsChange = profile::setNotificationsOn,
                    onCheckNow = { profile.checkNow() },
                    onSaveProfile = profile::saveProfile,
                    onSignInClick = profile::logout,
                    onLogout = profile::logout,
                    onDeleteAccount = profile::deleteAccount,
                ),
            )
        }

        composable(
            route = "$DETAILS/{$ARG_VACANCY_ID}",
            arguments = listOf(
                navArgument(ARG_VACANCY_ID) {
                    type = NavType.StringType
                },
            ),
        ) {
            val viewModel: DetailsViewModel =
                viewModel(factory = AppViewModelFactory)

            val state by viewModel.uiState.collectAsStateWithLifecycle()

            DetailsScreen(
                state = state,
                onBack = {
                    navController.popBackStack()
                },
                onStatusClick = viewModel::setStatus,
                onSaveNote = viewModel::saveNote,
                onRemove = viewModel::removeApplication,
                onRespond = { vacancy ->
                    if (openSite(context, vacancy.url)) {
                        viewModel.respond()
                    }
                },
            )
        }
    }
}

/** Вкладки не копятся в стеке, а каждая помнит своё состояние. */
private fun NavHostController.openTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }

        launchSingleTop = true
        restoreState = true
    }
}

/** Возвращает false, если открыть ссылку нечем. */
private fun openSite(context: Context, url: String): Boolean {
    return try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)),
        )
        true
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(
            context,
            R.string.no_browser,
            Toast.LENGTH_SHORT,
        ).show()
        false
    }
}
