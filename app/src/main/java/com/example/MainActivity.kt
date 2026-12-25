package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.CricketDatabase
import com.example.data.local.CricketRepository
import com.example.ui.AppTab
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.PitchMapScreen
import com.example.ui.screens.SpellsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.PitchAnalysisTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        val db = CricketDatabase.getInstance(applicationContext)
        val repository = CricketRepository(db.cricketDao())
        val aiRepository = PlaceholderAiRepository()

        setContent {
            PitchAnalysisTheme(darkTheme = true) {
                val vm: MainViewModel = viewModel(
                    factory = MainViewModel.factory(repository, aiRepository),
                )
                val state by vm.uiState.collectAsStateWithLifecycle()
                PitchAnalysisApp(state = state, viewModel = vm)
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.PITCH -> if (selected) Icons.Rounded.MyLocation else Icons.Outlined.MyLocation
    AppTab.STATS -> if (selected) Icons.Rounded.Analytics else Icons.Outlined.Analytics
    AppTab.COACH -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    AppTab.SPELLS -> if (selected) Icons.Rounded.FormatListBulleted else Icons.Outlined.FormatListBulleted
}

@Composable
private fun PitchAnalysisApp(
    state: MainUiState,
    viewModel: MainViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    // Back button returns from secondary tabs to primary Pitch Map tab
    if (state.selectedTab != AppTab.PITCH) {
        BackHandler {
            viewModel.selectTab(AppTab.PITCH)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = state.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                            TabContent(state = state, viewModel = viewModel)
                        }
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = state.selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    TabContent(state = state, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    state: MainUiState,
    viewModel: MainViewModel,
) {
    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    Crossfade(targetState = state.selectedTab, label = "tab_crossfade") { tab ->
        when (tab) {
            AppTab.PITCH -> PitchMapScreen(
                state = state,
                onSelectSession = viewModel::selectSession,
                onSetViewMode = viewModel::setViewMode,
                onSetBatterHand = viewModel::setBatterHand,
                onToggleTargetZone = viewModel::toggleTargetZone,
                onSetTargetPreset = viewModel::setTargetPreset,
                onSetOutcomeFilter = viewModel::setOutcomeFilter,
                onPitchTap = viewModel::onPitchTapped,
                onSelectDelivery = viewModel::selectDelivery,
                onSaveDelivery = viewModel::saveDelivery,
                onDismissPendingTap = viewModel::dismissPendingTap,
                onUndoLast = viewModel::undoLastDelivery,
                onDeleteDelivery = viewModel::deleteDelivery,
                onQuickLog = viewModel::openQuickLogCenter,
            )

            AppTab.STATS -> StatsScreen(
                state = state,
                onSelectBowlerFilter = viewModel::selectStatsBowler,
            )

            AppTab.COACH -> AiCoachScreen(
                state = state,
                onGenerateReport = viewModel::generateAiAnalysis,
                onAskQuestion = viewModel::askAiCoach,
            )

            AppTab.SPELLS -> SpellsScreen(
                state = state,
                onSelectSession = viewModel::selectSession,
                onOpenPitchMap = { sid ->
                    viewModel.selectSession(sid)
                    viewModel.selectTab(AppTab.PITCH)
                },
                onCreateSession = viewModel::createSession,
                onAddBowler = viewModel::addBowler,
                onDeleteSession = viewModel::deleteSession,
                onDeleteDelivery = viewModel::deleteDelivery,
            )
        }
    }
}
