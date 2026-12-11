package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.FontsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OverlayEditorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GameHubRtssTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RtssOrange
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.TelemetryRed
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameHubViewModel

private sealed class NavTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  data object Home : NavTab("home", "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard)
  data object Editor : NavTab("editor", "Editor", Icons.Filled.Tune, Icons.Outlined.Tune)
  data object Templates : NavTab("templates", "Templates", Icons.Filled.Layers, Icons.Outlined.Layers)
  data object Fonts : NavTab("fonts", "Fonts", Icons.Filled.FontDownload, Icons.Outlined.FontDownload)
  data object Settings : NavTab("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)

  companion object {
    val items = listOf(Home, Editor, Templates, Fonts, Settings)
  }
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      GameHubRtssTheme {
        GameHubRtssApp()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameHubRtssApp(viewModel: GameHubViewModel = viewModel()) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  val config by viewModel.config.collectAsStateWithLifecycle()
  val presets by viewModel.presets.collectAsStateWithLifecycle()
  val activePresetId by viewModel.activePresetId.collectAsStateWithLifecycle()
  val fonts by viewModel.fonts.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val runtimeState by viewModel.runtimeState.collectAsStateWithLifecycle()
  val selectedElementId by viewModel.selectedElementId.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.messages.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  fun navigateToTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = ObsidianBg,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        TopAppBar(
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = CarbonSurface,
              titleContentColor = Color.White,
            ),
          title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier =
                  Modifier.size(10.dp)
                    .clip(CircleShape)
                    .background(if (runtimeState.isServiceRunning) TelemetryGreen else RtssOrange)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "GAMEHUB RTSS",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
              )
            }
          },
          actions = {
            FilledTonalIconButton(
              onClick = {
                if (runtimeState.isServiceRunning) {
                  viewModel.stopOverlayService()
                } else {
                  viewModel.startOverlayService()
                }
              },
              colors =
                IconButtonDefaults.filledTonalIconButtonColors(
                  containerColor =
                    if (runtimeState.isServiceRunning) TelemetryRed.copy(alpha = 0.2f)
                    else RtssOrange.copy(alpha = 0.2f),
                  contentColor = if (runtimeState.isServiceRunning) TelemetryRed else RtssOrange,
                ),
              modifier = Modifier.padding(end = 8.dp).testTag("topbar_overlay_toggle"),
            ) {
              Icon(
                imageVector =
                  if (runtimeState.isServiceRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription =
                  if (runtimeState.isServiceRunning) "Stop floating overlay"
                  else "Start floating overlay",
              )
            }
          },
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(
            containerColor = CarbonSurface,
            contentColor = Color.White,
          ) {
            NavTab.items.forEach { tab ->
              val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                modifier = Modifier.testTag("nav_${tab.route}"),
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = {
                  Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = RtssOrange,
                    selectedTextColor = RtssOrange,
                    indicatorColor = RtssOrange.copy(alpha = 0.16f),
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                  ),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail) {
          NavigationRail(
            containerColor = CarbonSurface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            Spacer(modifier = Modifier.padding(top = 8.dp))
            NavTab.items.forEach { tab ->
              val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                modifier = Modifier.testTag("rail_${tab.route}"),
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = RtssOrange,
                    selectedTextColor = RtssOrange,
                    indicatorColor = RtssOrange.copy(alpha = 0.16f),
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                  ),
              )
            }
          }
          Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(CarbonBorder))
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = NavTab.Home.route,
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
          ) {
            composable(NavTab.Home.route) {
              HomeScreen(
                viewModel = viewModel,
                config = config,
                presets = presets,
                activePresetId = activePresetId,
                runtimeState = runtimeState,
                settings = settings,
                onNavigateToEditor = { navigateToTab(NavTab.Editor.route) },
                onNavigateToTemplates = { navigateToTab(NavTab.Templates.route) },
              )
            }
            composable(NavTab.Editor.route) {
              OverlayEditorScreen(
                viewModel = viewModel,
                config = config,
                fonts = fonts,
                selectedElementId = selectedElementId,
                settings = settings,
                liveDisplayValues = runtimeState.liveDisplayValues,
                isLiveAnimationEnabled = runtimeState.liveAnimationEnabled,
              )
            }
            composable(NavTab.Templates.route) {
              TemplatesScreen(
                viewModel = viewModel,
                presets = presets,
                activePresetId = activePresetId,
                settings = settings,
              )
            }
            composable(NavTab.Fonts.route) {
              FontsScreen(
                viewModel = viewModel,
                fonts = fonts,
                config = config,
              )
            }
            composable(NavTab.Settings.route) {
              SettingsScreen(
                viewModel = viewModel,
                settings = settings,
              )
            }
          }
        }
      }
    }
  }
}
