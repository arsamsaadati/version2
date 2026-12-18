package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LocalPrintshop
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalPrintshop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiTrainerRepository
import com.example.data.CraftsmanRepository
import com.example.data.LocalPrefsStore
import com.example.data.PersonalFinanceRepository
import com.example.engine.TileLayoutEngine
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.FaStrings
import com.example.i18n.LocalAppStrings
import com.example.i18n.TrStrings
import com.example.i18n.formatLiraAmount
import com.example.i18n.formatMoney
import com.example.kafinet.KafinetRepository
import com.example.mlmvpn.MlmVpnRepository
import com.example.service.KeepAliveService
import com.example.ui.components.AccountingScreen
import com.example.ui.components.AiStudioScreen
import com.example.ui.components.BlueprintScreen
import com.example.ui.components.CraftsmanLoginScreen
import com.example.ui.components.DashboardScreen
import com.example.ui.components.GoogleAuthScreen
import com.example.ui.components.KafinetScreen
import com.example.ui.components.MlmVpnScreen
import com.example.ui.components.NetworkAuraStatusBadge
import com.example.ui.components.PersonalFinanceScreen
import com.example.ui.components.ReportsAndSiteScreen
import com.example.ui.components.SettingsScreen
import com.example.ui.components.SetupScreen
import com.example.ui.components.SummaryScreen
import com.example.ui.components.attemptAutoSignIn
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.MozaikChinTheme
import com.example.util.BiometricHelper
import com.example.util.configureAppCheck
import com.example.viewmodel.AccountUiState
import com.example.viewmodel.AccountViewModel
import com.example.viewmodel.AiStudioUiState
import com.example.viewmodel.AiTrainerViewModel
import com.example.viewmodel.KafinetUiState
import com.example.viewmodel.KafinetViewModel
import com.example.viewmodel.MainTab
import com.example.viewmodel.MlmVpnUiState
import com.example.viewmodel.MlmVpnViewModel
import com.example.viewmodel.PersonalFinanceUiState
import com.example.viewmodel.PersonalFinanceViewModel
import com.example.viewmodel.TilePlannerUiState
import com.example.viewmodel.TilePlannerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import java.io.File
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

private enum class V2TopTab {
  DASHBOARD,
  FINANCE,
  AI_STUDIO,
  VPN,
  KAFINET,
  LAYOUT,
  REPORTS,
  SETTINGS,
}

private fun FirebaseAuth.authStateFlow() = callbackFlow<FirebaseUser?> {
  val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
  addAuthStateListener(listener)
  trySend(currentUser)
  awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    val prefsStore = LocalPrefsStore(applicationContext)
    setContent {
      MozaikKarRoot(prefsStore = prefsStore)
    }
  }
}

@Composable
private fun MozaikKarRoot(prefsStore: LocalPrefsStore) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val localLangCode by prefsStore.languageCodeFlow.collectAsStateWithLifecycle(initialValue = "fa")
  val localThemeId by
    prefsStore.selectedThemeIdFlow.collectAsStateWithLifecycle(
      initialValue = AppThemePreset.SLATE_TERRACOTTA.id
    )
  val authFlow = remember { Firebase.auth.authStateFlow() }
  val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

  var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      val cm = CredentialManager.create(context)
      attemptAutoSignIn(
        context = context,
        credentialManager = cm,
        onAuthSuccess = { autoSignInChecked = true },
        onUnauthenticated = { autoSignInChecked = true },
        scope = scope,
      )
    }
  }

  val fallbackLanguage = AppLanguage.fromCode(localLangCode)
  val fallbackStrings = if (fallbackLanguage == AppLanguage.TURKISH) TrStrings else FaStrings
  val fallbackDir = if (fallbackLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  val fallbackThemePreset = AppThemePreset.fromId(localThemeId)

  if (!autoSignInChecked && currentUser == null) {
    MozaikChinTheme(themePreset = fallbackThemePreset) {
      CompositionLocalProvider(
        LocalAppStrings provides fallbackStrings,
        LocalLayoutDirection provides fallbackDir,
      ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
    }
    return
  }

  if (currentUser == null) {
    MozaikChinTheme(themePreset = fallbackThemePreset) {
      CompositionLocalProvider(
        LocalAppStrings provides fallbackStrings,
        LocalLayoutDirection provides fallbackDir,
      ) {
        GoogleAuthScreen(
          onAuthSuccess = { autoSignInChecked = true },
          onLanguageChange = { lang -> scope.launch { prefsStore.setLanguageCode(lang.code) } },
        )
      }
    }
  } else {
    val uid = currentUser!!.uid
    key(uid) {
      val appContext = context.applicationContext
      val craftsmanRepo = remember(appContext) { CraftsmanRepository(appContext) }
      val personalRepo = remember(appContext) { PersonalFinanceRepository(appContext) }
      val aiTrainerRepo = remember(appContext) { AiTrainerRepository(appContext) }
      val vpnRepo = remember(appContext) { MlmVpnRepository(appContext) }
      val kafinetRepo = remember(appContext) { KafinetRepository(appContext) }

      val accountViewModel: AccountViewModel =
        viewModel(
          key = uid,
          factory =
            viewModelFactory {
              initializer {
                AccountViewModel(
                  repository = craftsmanRepo,
                  prefsStore = prefsStore,
                  appContext = appContext,
                  currentUserId = uid,
                )
              }
            },
        )
      val tileViewModel: TilePlannerViewModel = viewModel(key = "tile_$uid")
      val personalViewModel: PersonalFinanceViewModel =
        viewModel(
          key = "personal_$uid",
          factory =
            viewModelFactory {
              initializer {
                PersonalFinanceViewModel(
                  repository = personalRepo,
                  prefsStore = prefsStore,
                  appContext = appContext,
                  currentUserId = uid,
                )
              }
            },
        )
      val aiTrainerViewModel: AiTrainerViewModel =
        viewModel(
          key = "ai_trainer_$uid",
          factory =
            viewModelFactory {
              initializer {
                AiTrainerViewModel(
                  financeRepository = personalRepo,
                  trainerRepository = aiTrainerRepo,
                  prefsStore = prefsStore,
                  appContext = appContext,
                  currentUserId = uid,
                )
              }
            },
        )
      val mlmVpnViewModel: MlmVpnViewModel =
        viewModel(
          key = "mlmvpn_$uid",
          factory =
            viewModelFactory {
              initializer {
                MlmVpnViewModel(
                  repository = vpnRepo,
                  prefsStore = prefsStore,
                  appContext = appContext,
                  currentUserId = uid,
                )
              }
            },
        )
      val kafinetViewModel: KafinetViewModel =
        viewModel(
          key = "kafinet_$uid",
          factory =
            viewModelFactory {
              initializer {
                KafinetViewModel(
                  repository = kafinetRepo,
                  appContext = appContext,
                  currentUserId = uid,
                )
              }
            },
        )

      val accountState by accountViewModel.uiState.collectAsStateWithLifecycle()
      val tileState by tileViewModel.uiState.collectAsStateWithLifecycle()
      val personalState by personalViewModel.uiState.collectAsStateWithLifecycle()
      val aiState by aiTrainerViewModel.uiState.collectAsStateWithLifecycle()
      val vpnState by mlmVpnViewModel.uiState.collectAsStateWithLifecycle()
      val kafinetState by kafinetViewModel.uiState.collectAsStateWithLifecycle()

      val lifecycleOwner = LocalLifecycleOwner.current
      DisposableEffect(lifecycleOwner, accountViewModel) {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_START) {
            accountViewModel.onAppForegrounded()
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      // Keep persistent KeepAliveService running whenever user enables Always-Running execution
      LaunchedEffect(
        accountState.alwaysRunInBackground,
        accountState.hideWifiAs4GPlus,
        accountState.globalOverlay4GPlus,
      ) {
        if (accountState.alwaysRunInBackground) {
          KeepAliveService.start(appContext)
          KeepAliveService.refresh(appContext)
        } else {
          KeepAliveService.stop(appContext)
        }
      }

      val activeLanguage =
        if (accountState.hasRemoteSettingsDoc) {
          AppLanguage.fromCode(accountState.settings.languageCode)
        } else {
          fallbackLanguage
        }
      LaunchedEffect(accountState, personalState, activeLanguage) {
        personalViewModel.updateLiveContext(
          accountState = accountState,
          liveMarket = accountState.cachedLiveRate,
          language = activeLanguage,
        )
        aiTrainerViewModel.updateLiveContext(
          accountState = accountState,
          personalState = personalState,
          liveMarket = accountState.cachedLiveRate,
          language = activeLanguage,
        )
      }
      LaunchedEffect(aiState.isOnline, aiState.offlineOnlyMode) {
        if (aiState.isOnline && !aiState.offlineOnlyMode) {
          aiTrainerViewModel.syncPendingOfflinePrompts()
        }
      }

      val activeStrings = if (activeLanguage == AppLanguage.TURKISH) TrStrings else FaStrings
      val activeDir = if (activeLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
      val biometricAvailable = remember(context) { BiometricHelper.isBiometricAvailable(context) }

      val activeThemeId =
        if (accountState.hasRemoteSettingsDoc) accountState.settings.selectedThemeId
        else localThemeId
      val activeThemePreset = AppThemePreset.fromId(activeThemeId)

      MozaikChinTheme(themePreset = activeThemePreset) {
        CompositionLocalProvider(
          LocalAppStrings provides activeStrings,
          LocalLayoutDirection provides activeDir,
        ) {
          when {
            accountState.isLoading -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
              }
            }
            !accountState.isUnlocked -> {
              CraftsmanLoginScreen(
                hasLoginError = accountState.loginError,
                biometricAvailableAndEnabled =
                  biometricAvailable && accountState.settings.biometricEnabled,
                onBiometricSuccess = accountViewModel::unlockWithBiometricOrCredentials,
                onLoginSubmit = accountViewModel::attemptCraftsmanLogin,
                onLanguageChange = { lang ->
                  scope.launch { prefsStore.setLanguageCode(lang.code) }
                  accountViewModel.setLanguage(lang.code)
                },
              )
            }
            else -> {
              MozaikKarWorkspace(
                accountState = accountState,
                accountViewModel = accountViewModel,
                personalState = personalState,
                personalViewModel = personalViewModel,
                aiState = aiState,
                aiTrainerViewModel = aiTrainerViewModel,
                vpnState = vpnState,
                mlmVpnViewModel = mlmVpnViewModel,
                kafinetState = kafinetState,
                kafinetViewModel = kafinetViewModel,
                tileState = tileState,
                tileViewModel = tileViewModel,
                activeThemeId = activeThemeId,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MozaikKarWorkspace(
  accountState: AccountUiState,
  accountViewModel: AccountViewModel,
  personalState: PersonalFinanceUiState,
  personalViewModel: PersonalFinanceViewModel,
  aiState: AiStudioUiState,
  aiTrainerViewModel: AiTrainerViewModel,
  vpnState: MlmVpnUiState,
  mlmVpnViewModel: MlmVpnViewModel,
  kafinetState: KafinetUiState,
  kafinetViewModel: KafinetViewModel,
  tileState: TilePlannerUiState,
  tileViewModel: TilePlannerViewModel,
  activeThemeId: String,
) {
  val strings = LocalAppStrings.current
  val snackbarHostState = remember { SnackbarHostState() }
  var activeTopTab by remember { mutableStateOf(V2TopTab.DASHBOARD) }
  var financeSubSection by remember { mutableIntStateOf(0) } // 0 = Workshop Accounting, 1 = Personal Finance
  var personalInitialSubTab by remember { mutableIntStateOf(0) }

  LaunchedEffect(accountState.errorMessage) {
    val err = accountState.errorMessage
    if (err != null) {
      snackbarHostState.showSnackbar(err)
      accountViewModel.clearMessages()
    }
  }
  LaunchedEffect(personalState.errorMessage) {
    val err = personalState.errorMessage
    if (err != null) {
      snackbarHostState.showSnackbar(err)
      personalViewModel.clearError()
    }
  }
  LaunchedEffect(aiState.errorMessage) {
    val err = aiState.errorMessage
    if (err != null) {
      snackbarHostState.showSnackbar(err)
      aiTrainerViewModel.clearError()
    }
  }
  LaunchedEffect(vpnState.errorMessage, vpnState.statusMessage) {
    val msg = vpnState.errorMessage ?: vpnState.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      mlmVpnViewModel.clearMessages()
    }
  }
  LaunchedEffect(kafinetState.errorMessage, kafinetState.statusMessage) {
    val msg = kafinetState.errorMessage ?: kafinetState.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      kafinetViewModel.clearMessages()
    }
  }

  val plan = tileState.optimization.activePlan
  val totalPhotosCount =
    remember(accountState.sitePhotos, accountState.workLogs) {
      accountState.sitePhotos.size +
        accountState.workLogs.count { !it.photoPath.isNullOrBlank() && File(it.photoPath).exists() }
    }

  val headerSubtitle =
    when (activeTopTab) {
      V2TopTab.DASHBOARD ->
        "1 ${strings.liraUnit} = ${formatMoney(accountState.effectiveLiraRateToman)} ${strings.tomanUnit} • ${strings.dashPersonalNetTitle}: ${formatMoney(personalState.summary.netWorthToman)}"
      V2TopTab.FINANCE ->
        if (financeSubSection == 0) {
          "${formatLiraAmount(accountState.netBalanceLira)} ${strings.liraUnit} (${formatMoney(accountState.netBalanceToman)} ${strings.tomanUnit})"
        } else {
          "${strings.personalCashLabel}: ${formatMoney(personalState.summary.cashAvailableToman)} ${strings.tomanUnit}"
        }
      V2TopTab.AI_STUDIO ->
        "${strings.aiModelScoreLabel}: ${aiState.trainingReadinessPercent}% • ${aiState.downloadedPartsCount}/5 ${strings.aiPartsShortLabel}"
      V2TopTab.VPN ->
        "${vpnState.activeEngine.displayName} • ${if (vpnState.vpnStats.isRunning) strings.vpnConnectedTitle else strings.vpnDisconnectedTitle}"
      V2TopTab.KAFINET ->
        "${strings.kafinetHeroTitle} • ${kafinetState.activeOrdersCount} ${strings.kafinetSubOrders}"
      V2TopTab.LAYOUT ->
        "${TileLayoutEngine.formatCm(plan.roomLengthMm)}×${TileLayoutEngine.formatCm(plan.roomWidthMm)} • ${plan.exactPhysicalTilesNeeded} ${strings.calcExactTiles}"
      V2TopTab.REPORTS ->
        "${accountState.totalWorkedDays} ${strings.workedDaysUnit} • $totalPhotosCount ${strings.photosSubTab}"
      V2TopTab.SETTINGS ->
        "1 ${strings.liraUnit} = ${formatMoney(accountState.effectiveLiraRateToman)} ${strings.tomanUnit}"
    }

  if (activeTopTab == V2TopTab.LAYOUT && tileState.activeTab != MainTab.SETUP) {
    BackHandler { tileViewModel.selectTab(MainTab.SETUP) }
  } else if (activeTopTab != V2TopTab.DASHBOARD) {
    BackHandler { activeTopTab = V2TopTab.DASHBOARD }
  }

  val anyPendingSync =
    accountState.hasPendingSync ||
      personalState.hasPendingSync ||
      aiState.hasPendingSync ||
      vpnState.hasPendingSync ||
      kafinetState.hasPendingSync

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = strings.appName,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                )
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = BlueprintMarkerGold.copy(alpha = 0.16f),
                ) {
                  Text(
                    text = strings.versionBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = BlueprintMarkerGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              Text(
                text = headerSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          actions = {
            NetworkAuraStatusBadge(
              networkSnapshot = accountState.networkSnapshot,
              hideWifiAs4GPlus = accountState.hideWifiAs4GPlus,
              hasPendingSync = anyPendingSync,
              modifier = Modifier.padding(end = 2.dp),
            )
            IconButton(
              onClick = { activeTopTab = V2TopTab.LAYOUT },
              modifier = Modifier.testTag("topbar_layout_button"),
            ) {
              Icon(
                imageVector =
                  if (activeTopTab == V2TopTab.LAYOUT) Icons.Rounded.GridView
                  else Icons.Outlined.GridView,
                contentDescription = strings.navLayout,
                tint =
                  if (activeTopTab == V2TopTab.LAYOUT) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
            IconButton(
              onClick = { activeTopTab = V2TopTab.REPORTS },
              modifier = Modifier.testTag("topbar_reports_button"),
            ) {
              Icon(
                imageVector =
                  if (activeTopTab == V2TopTab.REPORTS) Icons.Rounded.Assessment
                  else Icons.Outlined.Assessment,
                contentDescription = strings.navReportsAndSite,
                tint =
                  if (activeTopTab == V2TopTab.REPORTS) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
            IconButton(
              onClick = { activeTopTab = V2TopTab.SETTINGS },
              modifier = Modifier.testTag("topbar_settings_button"),
            ) {
              Icon(
                imageVector =
                  if (activeTopTab == V2TopTab.SETTINGS) Icons.Rounded.Settings
                  else Icons.Outlined.Settings,
                contentDescription = strings.navSettings,
                tint =
                  if (activeTopTab == V2TopTab.SETTINGS) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
            if (accountState.settings.appLockEnabled) {
              IconButton(
                onClick = accountViewModel::lockAppNow,
                modifier = Modifier.testTag("topbar_lock_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Lock,
                  contentDescription = strings.lockAppNowBtn,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface
            ),
        )
      },
      bottomBar = {
        if (!isExpanded) {
          val compactTabs =
            listOf(
              V2TopTab.DASHBOARD,
              V2TopTab.FINANCE,
              V2TopTab.AI_STUDIO,
              V2TopTab.VPN,
              V2TopTab.KAFINET,
            )
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            compactTabs.forEach { tab ->
              val selected = activeTopTab == tab
              val (icon, label) = tabIconAndLabel(tab, selected, strings)
              NavigationBarItem(
                selected = selected,
                onClick = { activeTopTab = tab },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.testTag("v2_nav_${tab.name}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isExpanded) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            Spacer(Modifier.size(8.dp))
            V2TopTab.entries.forEach { tab ->
              val selected = activeTopTab == tab
              val (icon, label) = tabIconAndLabel(tab, selected, strings)
              NavigationRailItem(
                selected = selected,
                onClick = { activeTopTab = tab },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
              )
            }
          }
          VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        }

        val contentModifier = Modifier.weight(1f).fillMaxHeight()
        AnimatedContent(
          targetState = activeTopTab,
          transitionSpec = {
            fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(160))
          },
          label = "topTabAnim",
          modifier = contentModifier,
        ) { tab ->
          when (tab) {
            V2TopTab.DASHBOARD ->
              DashboardScreen(
                accountState = accountState,
                personalState = personalState,
                aiState = aiState,
                vpnState = vpnState,
                kafinetState = kafinetState,
                onRefreshLiveMarket = { accountViewModel.refreshLiveRate(silent = false) },
                onDownloadAllOffline = {
                  personalViewModel.downloadFullOfflinePackage(accountState = accountState)
                },
                onOpenAccounting = {
                  financeSubSection = 0
                  activeTopTab = V2TopTab.FINANCE
                },
                onOpenPersonalOverview = {
                  financeSubSection = 1
                  personalInitialSubTab = 0
                  activeTopTab = V2TopTab.FINANCE
                },
                onOpenPersonalGoals = {
                  financeSubSection = 1
                  personalInitialSubTab = 2
                  activeTopTab = V2TopTab.FINANCE
                },
                onOpenAiStudio = { activeTopTab = V2TopTab.AI_STUDIO },
                onOpenVpn = { activeTopTab = V2TopTab.VPN },
                onOpenKafinet = { activeTopTab = V2TopTab.KAFINET },
                onOpenLayout = { activeTopTab = V2TopTab.LAYOUT },
                onOpenReports = { activeTopTab = V2TopTab.REPORTS },
                onOpenSettings = { activeTopTab = V2TopTab.SETTINGS },
                modifier = Modifier.fillMaxSize(),
              )

            V2TopTab.FINANCE ->
              Column(modifier = Modifier.fillMaxSize()) {
                SingleChoiceSegmentedButtonRow(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                  SegmentedButton(
                    selected = financeSubSection == 0,
                    onClick = { financeSubSection = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("finance_sub_accounting"),
                  ) {
                    Text(strings.navAccounting, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                  }
                  SegmentedButton(
                    selected = financeSubSection == 1,
                    onClick = { financeSubSection = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("finance_sub_personal"),
                  ) {
                    Text(strings.navPersonalFinance, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                  }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                if (financeSubSection == 0) {
                  AccountingScreen(
                    accountState = accountState,
                    onAddWorkLog = accountViewModel::addWorkLog,
                    onUpdateWorkLog = accountViewModel::updateWorkLog,
                    onQuickLogToday = accountViewModel::logQuickToday,
                    onRepeatLastDay = accountViewModel::repeatLastWorkLogForToday,
                    onDeleteWorkLog = accountViewModel::deleteWorkLog,
                    onAddPayment = accountViewModel::addPayment,
                    onUpdatePayment = accountViewModel::updatePayment,
                    onDeletePayment = accountViewModel::deletePayment,
                    onRefreshLiveRate = { accountViewModel.refreshLiveRate(silent = false) },
                    onSelectGoalMetricMode = accountViewModel::setGoalMetricMode,
                    modifier = Modifier.weight(1f),
                  )
                } else {
                  PersonalFinanceScreen(
                    uiState = personalState,
                    liveMarket = accountState.cachedLiveRate,
                    effectiveLiraRate = accountState.effectiveLiraRateToman,
                    initialSubTab = personalInitialSubTab,
                    onSaveAccount = personalViewModel::saveAccount,
                    onDeleteAccount = personalViewModel::deleteAccount,
                    onSaveEntry = personalViewModel::saveEntry,
                    onToggleEntrySettled = personalViewModel::toggleEntrySettled,
                    onDeleteEntry = personalViewModel::deleteEntry,
                    onSaveGoal = personalViewModel::saveGoal,
                    onAddSavingsToGoal = personalViewModel::addSavingsToGoal,
                    onDeleteGoal = personalViewModel::deleteGoal,
                    onSaveCategoryBudgets = personalViewModel::saveCategoryBudgets,
                    onOpenAiStudioForGoalPlan = { activeTopTab = V2TopTab.AI_STUDIO },
                    modifier = Modifier.weight(1f),
                  )
                }
              }

            V2TopTab.AI_STUDIO ->
              AiStudioScreen(
                uiState = aiState,
                onSelectMode = aiTrainerViewModel::setMode,
                onToggleOfflineOnly = aiTrainerViewModel::setOfflineOnlyMode,
                onSaveCustomRule = aiTrainerViewModel::saveCustomSystemRule,
                onSelectCreativity = aiTrainerViewModel::setCreativityLevel,
                onSaveTrainingSample = { cat, prompt, ideal, note, weight ->
                  aiTrainerViewModel.saveTrainingSample(
                    category = cat,
                    prompt = prompt,
                    idealResponse = ideal,
                    ruleNote = note,
                    weight = weight,
                  )
                },
                onToggleSampleActive = aiTrainerViewModel::toggleTrainingSampleActive,
                onDeleteTrainingSample = aiTrainerViewModel::deleteTrainingSample,
                onReinforceReply = aiTrainerViewModel::reinforceModelResponse,
                onTeachMemory = aiTrainerViewModel::teachMemory,
                onTogglePinMemory = aiTrainerViewModel::togglePinMemory,
                onDeleteMemory = aiTrainerViewModel::deleteMemory,
                onDownloadPart = aiTrainerViewModel::downloadModelPart,
                onRemovePart = aiTrainerViewModel::removeModelPart,
                onDownloadAllParts = aiTrainerViewModel::downloadAllModelPartsSequentially,
                onSendMessage = { prompt ->
                  aiTrainerViewModel.sendMessage(
                    userPrompt = prompt,
                    language = strings.language,
                  )
                },
                onRetryMessage = {
                  aiTrainerViewModel.retryLastMessage(language = strings.language)
                },
                onClearChat = aiTrainerViewModel::clearChatHistory,
                modifier = Modifier.fillMaxSize(),
              )

            V2TopTab.VPN ->
              MlmVpnScreen(
                uiState = vpnState,
                onSelectEngine = mlmVpnViewModel::selectEngine,
                onSelectSplitMode = mlmVpnViewModel::selectSplitMode,
                onSelectProfile = mlmVpnViewModel::selectProfile,
                onStartVpn = mlmVpnViewModel::startVpnTunnel,
                onStopVpn = mlmVpnViewModel::stopVpnTunnel,
                onImportConfigsText = mlmVpnViewModel::importConfigsFromText,
                onSaveManualProfile = mlmVpnViewModel::saveManualProfile,
                onDeleteProfile = mlmVpnViewModel::deleteProfile,
                onSyncSubscription = mlmVpnViewModel::syncSubscriptionUrl,
                onSyncStudio = mlmVpnViewModel::saveAndSyncStudio,
                onScanNodes = mlmVpnViewModel::scanAllNodesLatency,
                onSaveCustomBypass = mlmVpnViewModel::saveCustomBypassDomains,
                modifier = Modifier.fillMaxSize(),
              )

            V2TopTab.KAFINET ->
              KafinetScreen(
                uiState = kafinetState,
                onSelectCategory = kafinetViewModel::setCategory,
                onSearchChange = kafinetViewModel::setSearchQuery,
                onSubmitOrder = { service, applicantName, nationalCode, phone, description, attachName, attachMime ->
                  kafinetViewModel.submitOrder(
                    service = service,
                    isTr = strings.language == AppLanguage.TURKISH,
                    applicantName = applicantName,
                    nationalCodeOrRef = nationalCode,
                    phone = phone,
                    description = description,
                    attachmentName = attachName,
                    attachmentMime = attachMime,
                  )
                },
                onCancelOrder = kafinetViewModel::cancelOrder,
                modifier = Modifier.fillMaxSize(),
              )

            V2TopTab.LAYOUT ->
              TileLayoutContainer(
                isExpanded = isExpanded,
                state = tileState,
                viewModel = tileViewModel,
                modifier = Modifier.fillMaxSize(),
              )

            V2TopTab.REPORTS ->
              ReportsAndSiteScreen(
                accountState = accountState,
                onAddWorkLog = accountViewModel::addWorkLog,
                onAddSitePhoto = accountViewModel::addSitePhoto,
                onDeleteSitePhoto = accountViewModel::deleteSitePhoto,
                modifier = Modifier.fillMaxSize(),
              )

            V2TopTab.SETTINGS ->
              SettingsScreen(
                accountState = accountState,
                archiveStatuses = personalState.archiveStatuses,
                isArchivingOffline = personalState.isArchivingOffline,
                lastArchiveMillis = personalState.lastArchiveMillis,
                activeThemeId = activeThemeId,
                onSelectTheme = accountViewModel::setSelectedThemeId,
                onLanguageChange = { lang -> accountViewModel.setLanguage(lang.code) },
                onToggleAlwaysRun = accountViewModel::setAlwaysRunInBackground,
                onToggleHideWifiAs4GPlus = accountViewModel::setHideWifiAs4GPlus,
                onToggleGlobalOverlay4GPlus = accountViewModel::setGlobalOverlay4GPlus,
                onUpdateCredentials = accountViewModel::updateCredentials,
                onToggleAppLock = accountViewModel::setAppLockEnabled,
                onToggleBiometric = accountViewModel::setBiometricEnabled,
                onToggleAutoLiveRate = accountViewModel::setAutoLiveRateEnabled,
                onSelectRateSource = accountViewModel::setRateSourceMode,
                onRefreshLiveRate = { accountViewModel.refreshLiveRate(silent = false) },
                onDownloadAllOffline = {
                  personalViewModel.downloadFullOfflinePackage(accountState = accountState)
                },
                onLockAppNow = accountViewModel::lockAppNow,
                onSaveFinanceDefaults = accountViewModel::updateFinanceDefaultsLira,
                onSaveTargetFundGoal = accountViewModel::updateTargetFundGoal,
                onRestartCycleToday = accountViewModel::restartCycleToday,
                onSaveCraftsman = accountViewModel::saveCraftsman,
                onDeleteCraftsman = accountViewModel::deleteCraftsman,
                modifier = Modifier.fillMaxSize(),
              )
          }
        }
      }
    }
  }
}

@Composable
private fun tabIconAndLabel(
  tab: V2TopTab,
  selected: Boolean,
  strings: AppStrings,
) =
  when (tab) {
    V2TopTab.DASHBOARD ->
      (if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard) to strings.navDashboard
    V2TopTab.FINANCE ->
      (if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet) to
        strings.navFinance
    V2TopTab.AI_STUDIO ->
      (if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome) to
        strings.navAiStudio
    V2TopTab.VPN ->
      (if (selected) Icons.Rounded.Shield else Icons.Outlined.Shield) to strings.navVpn
    V2TopTab.KAFINET ->
      (if (selected) Icons.Rounded.LocalPrintshop else Icons.Outlined.LocalPrintshop) to
        strings.navKafinet
    V2TopTab.LAYOUT ->
      (if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView) to strings.navLayout
    V2TopTab.REPORTS ->
      (if (selected) Icons.Rounded.Assessment else Icons.Outlined.Assessment) to
        strings.navReportsAndSite
    V2TopTab.SETTINGS ->
      (if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings) to strings.navSettings
  }

@Composable
private fun TileLayoutContainer(
  isExpanded: Boolean,
  state: TilePlannerUiState,
  viewModel: TilePlannerViewModel,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  if (isExpanded) {
    var sidePaneTab by remember { mutableIntStateOf(0) }
    Row(modifier = modifier.fillMaxSize()) {
      Column(modifier = Modifier.width(410.dp).fillMaxHeight()) {
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
          listOf(strings.layoutSetupTab, strings.layoutCutReportTab).forEachIndexed { idx, label ->
            SegmentedButton(
              selected = sidePaneTab == idx,
              onClick = { sidePaneTab = idx },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
            ) {
              Text(label)
            }
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        if (sidePaneTab == 0) {
          SetupContent(
            state = state,
            viewModel = viewModel,
            onOpenBlueprintClick = null,
            modifier = Modifier.weight(1f),
          )
        } else {
          SummaryScreen(
            state = state,
            onSelectAlternativePlan = viewModel::applyAlternativePlan,
            modifier = Modifier.weight(1f),
          )
        }
      }
      VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
      BlueprintContent(
        state = state,
        viewModel = viewModel,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
  } else {
    Column(modifier = modifier.fillMaxSize()) {
      SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
      ) {
        val tabs =
          listOf(
            MainTab.SETUP to strings.layoutSetupTab,
            MainTab.BLUEPRINT to strings.layoutBlueprintTab,
            MainTab.SUMMARY to strings.layoutCutReportTab,
          )
        tabs.forEachIndexed { idx, (tab, label) ->
          SegmentedButton(
            selected = state.activeTab == tab,
            onClick = { viewModel.selectTab(tab) },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
          ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
      when (state.activeTab) {
        MainTab.SETUP ->
          SetupContent(
            state = state,
            viewModel = viewModel,
            onOpenBlueprintClick = { viewModel.selectTab(MainTab.BLUEPRINT) },
            modifier = Modifier.weight(1f),
          )
        MainTab.BLUEPRINT ->
          BlueprintContent(
            state = state,
            viewModel = viewModel,
            modifier = Modifier.weight(1f),
          )
        MainTab.SUMMARY ->
          SummaryScreen(
            state = state,
            onSelectAlternativePlan = viewModel::applyAlternativePlan,
            modifier = Modifier.weight(1f),
          )
      }
    }
  }
}

@Composable
private fun SetupContent(
  state: TilePlannerUiState,
  viewModel: TilePlannerViewModel,
  onOpenBlueprintClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  SetupScreen(
    state = state,
    onUnitChange = viewModel::setRoomUnit,
    onRoomLengthChange = viewModel::updateRoomLength,
    onRoomWidthChange = viewModel::updateRoomWidth,
    onRoomPresetClick = viewModel::applyRoomPreset,
    onTileLengthChange = viewModel::updateTileLength,
    onTileWidthChange = viewModel::updateTileWidth,
    onTilePresetClick = viewModel::applyTilePreset,
    onGroutChange = viewModel::updateGrout,
    onGroutPresetClick = viewModel::applyGroutPreset,
    onPatternChange = viewModel::setPattern,
    onOrientationChange = viewModel::setOrientationMode,
    onStartStrategyChange = viewModel::setStartStrategyMode,
    onWastePercentChange = viewModel::setWastePercent,
    onOpenBlueprintClick = onOpenBlueprintClick,
    modifier = modifier,
  )
}

@Composable
private fun BlueprintContent(
  state: TilePlannerUiState,
  viewModel: TilePlannerViewModel,
  modifier: Modifier = Modifier,
) {
  BlueprintScreen(
    state = state,
    onSelectFinishPreset = viewModel::setFinishPreset,
    onToggleDimensions = viewModel::toggleShowDimensions,
    onToggleCutSizes = viewModel::toggleShowCutSizes,
    onToggleStartGuide = viewModel::toggleShowStartGuide,
    onTileTapped = viewModel::selectTile,
    onTogglePlaySequence = viewModel::togglePlaySequence,
    onSeekSequence = viewModel::setVisibleTileCount,
    onShowAllTiles = viewModel::showAllTiles,
    modifier = modifier,
  )
}
