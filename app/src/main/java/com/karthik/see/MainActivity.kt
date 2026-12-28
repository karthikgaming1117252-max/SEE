package com.karthik.see

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.karthik.see.domain.model.AnalysisCategory
import com.karthik.see.ui.navigation.BottomNavTab
import com.karthik.see.ui.navigation.SeeRoute
import com.karthik.see.ui.screens.analysis.AnalysisScreen
import com.karthik.see.ui.screens.analysis.AnalysisViewModel
import com.karthik.see.ui.screens.camera.CameraScreen
import com.karthik.see.ui.screens.discover.DiscoverScreen
import com.karthik.see.ui.screens.history.HistoryScreen
import com.karthik.see.ui.screens.home.HomeScreen
import com.karthik.see.ui.screens.settings.SettingsScreen
import com.karthik.see.ui.theme.SeeTheme
import com.karthik.see.util.ImageProcessor
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SeeApplication

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return MainViewModel(app, app.container) as T
                    }
                }
            )
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()

            SeeTheme(themeMode = settings.themeMode) {
                SeeAppShell(
                    app = app,
                    mainViewModel = mainViewModel
                )
            }
        }
    }
}

@Composable
private fun SeeAppShell(
    app: SeeApplication,
    mainViewModel: MainViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val allHistory by mainViewModel.allHistory.collectAsStateWithLifecycle()
    val recentHistory by mainViewModel.recentHistory.collectAsStateWithLifecycle()
    val historyCount by mainViewModel.historyCount.collectAsStateWithLifecycle()

    var pendingCategory by remember { mutableStateOf(AnalysisCategory.EVERYDAY) }
    var pendingAutoOcr by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val privateUri = ImageProcessor.copyToPrivateStorage(context, uri) ?: uri
                navController.navigate(
                    SeeRoute.Analysis.createFromImage(
                        imageUri = privateUri.toString(),
                        categoryId = pendingCategory.id,
                        autoOcr = pendingAutoOcr
                    )
                )
            }
        }
    }

    val launchPicker: (AnalysisCategory, Boolean) -> Unit = { category, autoOcr ->
        pendingCategory = category
        pendingAutoOcr = autoOcr
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = BottomNavTab.entries.any { it.route == currentRoute }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    BottomNavTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showBottomBar && currentRoute != SeeRoute.Home.route) {
                FloatingActionButton(
                    onClick = { navController.navigate(SeeRoute.Camera.create()) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = stringResource(R.string.home_scan_button)
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = SeeRoute.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(SeeRoute.Home.route) {
                HomeScreen(
                    settings = settings,
                    recentAnalyses = recentHistory,
                    totalSavedCount = historyCount,
                    onOpenCamera = { category ->
                        navController.navigate(SeeRoute.Camera.create(category.id))
                    },
                    onPickImage = launchPicker,
                    onOpenHistory = {
                        navController.navigate(SeeRoute.History.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenHistoryItem = { id ->
                        navController.navigate(SeeRoute.Analysis.createFromHistory(id))
                    }
                )
            }

            composable(SeeRoute.Discover.route) {
                DiscoverScreen(
                    onOpenCamera = { category ->
                        navController.navigate(SeeRoute.Camera.create(category.id))
                    },
                    onPickImage = launchPicker
                )
            }

            composable(SeeRoute.History.route) {
                HistoryScreen(
                    records = allHistory,
                    onOpenRecord = { id ->
                        navController.navigate(SeeRoute.Analysis.createFromHistory(id))
                    },
                    onDeleteRecord = { id -> mainViewModel.deleteHistoryRecord(id) },
                    onClearAll = { mainViewModel.clearAllHistory() }
                )
            }

            composable(SeeRoute.Settings.route) {
                SettingsScreen(
                    settings = settings,
                    onThemeChange = { mainViewModel.setThemeMode(it) },
                    onLanguageChange = { mainViewModel.setLanguage(it) },
                    onSaveHistoryChange = { mainViewModel.setSaveHistory(it) },
                    onSaveAiConfig = { mainViewModel.saveAiConfig(it) },
                    onClearAiConfig = { mainViewModel.clearAiConfig() }
                )
            }

            composable(
                route = SeeRoute.Camera.route,
                arguments = listOf(
                    navArgument("category") {
                        type = NavType.StringType
                        defaultValue = AnalysisCategory.EVERYDAY.id
                    }
                )
            ) { backStack ->
                val catId = backStack.arguments?.getString("category")
                val category = AnalysisCategory.fromId(catId)
                CameraScreen(
                    category = category,
                    onBack = { navController.popBackStack() },
                    onImageCaptured = { uri, selectedCategory ->
                        navController.navigate(
                            SeeRoute.Analysis.createFromImage(
                                imageUri = uri.toString(),
                                categoryId = selectedCategory.id
                            )
                        )
                    },
                    onPickImage = { selectedCategory ->
                        launchPicker(selectedCategory, false)
                    }
                )
            }

            composable(
                route = SeeRoute.Analysis.route,
                arguments = listOf(
                    navArgument("imageUri") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("category") {
                        type = NavType.StringType
                        defaultValue = AnalysisCategory.EVERYDAY.id
                    },
                    navArgument("historyId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("autoOcr") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { backStack ->
                val imageUri = backStack.arguments?.getString("imageUri")
                val categoryId = backStack.arguments?.getString("category")
                val historyId = backStack.arguments?.getLong("historyId") ?: -1L
                val autoOcr = backStack.arguments?.getBoolean("autoOcr") ?: false

                val analysisViewModel: AnalysisViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return AnalysisViewModel(app, app.container) as T
                        }
                    }
                )

                LaunchedEffect(imageUri, categoryId, historyId, autoOcr) {
                    analysisViewModel.initialize(
                        imageUriString = imageUri,
                        categoryId = categoryId,
                        historyId = historyId,
                        autoOcr = autoOcr,
                        settings = settings
                    )
                }

                val uiState by analysisViewModel.uiState.collectAsStateWithLifecycle()

                AnalysisScreen(
                    uiState = uiState,
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onConfigureAi = {
                        navController.navigate(SeeRoute.Settings.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onAnalyzeAi = { analysisViewModel.analyzeWithAi(settings) },
                    onRunOcr = { analysisViewModel.runOcr(settings) },
                    onTranslateOcr = { analysisViewModel.translateOcrToMalayalam(settings) },
                    onReplaceImage = { analysisViewModel.replaceImage(it) },
                    onRemoveImage = { analysisViewModel.removeImage() },
                    onCategoryChange = { analysisViewModel.updateCategory(it) },
                    onSendQuestion = { analysisViewModel.sendQuestion(it, settings) },
                    onRetryQuestion = { analysisViewModel.retryLastQuestion(settings) },
                    onClearChat = { analysisViewModel.clearConversation(settings) }
                )
            }
        }
    }
}
