package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.VegasHamViewModel
import com.example.ui.screens.ClubResourcesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PropagationScreen
import com.example.ui.screens.RepeaterDirectoryScreen
import com.example.ui.screens.RepeaterMapScreen
import com.example.ui.theme.VegasHamTheme

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_REPEATERS = "repeaters"
const val ROUTE_MAP = "repeater_map"
const val ROUTE_PROPAGATION = "propagation"
const val ROUTE_RESOURCES = "resources"

private data class NavDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val NAV_ITEMS =
  listOf(
    NavDestination(
      route = ROUTE_DASHBOARD,
      label = "Dashboard",
      selectedIcon = Icons.Filled.Dashboard,
      unselectedIcon = Icons.Outlined.Dashboard,
      testTag = "nav_dashboard",
    ),
    NavDestination(
      route = ROUTE_REPEATERS,
      label = "Repeaters",
      selectedIcon = Icons.Filled.CellTower,
      unselectedIcon = Icons.Outlined.CellTower,
      testTag = "nav_repeaters",
    ),
    NavDestination(
      route = ROUTE_MAP,
      label = "Map",
      selectedIcon = Icons.Filled.Map,
      unselectedIcon = Icons.Outlined.Map,
      testTag = "nav_map",
    ),
    NavDestination(
      route = ROUTE_PROPAGATION,
      label = "HF Prop",
      selectedIcon = Icons.Filled.Waves,
      unselectedIcon = Icons.Outlined.Waves,
      testTag = "nav_propagation",
    ),
    NavDestination(
      route = ROUTE_RESOURCES,
      label = "Club",
      selectedIcon = Icons.Filled.Info,
      unselectedIcon = Icons.Outlined.Info,
      testTag = "nav_resources",
    ),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { VegasHamRadioApp() }
  }
}

@Composable
fun VegasHamRadioApp(viewModel: VegasHamViewModel = viewModel()) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val nowInstant by viewModel.nowInstant.collectAsStateWithLifecycle()
  val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
  val w7rptState by viewModel.w7rptState.collectAsStateWithLifecycle()
  val solarWeather by viewModel.solarWeather.collectAsStateWithLifecycle()
  val propagation by viewModel.propagation.collectAsStateWithLifecycle()
  val nextNet by viewModel.nextNetCountdown.collectAsStateWithLifecycle()
  val allRepeaters by viewModel.allRepeaters.collectAsStateWithLifecycle()
  val filteredRepeaters by viewModel.filteredRepeaters.collectAsStateWithLifecycle()
  val repeaterFilter by viewModel.repeaterFilter.collectAsStateWithLifecycle()
  val repeaterMetadata by viewModel.repeaterMetadata.collectAsStateWithLifecycle()
  val selectedMapRepeater by viewModel.selectedMapRepeater.collectAsStateWithLifecycle()
  val clubResources by viewModel.clubResources.collectAsStateWithLifecycle()
  val qrzQuery by viewModel.qrzQuery.collectAsStateWithLifecycle()
  val qrzResult by viewModel.qrzResult.collectAsStateWithLifecycle()
  val isQrzLoading by viewModel.isQrzLoading.collectAsStateWithLifecycle()
  val recentCallsigns by viewModel.recentCallsigns.collectAsStateWithLifecycle()

  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

  fun navigateTo(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  VegasHamTheme(themeMode = settings.themeMode) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 600.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
          if (!useNavRail) {
            NavigationBar {
              NAV_ITEMS.forEach { item ->
                val selected = currentRoute == item.route
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTo(item.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = item.label,
                    )
                  },
                  label = { Text(item.label) },
                  modifier = Modifier.testTag(item.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (useNavRail) {
            NavigationRail {
              NAV_ITEMS.forEach { item ->
                val selected = currentRoute == item.route
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateTo(item.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = item.label,
                    )
                  },
                  label = { Text(item.label) },
                  modifier = Modifier.testTag(item.testTag),
                )
              }
            }
          }

          NavHost(
            navController = navController,
            startDestination = ROUTE_DASHBOARD,
            modifier = Modifier.weight(1f).fillMaxSize(),
          ) {
            composable(ROUTE_DASHBOARD) {
              DashboardScreen(
                settings = settings,
                nowInstant = nowInstant,
                isRefreshing = isRefreshing,
                w7rptState = w7rptState,
                nextNet = nextNet,
                propagation = propagation,
                solarWeather = solarWeather,
                qrzQuery = qrzQuery,
                onQrzQueryChange = viewModel::updateQrzQuery,
                onQrzSearch = viewModel::performQrzLookup,
                recentCallsigns = recentCallsigns,
                onClearRecentCallsigns = viewModel::clearRecentCallsigns,
                qrzResult = qrzResult,
                onDismissQrzResult = viewModel::dismissQrzResult,
                isQrzLoading = isQrzLoading,
                onRefreshAll = viewModel::refreshAll,
                onToggleTheme = viewModel::updateThemeMode,
                onSaveSettings = viewModel::updateOperatorSettings,
                onNavigateToPropagation = { navigateTo(ROUTE_PROPAGATION) },
                onNavigateToResources = { navigateTo(ROUTE_RESOURCES) },
              )
            }

            composable(ROUTE_REPEATERS) {
              RepeaterDirectoryScreen(
                repeaters = filteredRepeaters,
                allRepeaters = allRepeaters,
                filterState = repeaterFilter,
                metadata = repeaterMetadata,
                timezoneId = settings.timezoneId,
                onSearchChange = viewModel::updateRepeaterSearch,
                onBandSelect = viewModel::updateRepeaterBand,
                onModeSelect = viewModel::updateRepeaterMode,
                onLocationSelect = viewModel::updateRepeaterLocation,
                onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
                onToggleFavorite = viewModel::toggleRepeaterFavorite,
                onRefresh = viewModel::refreshRepeatersOnly,
                onOpenOnMap = { site ->
                  viewModel.selectMapRepeater(site)
                  navigateTo(ROUTE_MAP)
                },
              )
            }

            composable(ROUTE_MAP) {
              RepeaterMapScreen(
                repeaters = allRepeaters,
                selectedRepeater = selectedMapRepeater,
                userGridSquare = settings.gridSquare,
                onSelectRepeater = viewModel::selectMapRepeater,
              )
            }

            composable(ROUTE_PROPAGATION) {
              PropagationScreen(
                propagation = propagation,
                solarWeather = solarWeather,
                gridSquare = settings.gridSquare,
                timezoneId = settings.timezoneId,
                onRefresh = viewModel::refreshPropagationOnly,
              )
            }

            composable(ROUTE_RESOURCES) {
              ClubResourcesScreen(
                resources = clubResources,
                timezoneId = settings.timezoneId,
                onRefresh = viewModel::refreshClubResourcesOnly,
              )
            }
          }
        }
      }
    }
  }
}
