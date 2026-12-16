package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.screens.CampaignMemoryScreen
import com.example.ui.screens.ChronicleScreen
import com.example.ui.screens.CodexScreen
import com.example.ui.screens.EncounterScreen
import com.example.ui.screens.RealmsScreen
import com.example.ui.screens.WheelArenaScreen
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanSaviour
import com.example.ui.theme.DimensionZeroTheme
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.DimensionZeroUiState
import com.example.viewmodel.DimensionZeroViewModel
import com.example.viewmodel.MainTab

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      DimensionZeroTheme {
        val viewModel: DimensionZeroViewModel = viewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        DimensionZeroRoot(
          uiState = uiState,
          viewModel = viewModel,
        )
      }
    }
  }
}

@Composable
private fun DimensionZeroRoot(
  uiState: DimensionZeroUiState,
  viewModel: DimensionZeroViewModel,
) {
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> viewModel.onAppBackgrounded(paused = true)
        Lifecycle.Event.ON_RESUME -> viewModel.onAppBackgrounded(paused = false)
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val expedition = uiState.activeExpedition
  if (expedition != null) {
    EncounterScreen(
      expedition = expedition,
      onChooseDecision = viewModel::chooseDecision,
      onUseSaviourAbility = viewModel::useSaviourAbility,
      onConcludeVictory = viewModel::concludeVictory,
      onContinueAfterOutcome = viewModel::continueAfterOutcome,
      onFinalizeVerdict = viewModel::finalizeExpedition,
      onAbortExpedition = viewModel::abortExpedition,
      onSaveAndPause = viewModel::pauseExpeditionToSave,
      onQuickSave = { viewModel.saveCampaignProgress() },
      onRetryAiChapter = viewModel::retryAiChapter,
      onSwitchToOffline = viewModel::switchToOfflineFromAiError,
      sfxEnabled = uiState.sfxEnabled,
      onToggleSfx = viewModel::toggleSfx,
      musicEnabled = uiState.musicEnabled,
      onToggleMusic = viewModel::toggleMusic,
      onSelectGauntletOption = viewModel::selectGauntletIntermission,
      onExtractGauntlet = viewModel::extractGauntlet,
      newlyUnlockedTrophies = uiState.newlyUnlockedTrophies,
      onDismissTrophyBanner = viewModel::dismissTrophyBanner,
      onPlayMonsterSfx = viewModel::playMonsterSfx,
    )
    return
  }

  BackHandler(enabled = uiState.activeTab != MainTab.ARENA) {
    viewModel.selectTab(MainTab.ARENA)
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(VoidBlack),
  ) {
    val useRail = maxWidth >= 820.dp
    if (useRail) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        NavigationRail(
          containerColor = ObsidianSurface,
          modifier = Modifier.fillMaxHeight(),
        ) {
          Spacer(Modifier.height(12.dp))
          MainTab.entries.forEach { tab ->
            val selected = uiState.activeTab == tab
            NavigationRailItem(
              selected = selected,
              onClick = { viewModel.selectTab(tab) },
              icon = {
                Icon(
                  imageVector = iconForTab(tab),
                  contentDescription = tab.label,
                )
              },
              label = {
                Text(
                  text = tab.label,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors = NavigationRailItemDefaults.colors(
                selectedIconColor = CyanSaviour,
                selectedTextColor = CyanSaviour,
                indicatorColor = CyanContainer,
                unselectedIconColor = TextMuted,
                unselectedTextColor = TextMuted,
              ),
              modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
            )
          }
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        ) {
          TabContent(uiState = uiState, viewModel = viewModel)
        }
      }
    } else {
      Scaffold(
        containerColor = VoidBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
          NavigationBar(
            containerColor = ObsidianSurface,
          ) {
            MainTab.entries.forEach { tab ->
              val selected = uiState.activeTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = {
                  Icon(
                    imageVector = iconForTab(tab),
                    contentDescription = tab.label,
                  )
                },
                label = {
                  Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = CyanSaviour,
                  selectedTextColor = CyanSaviour,
                  indicatorColor = CyanContainer,
                  unselectedIconColor = TextMuted,
                  unselectedTextColor = TextMuted,
                ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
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
          TabContent(uiState = uiState, viewModel = viewModel)
        }
      }
    }
  }
}

@Composable
private fun TabContent(
  uiState: DimensionZeroUiState,
  viewModel: DimensionZeroViewModel,
) {
  when (uiState.activeTab) {
    MainTab.ARENA -> WheelArenaScreen(
      state = uiState,
      categoryNames = viewModel.categoryNames,
      onSelectSlot = viewModel::selectWheelSlot,
      onSpinSlot = viewModel::spinSlot,
      onSpinAll = viewModel::spinAllCascade,
      onToggleLock = viewModel::toggleLock,
      onToggleChaos = viewModel::toggleChaosMode,
      onClearSelection = viewModel::clearSelection,
      onWheelAnimationFinished = viewModel::onWheelAnimationFinished,
      onSelectStoryLength = viewModel::selectStoryLength,
      onSelectStoryMode = viewModel::selectStoryMode,
      onSelectDifficulty = viewModel::selectDifficulty,
      onContinueCampaign = viewModel::continueLastCampaign,
      onEnterBreach = viewModel::startExpedition,
      onCreateCustomMap = viewModel::createCustomMap,
      onToggleSfx = viewModel::toggleSfx,
      onToggleMusic = viewModel::toggleMusic,
      onStartGauntlet = viewModel::startBossGauntlet,
      onPlayMonsterSfx = viewModel::playMonsterSfx,
    )
    MainTab.DIMENSIONS -> RealmsScreen(
      dimensions = uiState.dimensions,
      categoryNames = viewModel.categoryNames,
      selectedPrimaryMapId = uiState.selectedMap?.id,
      onPinDimension = viewModel::pinMap,
      onCollideDimension = viewModel::addCollidingMap,
      onCreateCustomMap = viewModel::createCustomMap,
      onDeleteCustomMap = viewModel::deleteCustomMap,
      worldMemory = uiState.worldMemory,
    )
    MainTab.CODEX -> CodexScreen(
      entities = uiState.entities,
      onPinEntity = viewModel::pinEntity,
      worldMemory = uiState.worldMemory,
      onPlayMonsterSfx = viewModel::playMonsterSfx,
    )
    MainTab.CHRONICLE -> ChronicleScreen(
      dimensions = uiState.dimensions,
      runs = uiState.chronicleRuns,
      onGoToArena = { viewModel.selectTab(MainTab.ARENA) },
      onResetMultiverse = viewModel::resetMultiverseHistory,
    )
    MainTab.CAMPAIGN -> CampaignMemoryScreen(
      worldMemory = uiState.worldMemory,
      dimensions = uiState.dimensions,
      runs = uiState.chronicleRuns,
      selectedDifficulty = uiState.selectedDifficulty,
      resumableCheckpoint = uiState.resumableCheckpoint,
      saveSlots = uiState.saveSlots,
      statusMessage = uiState.campaignStatusMessage,
      progression = uiState.progression,
      newlyUnlockedTrophies = uiState.newlyUnlockedTrophies,
      onSelectDifficulty = viewModel::selectDifficulty,
      onContinueCampaign = viewModel::continueLastCampaign,
      onSaveCampaign = viewModel::saveCampaignProgress,
      onLoadSaveSlot = viewModel::loadCampaignSlot,
      onDeleteSaveSlot = viewModel::deleteCampaignSlot,
      onDismissStatus = viewModel::dismissCampaignStatus,
      onEquipTitle = viewModel::equipTitle,
      onDismissTrophyBanner = viewModel::dismissTrophyBanner,
    )
  }
}

private fun iconForTab(tab: MainTab): ImageVector = when (tab) {
  MainTab.ARENA -> Icons.Filled.Casino
  MainTab.DIMENSIONS -> Icons.Filled.Public
  MainTab.CODEX -> Icons.Filled.MenuBook
  MainTab.CHRONICLE -> Icons.Filled.History
  MainTab.CAMPAIGN -> Icons.Filled.Bookmarks
}
