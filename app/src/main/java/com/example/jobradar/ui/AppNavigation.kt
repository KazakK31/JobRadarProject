package com.example.jobradar.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.jobradar.Language
import com.example.jobradar.R
import com.example.jobradar.feature.ARG_VACANCY_ID
import com.example.jobradar.feature.AppViewModelFactory
import com.example.jobradar.feature.ConnectionViewModel
import com.example.jobradar.feature.applications.ApplicationsScreen
import com.example.jobradar.feature.applications.ApplicationsViewModel
import com.example.jobradar.feature.applications.FavoritesScreen
import com.example.jobradar.feature.auth.AuthScreen
import com.example.jobradar.feature.auth.AuthViewModel
import com.example.jobradar.feature.auth.Session
import com.example.jobradar.feature.details.DetailsScreen
import com.example.jobradar.feature.details.DetailsViewModel
import com.example.jobradar.feature.profile.ProfileActions
import com.example.jobradar.feature.profile.ProfileScreen
import com.example.jobradar.feature.profile.ProfileViewModel
import com.example.jobradar.feature.search.SearchActions
import com.example.jobradar.feature.search.SearchScreen
import com.example.jobradar.feature.search.SearchViewModel
import com.example.jobradar.model.Vacancy

private enum class Tab(val route: String, @StringRes val title: Int, val icon: ImageVector) {
    SEARCH("search", R.string.tab_search, Icons.Filled.Search),
    FAVORITES("favorites", R.string.tab_favorites, Icons.Filled.Favorite),
    APPLICATIONS("applications", R.string.tab_applications, Icons.Filled.Email),
    PROFILE("profile", R.string.tab_profile, Icons.Filled.Person),
}

private const val DETAILS = "details"

/** Решает, что показать: экран входа или само приложение. */
@Composable
fun AppRoot(language: Language, onLanguageChange: (Language) -> Unit) {
    val viewModel: AuthViewModel = viewModel(factory = AppViewModelFactory)
    val session by viewModel.session.collectAsStateWithLifecycle()
    // Создаётся до проверки входа, чтобы после выхода и входа остались те же ViewModel.
    val navController = rememberNavController()

    when (session) {
        Session.LOADING -> Box(Modifier.fillMaxSize().background(Night))
        Session.SIGNED_OUT -> {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            StatusBarIcons(areDark = true)
            AuthScreen(
                state = state,
                language = language,
                onLanguageChange = onLanguageChange,
                onLogin = viewModel::login,
                onRegister = viewModel::register,
                onGuest = viewModel::continueAsGuest,
                onEdit = viewModel::clearError,
            )
        }
        Session.ACTIVE -> AppNavigation(navController, language, onLanguageChange)
    }
}

/** На светлой шапке часы и значки телефона должны быть тёмными, на тёмном экране светлыми. */
@Composable
private fun StatusBarIcons(areDark: Boolean) {
    val view = LocalView.current
    val window = (LocalContext.current as Activity).window
    SideEffect {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = areDark
    }
}

/** На телефоне вкладки снизу, на широком экране (от 600 dp) сбоку. */
@Composable
private fun AppNavigation(
    navController: NavHostController,
    language: Language,
    onLanguageChange: (Language) -> Unit,
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route
    // На странице вакансии внизу стоит кнопка «Откликнуться», вкладки там не нужны.
    val showTabs = Tab.entries.any { it.route == currentRoute }
    val connection: ConnectionViewModel = viewModel(factory = AppViewModelFactory)
    val isOnline by connection.isOnline.collectAsStateWithLifecycle()
    StatusBarIcons(areDark = currentRoute == null || currentRoute == Tab.SEARCH.route)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        Scaffold(
            // Сверху отступ не нужен: шапка сама заходит под строку состояния.
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
            ),
            bottomBar = {
                Column {
                    if (!isOnline && showTabs) OfflineBar(isLowest = isWide)
                    if (!isWide && showTabs) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Tab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = { navController.openTab(tab) },
                                    icon = { Icon(tab.icon, contentDescription = null) },
                                    label = { Text(stringResource(tab.title)) },
                                )
                            }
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
                if (isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        // Остальные отступы уже добавил Scaffold.
                        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top),
                    ) {
                        Tab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = { navController.openTab(tab) },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(stringResource(tab.title)) },
                            )
                        }
                    }
                }
                Screens(navController, language, onLanguageChange, isOnline, Modifier.weight(1f))
            }
        }
    }
}

/** Видна на всех вкладках, пока нет интернета. */
@Composable
private fun OfflineBar(isLowest: Boolean) {
    Text(
        text = stringResource(R.string.offline_mode),
        style = MaterialTheme.typography.labelMedium,
        color = Ink,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(Lemon)
            .then(if (isLowest) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Здесь экраны соединяются со своими ViewModel. */
@Composable
private fun Screens(
    navController: NavHostController,
    language: Language,
    onLanguageChange: (Language) -> Unit,
    isOnline: Boolean,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val openDetails = { id: String ->
        // В id есть символы «/» и «:», поэтому его нужно закодировать.
        navController.navigate("$DETAILS/${Uri.encode(id)}") { launchSingleTop = true }
    }

    // Всегда свежее значение, но без пересоздания всей навигации при смене сети.
    val isOnlineNow by rememberUpdatedState(isOnline)

    // Открываем сайт, отклик отмечается сразу, этап потом можно поменять.
    // Без интернета сайт не откроется, поэтому вакансия ждёт в «Избранном».
    val respond = { vacancy: Vacancy, onSent: () -> Unit, onPostponed: () -> Unit ->
        val hasSite = vacancy.url.isNotEmpty()
        if (hasSite && !isOnlineNow) {
            onPostponed()
            Toast.makeText(context, R.string.respond_offline, Toast.LENGTH_LONG).show()
        } else if (!hasSite || openSite(context, vacancy.url)) {
            onSent()
            Toast.makeText(context, R.string.respond_marked, Toast.LENGTH_LONG).show()
        }
    }

    NavHost(navController, startDestination = Tab.SEARCH.route, modifier = modifier) {
        composable(Tab.SEARCH.route) {
            val viewModel: SearchViewModel = viewModel(factory = AppViewModelFactory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            SearchScreen(
                state = state,
                language = language,
                actions = SearchActions(
                    onTextChange = viewModel::onTextChange,
                    onSearchDone = viewModel::rememberSearch,
                    onClearHistory = viewModel::clearHistory,
                    onFilterChange = viewModel::onFilterChange,
                    onSourceChange = viewModel::onSourceChange,
                    onRefresh = viewModel::refresh,
                    onLoadMore = viewModel::loadMore,
                    onVacancyClick = { id ->
                        viewModel.rememberSearch()
                        openDetails(id)
                    },
                    onFavoriteClick = viewModel::onFavoriteClick,
                    onRespond = { item ->
                        val id = item.vacancy.id
                        respond(
                            item.vacancy,
                            { viewModel.onRespond(id) },
                            { viewModel.saveForLater(id) },
                        )
                    },
                    onProfileClick = { navController.openTab(Tab.PROFILE) },
                    onLanguageChange = onLanguageChange,
                ),
            )
        }
        composable(Tab.FAVORITES.route) {
            val viewModel: ApplicationsViewModel = viewModel(factory = AppViewModelFactory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            FavoritesScreen(
                state = state,
                onVacancyClick = openDetails,
                onRemove = viewModel::removeFavorite,
                // Вакансия уже в избранном, поэтому без интернета сохранять нечего.
                onRespond = { item ->
                    respond(item.vacancy, { viewModel.onRespond(item.vacancy.id) }, {})
                },
            )
        }
        composable(Tab.APPLICATIONS.route) {
            val viewModel: ApplicationsViewModel = viewModel(factory = AppViewModelFactory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            ApplicationsScreen(state, viewModel::select, openDetails)
        }
        composable(Tab.PROFILE.route) {
            val viewModel: ProfileViewModel = viewModel(factory = AppViewModelFactory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            // После входа человек должен увидеть поиск, а не профиль.
            val leave = { action: () -> Unit ->
                navController.popBackStack(Tab.SEARCH.route, inclusive = false)
                action()
            }
            ProfileScreen(
                state = state,
                language = language,
                actions = ProfileActions(
                    onLanguageChange = onLanguageChange,
                    onSourceClick = viewModel::setSource,
                    onNotificationsChange = viewModel::setNotificationsOn,
                    onCheckNow = {
                        viewModel.checkNow()
                        Toast.makeText(context, R.string.check_started, Toast.LENGTH_SHORT).show()
                    },
                    onSaveProfile = viewModel::saveProfile,
                    onSignInClick = { leave(viewModel::logout) },
                    onLogout = { leave(viewModel::logout) },
                    onDeleteAccount = { leave(viewModel::deleteAccount) },
                ),
            )
        }
        composable("$DETAILS/{$ARG_VACANCY_ID}") {
            val viewModel: DetailsViewModel = viewModel(factory = AppViewModelFactory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            DetailsScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onStatusClick = viewModel::setStatus,
                onSaveNote = viewModel::saveNote,
                onRemove = viewModel::removeApplication,
                onRespond = { respond(it, viewModel::respond, viewModel::saveForLater) },
            )
        }
    }
}

/** Вкладки не копятся в стеке, а каждая помнит своё состояние. */
private fun NavHostController.openTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Возвращает false, если открыть ссылку нечем. */
private fun openSite(context: Context, url: String): Boolean {
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        true
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.no_browser, Toast.LENGTH_SHORT).show()
        false
    }
}
