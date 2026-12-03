package br.com.solskedelabs.baixols.navigation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.solskedelabs.baixols.core.common.AppContainer
import br.com.solskedelabs.baixols.core.design.BaiXolsSpacing
import br.com.solskedelabs.baixols.core.design.BaiXolsWordmark
import br.com.solskedelabs.baixols.core.design.LocalBaiXolsStrings
import br.com.solskedelabs.baixols.feature.downloads.DownloadsScreen
import br.com.solskedelabs.baixols.feature.home.HomeEvent
import br.com.solskedelabs.baixols.feature.home.HomeScreen
import br.com.solskedelabs.baixols.feature.home.HomeViewModel
import br.com.solskedelabs.baixols.feature.library.LibraryScreen
import br.com.solskedelabs.baixols.feature.preview.PreviewBottomSheet
import br.com.solskedelabs.baixols.feature.settings.SettingsScreen
import kotlinx.coroutines.launch

object BaiXolsRoutes {
    const val HOME = "home"
    const val DOWNLOADS = "downloads"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaiXolsAppShell(
    container: AppContainer,
    homeViewModel: HomeViewModel,
    incomingSharedText: String?,
    onConsumedSharedText: () -> Unit,
) {
    val strings = LocalBaiXolsStrings.current
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val allJobs by container.downloadRepository.observeJobs().collectAsStateWithLifecycle(emptyList())
    val libraryItems by container.libraryRepository.observeItems().collectAsStateWithLifecycle(emptyList())
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: BaiXolsRoutes.HOME

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Download continues cleanly regardless of notification permission decision */ }

    LaunchedEffect(incomingSharedText) {
        if (!incomingSharedText.isNullOrBlank()) {
            navController.navigate(BaiXolsRoutes.HOME) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            homeViewModel.onSharedTextReceived(incomingSharedText)
            onConsumedSharedText()
        }
    }

    LaunchedEffect(homeViewModel) {
        homeViewModel.events.collect { event ->
            when (event) {
                is HomeEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                HomeEvent.RequestNotificationPermissionIfNeeded -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }
            }
        }
    }

    br.com.solskedelabs.baixols.core.design.AppUpdatePrompt()

    val activeCount = homeState.activeJobs.size

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    when (currentRoute) {
                        BaiXolsRoutes.SETTINGS -> Text(strings.navSettings)
                        BaiXolsRoutes.DOWNLOADS -> Text(strings.navDownloads)
                        BaiXolsRoutes.LIBRARY -> Text(strings.navLibrary)
                        else -> BaiXolsWordmark(showSlogan = true)
                    }
                },
                navigationIcon = {
                    if (currentRoute == BaiXolsRoutes.SETTINGS) {
                        IconButton(
                            onClick = { navController.popBackStack() },
                            modifier = Modifier.size(BaiXolsSpacing.minTouchTarget),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                },
                actions = {
                    if (currentRoute != BaiXolsRoutes.SETTINGS) {
                        IconButton(
                            onClick = { navController.navigate(BaiXolsRoutes.SETTINGS) },
                            modifier = Modifier.size(BaiXolsSpacing.minTouchTarget),
                        ) {
                            Icon(Icons.Outlined.Settings, contentDescription = strings.navSettings)
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (currentRoute != BaiXolsRoutes.SETTINGS) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    NavigationBarItem(
                        selected = currentRoute == BaiXolsRoutes.HOME,
                        onClick = {
                            navController.navigate(BaiXolsRoutes.HOME) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                        label = { Text(strings.navHome) },
                    )
                    NavigationBarItem(
                        selected = currentRoute == BaiXolsRoutes.DOWNLOADS,
                        onClick = {
                            navController.navigate(BaiXolsRoutes.DOWNLOADS) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (activeCount > 0) {
                                        Badge { Text("$activeCount") }
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null)
                            }
                        },
                        label = { Text(strings.navDownloads) },
                    )
                    NavigationBarItem(
                        selected = currentRoute == BaiXolsRoutes.LIBRARY,
                        onClick = {
                            scope.launch { container.libraryRepository.reconcileWithStorage() }
                            navController.navigate(BaiXolsRoutes.LIBRARY) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                        label = { Text(strings.navLibrary) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BaiXolsRoutes.HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(BaiXolsRoutes.HOME) {
                HomeScreen(
                    uiState = homeState,
                    onUrlChanged = homeViewModel::onUrlChanged,
                    onClearUrl = homeViewModel::onClearUrl,
                    onPasteExplicit = homeViewModel::onPasteExplicit,
                    onDownloadClick = homeViewModel::inspectCurrentUrl,
                    onOpenDownloads = {
                        navController.navigate(BaiXolsRoutes.DOWNLOADS) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenLibrary = {
                        navController.navigate(BaiXolsRoutes.LIBRARY) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(BaiXolsRoutes.DOWNLOADS) {
                DownloadsScreen(
                    jobs = allJobs,
                    onCancelJob = { container.downloadCoordinator.cancel(it) },
                    onRetryJob = { jobId ->
                        scope.launch { container.downloadCoordinator.retryAndStart(jobId) }
                    },
                    onDeleteJob = { jobId ->
                        scope.launch { container.downloadRepository.deleteJob(jobId) }
                    },
                    onOpenLibrary = {
                        navController.navigate(BaiXolsRoutes.LIBRARY) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(BaiXolsRoutes.LIBRARY) {
                LibraryScreen(
                    items = libraryItems,
                    onDeleteItem = { item ->
                        scope.launch { container.libraryRepository.delete(item) }
                    },
                )
            }
            composable(BaiXolsRoutes.SETTINGS) {
                SettingsScreen(
                    container = container,
                    settings = homeState.settings,
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                )
            }
        }
    }

    PreviewBottomSheet(
        instagramSession = container.instagramSession,
        state = homeState.previewState,
        onDismiss = homeViewModel::dismissPreview,
        onRetry = homeViewModel::inspectCurrentUrl,
        onUpdateSelection = homeViewModel::updateSelection,
        onConfirmDownload = homeViewModel::confirmDownload,
    )
}
