package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.ThemeMode
import com.example.data.local.ClonedAppEntity
import com.example.twin.InstalledAppInfo
import com.example.twin.TwinProfileEngine
import com.example.ui.TwinUiEvent
import com.example.ui.TwinViewModel
import com.example.ui.components.CloneConfigSheet
import com.example.ui.components.CustomWebCloneDialog
import com.example.ui.components.PinLockOverlay
import com.example.ui.components.RenameCloneDialog
import com.example.ui.components.SetPinDialog
import com.example.ui.screens.AppCatalogScreen
import com.example.ui.screens.EngineSettingsScreen
import com.example.ui.screens.TwinDashboardScreen
import com.example.ui.screens.WebSandboxScreen
import com.example.ui.theme.TwinSpaceTheme
import kotlinx.coroutines.flow.collectLatest

private object Routes {
    const val TWIN_SPACE = "twin_space"
    const val CATALOG = "catalog"
    const val SETTINGS = "settings"
    const val WEB_SANDBOX = "web_sandbox/{cloneId}"
    fun webSandbox(cloneId: Long) = "web_sandbox/$cloneId"
}

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopTabs = listOf(
    NavTab(
        route = Routes.TWIN_SPACE,
        labelRes = R.string.nav_twin_space,
        selectedIcon = Icons.Filled.ContentCopy,
        unselectedIcon = Icons.Outlined.ContentCopy
    ),
    NavTab(
        route = Routes.CATALOG,
        labelRes = R.string.nav_catalog,
        selectedIcon = Icons.Filled.Apps,
        unselectedIcon = Icons.Outlined.Apps
    ),
    NavTab(
        route = Routes.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val shortcutCloneId = intent?.getLongExtra(TwinProfileEngine.EXTRA_CLONE_ID, -1L) ?: -1L
        setContent {
            TwinSpaceApp(initialShortcutCloneId = shortcutCloneId)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TwinSpaceApp(
    initialShortcutCloneId: Long = -1L,
    viewModel: TwinViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activeWebClone by viewModel.activeWebClone.collectAsStateWithLifecycle()
    val darkTheme = when (state.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    TwinSpaceTheme(darkTheme = darkTheme) {
        if (!state.isUnlocked) {
            PinLockOverlay(onVerifyPin = viewModel::verifyPin)
            return@TwinSpaceTheme
        }

        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        var pendingAppToClone by remember { mutableStateOf<InstalledAppInfo?>(null) }
        var showCustomWebDialog by remember { mutableStateOf(false) }
        var cloneBeingRenamed by remember { mutableStateOf<ClonedAppEntity?>(null) }
        var showPinDialog by remember { mutableStateOf(false) }

        val provisioningLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
        ) {
            viewModel.refreshEnvironment()
        }

        LaunchedEffect(initialShortcutCloneId) {
            if (initialShortcutCloneId > 0L) {
                viewModel.launchCloneById(initialShortcutCloneId)
            }
        }

        LaunchedEffect(Unit) {
            viewModel.events.collectLatest { event ->
                when (event) {
                    is TwinUiEvent.ShowMessage -> {
                        snackbarHostState.showSnackbar(event.message)
                    }
                    is TwinUiEvent.LaunchIntent -> {
                        provisioningLauncher.launch(event.intent)
                    }
                    is TwinUiEvent.OpenWebSandbox -> {
                        viewModel.loadWebClone(event.cloneId)
                        navController.navigate(Routes.webSandbox(event.cloneId))
                    }
                }
            }
        }

        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val isSandboxRoute = currentDestination?.route?.startsWith("web_sandbox") == true

        val navigateToTab: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!isSandboxRoute) {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge
                                )
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                },
                bottomBar = {
                    if (!useNavigationRail && !isSandboxRoute) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            TopTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == tab.route
                                } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (!isSandboxRoute && currentDestination?.route == Routes.TWIN_SPACE) {
                        FloatingActionButton(
                            onClick = { navigateToTab(Routes.CATALOG) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_clone_app")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Clone an app")
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail && !isSandboxRoute) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            TopTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == tab.route
                                } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag("rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.TWIN_SPACE
                        ) {
                            composable(Routes.TWIN_SPACE) {
                                TwinDashboardScreen(
                                    state = state,
                                    profileEngine = viewModel.profileEngine,
                                    onLaunchTwin = viewModel::launchTwinInstance,
                                    onLaunchPrimary = viewModel::launchPrimaryInstance,
                                    onNavigateToCatalog = { navigateToTab(Routes.CATALOG) },
                                    onActivateWorkProfile = viewModel::requestCreateWorkProfile,
                                    onToggleQuietMode = viewModel::toggleQuietMode,
                                    onQuickWebPreset = { preset ->
                                        viewModel.addWebPresetClone(preset, "Account #2")
                                    },
                                    onOpenCustomWebDialog = { showCustomWebDialog = true },
                                    onRenameClone = { cloneBeingRenamed = it },
                                    onToggleFreeze = viewModel::toggleFreezeClone,
                                    onPinShortcut = viewModel::pinShortcut,
                                    onDeleteClone = viewModel::removeClone
                                )
                            }

                            composable(Routes.CATALOG) {
                                AppCatalogScreen(
                                    state = state,
                                    profileEngine = viewModel.profileEngine,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onSelectCategory = viewModel::selectCategory,
                                    onToggleHideSystem = viewModel::setHideSystemApps,
                                    onRefreshApps = viewModel::refreshEnvironment,
                                    onSelectAppToClone = { pendingAppToClone = it },
                                    onOpenCustomWebDialog = { showCustomWebDialog = true }
                                )
                            }

                            composable(Routes.SETTINGS) {
                                EngineSettingsScreen(
                                    state = state,
                                    onActivateWorkProfile = viewModel::requestCreateWorkProfile,
                                    onToggleQuietMode = viewModel::toggleQuietMode,
                                    onOpenSystemSettings = {
                                        viewModel.profileEngine.openSystemAccountOrWorkSettings()
                                    },
                                    onRefreshEnvironment = viewModel::refreshEnvironment,
                                    onOpenPinDialog = { showPinDialog = true },
                                    onSelectThemeMode = viewModel::setThemeMode
                                )
                            }

                            composable(
                                route = Routes.WEB_SANDBOX,
                                arguments = listOf(navArgument("cloneId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val cloneId = backStackEntry.arguments?.getLong("cloneId") ?: -1L
                                LaunchedEffect(cloneId) {
                                    if (cloneId > 0L) viewModel.loadWebClone(cloneId)
                                }
                                WebSandboxScreen(
                                    clone = activeWebClone,
                                    onToggleDesktopMode = viewModel::toggleDesktopMode,
                                    onClose = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }

        pendingAppToClone?.let { app ->
            CloneConfigSheet(
                app = app,
                profileStatus = state.profileStatus,
                profileEngine = viewModel.profileEngine,
                onDismiss = { pendingAppToClone = null },
                onActivateWorkProfile = {
                    pendingAppToClone = null
                    viewModel.requestCreateWorkProfile()
                },
                onConfirmClone = { mode, label, colorHex, url, desktop ->
                    pendingAppToClone = null
                    viewModel.cloneInstalledApp(
                        app = app,
                        mode = mode,
                        cloneLabel = label,
                        badgeColorHex = colorHex,
                        customWebUrl = url,
                        desktopMode = desktop
                    )
                }
            )
        }

        if (showCustomWebDialog) {
            CustomWebCloneDialog(
                onDismiss = { showCustomWebDialog = false },
                onCreate = { name, url, label, colorHex, desktop ->
                    showCustomWebDialog = false
                    viewModel.addCustomWebClone(name, url, label, colorHex, desktop)
                }
            )
        }

        cloneBeingRenamed?.let { clone ->
            RenameCloneDialog(
                initialLabel = clone.cloneLabel,
                appName = clone.displayName,
                onDismiss = { cloneBeingRenamed = null },
                onSave = { newLabel ->
                    viewModel.renameClone(clone, newLabel)
                    cloneBeingRenamed = null
                }
            )
        }

        if (showPinDialog) {
            SetPinDialog(
                isPinCurrentlySet = state.isPinEnabled,
                onDismiss = { showPinDialog = false },
                onSavePin = { pin ->
                    showPinDialog = false
                    viewModel.updatePin(pin)
                }
            )
        }
    }
}
