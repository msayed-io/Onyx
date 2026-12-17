package com.example

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricAuthenticator
import com.example.security.findFragmentActivity
import com.example.ui.screens.AddAccountSheet
import com.example.ui.screens.AddFirstCodeScreen
import com.example.ui.screens.BackupSyncScreen
import com.example.ui.screens.CodeDetailScreen
import com.example.ui.screens.EmptyStateScreen
import com.example.ui.screens.LicensesScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.MainScreen
import com.example.ui.screens.ManualEntryScreen
import com.example.ui.screens.MigrationScannerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TotpExplanationScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.OnyxScreen
import com.example.viewmodel.OnyxViewModel
import com.example.widget.WidgetIntents
import com.example.widget.WidgetRevealSession
import com.liquidglass.ui.ExpandingLabelPillNavBar

// FragmentActivity is REQUIRED by androidx.biometric.BiometricPrompt.
class MainActivity : FragmentActivity() {
    private val viewModel: OnyxViewModel by viewModels()

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    /**
     * Full edge-to-edge system bar policy (Android 10 / API 29 through latest Android):
     * keeps the status bar visible with crisp light icons floating natively over Onyx's
     * top obsidian-copper atmospheric gradient, with zero contrast scrim rectangle.
     */
    private fun configureSystemBarsEdgeToEdge() {
        syncScreenCapturePolicy(
            screen = viewModel.currentScreen.value,
            isAddSheetVisible = viewModel.isAddSheetVisible.value
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.statusBars())
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }

    internal fun syncScreenCapturePolicy(screen: OnyxScreen, isAddSheetVisible: Boolean) {
        val allowScreenshots = isScreenshotAllowedForScreen(screen, isAddSheetVisible)
        if (allowScreenshots) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setRecentsScreenshotEnabled(true)
            }
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setRecentsScreenshotEnabled(false)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        configureSystemBarsEdgeToEdge()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) configureSystemBarsEdgeToEdge()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        configureSystemBarsEdgeToEdge()

        // Sibling ComposeViews in a FrameLayout so the bottom refraction bar captures
        // screenComposeView cleanly without nesting ComposeView inside AndroidComposeView
        // (which would otherwise consume WindowInsets before reaching screen headers).
        val rootContainer = FrameLayout(this).apply {
            setBackgroundColor(getColor(R.color.onyx_obsidian))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val screenComposeView = ComposeView(this).apply {
            consumeWindowInsets = false
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setContent {
                MyApplicationTheme {
                    OnyxScreenHost(viewModel = viewModel)
                }
            }
        }

        val overlayComposeView = ComposeView(this).apply {
            consumeWindowInsets = false
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setContent {
                MyApplicationTheme {
                    OnyxOverlayHost(
                        viewModel = viewModel,
                        backdropSource = screenComposeView
                    )
                }
            }
        }

        rootContainer.addView(screenComposeView)
        rootContainer.addView(overlayComposeView)

        // Dispatch full unconsumed WindowInsets independently to every child view
        // across all Android versions (including Android 10 / API 29).
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { _, insets ->
            for (i in 0 until rootContainer.childCount) {
                ViewCompat.dispatchApplyWindowInsets(rootContainer.getChildAt(i), insets)
            }
            WindowInsetsCompat.CONSUMED
        }

        setContentView(rootContainer)
        ViewCompat.requestApplyInsets(rootContainer)
        handleQuickTileDetailIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleQuickTileDetailIntent(intent)
    }

    private fun handleQuickTileDetailIntent(launchIntent: Intent?) {
        val token = launchIntent?.getStringExtra(WidgetIntents.EXTRA_QUICK_TILE_TOKEN) ?: return
        launchIntent.removeExtra(WidgetIntents.EXTRA_QUICK_TILE_TOKEN)
        val verifiedAccountId = WidgetRevealSession.consumeQuickTileDetailToken(token) ?: return
        viewModel.unlockToWidgetDetail(verifiedAccountId)
    }
}

@Composable
private fun OnyxOverlayHost(
    viewModel: OnyxViewModel,
    backdropSource: View
) {
    val context = LocalContext.current
    val accounts by viewModel.accounts.collectAsState()
    val currentScreen by viewModel.currentScreen.collectAsState()
    val isAddSheetVisible by viewModel.isAddSheetVisible.collectAsState()
    val userMessage by viewModel.userMessage.collectAsState()

    // Keep Activity screenshot/recording protection dynamically synchronized with current route.
    LaunchedEffect(currentScreen, isAddSheetVisible) {
        (context.findFragmentActivity() as? MainActivity)
            ?.syncScreenCapturePolicy(currentScreen, isAddSheetVisible)
    }

    // One-shot messages (e.g. invalid QR / invalid secret) via a plain system toast.
    LaunchedEffect(userMessage) {
        userMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearUserMessage()
        }
    }

    BackHandler(enabled = currentScreen !is OnyxScreen.Main) {
        when (currentScreen) {
            is OnyxScreen.CodeDetail,
            is OnyxScreen.Search,
            is OnyxScreen.QrScanner,
            is OnyxScreen.ManualEntry,
            is OnyxScreen.EmptyState -> {
                viewModel.navigateTo(OnyxScreen.Main)
            }
            is OnyxScreen.MigrationScanner -> {
                viewModel.resetMigrationSession()
                viewModel.navigateTo(OnyxScreen.Main)
            }
            is OnyxScreen.Welcome,
            is OnyxScreen.TotpExplanation,
            is OnyxScreen.AddFirstCode -> {
                viewModel.completeOnboarding()
            }
            is OnyxScreen.EditAccount -> {
                viewModel.navigateTo(OnyxScreen.CodeDetail((currentScreen as OnyxScreen.EditAccount).accountId))
            }
            is OnyxScreen.Settings -> {
                viewModel.navigateTo(OnyxScreen.Main)
            }
            is OnyxScreen.BackupSync,
            is OnyxScreen.Trash,
            is OnyxScreen.Profile,
            is OnyxScreen.Licenses -> {
                viewModel.navigateTo(OnyxScreen.Settings)
            }
            is OnyxScreen.TrashDetail -> {
                viewModel.navigateTo(OnyxScreen.Trash)
            }
            is OnyxScreen.Lock -> {
                context.findFragmentActivity()?.moveTaskToBack(true)
            }
            else -> {}
        }
    }

    val competitorImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importCompetitorBackup(uri, navigateToMainOnSuccess = true)
        }
    }

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val codesLabel = stringResource(R.string.nav_tab_codes)
    val settingsLabel = stringResource(R.string.nav_tab_settings)

    val activeTabIndex = if (isRtl) {
        when (currentScreen) {
            is OnyxScreen.Settings -> 0
            is OnyxScreen.Main, is OnyxScreen.EmptyState -> 1
            else -> -1
        }
    } else {
        when (currentScreen) {
            is OnyxScreen.Main, is OnyxScreen.EmptyState -> 0
            is OnyxScreen.Settings -> 1
            else -> -1
        }
    }
    val showBottomBar = activeTabIndex >= 0

    Box(modifier = Modifier.fillMaxSize()) {
        // 2026 Expanding Active-Label Pill Navigation Bar (RTL: Settings on left, Codes on right; LTR: Codes on left, Settings on right)
        if (showBottomBar) {
            val lastBarTab = remember { mutableIntStateOf(activeTabIndex) }
            val currentScreenRef = rememberUpdatedState(currentScreen)
            val accountsEmptyRef = rememberUpdatedState(accounts.isEmpty())
            val navTabs = if (isRtl) {
                listOf(
                    ExpandingLabelPillNavBar.TabItem("settings", settingsLabel, ExpandingLabelPillNavBar.IconType.SETTINGS),
                    ExpandingLabelPillNavBar.TabItem("auth", codesLabel, ExpandingLabelPillNavBar.IconType.SHIELD)
                )
            } else {
                listOf(
                    ExpandingLabelPillNavBar.TabItem("auth", codesLabel, ExpandingLabelPillNavBar.IconType.SHIELD),
                    ExpandingLabelPillNavBar.TabItem("settings", settingsLabel, ExpandingLabelPillNavBar.IconType.SETTINGS)
                )
            }

            key(isRtl, codesLabel, settingsLabel) {
                AndroidView(
                    factory = { ctx ->
                        ExpandingLabelPillNavBar(ctx).apply {
                            configure(
                                tabs = navTabs,
                                mode = ExpandingLabelPillNavBar.BarMode.EXPANDING_LABEL,
                                theme = ExpandingLabelPillNavBar.GlassTheme.dark(),
                                initialIndex = activeTabIndex
                            )
                            lastBarTab.intValue = activeTabIndex
                            onTabSelectedListener = { index, item ->
                                lastBarTab.intValue = index
                                val cur = currentScreenRef.value
                                when (item.id) {
                                    "auth" -> if (cur !is OnyxScreen.Main && cur !is OnyxScreen.EmptyState) {
                                        viewModel.navigateTo(if (accountsEmptyRef.value) OnyxScreen.EmptyState else OnyxScreen.Main)
                                    }
                                    "settings" -> if (cur !is OnyxScreen.Settings) {
                                        viewModel.navigateTo(OnyxScreen.Settings)
                                    }
                                }
                            }
                        }
                    },
                    update = { bar ->
                        if (bar.tag !== backdropSource) {
                            bar.setBackdropSource(
                                sourceView = backdropSource,
                                captureScale = 0.5f,
                                frostBlurRadius = 2.4f,
                                glassOpacity = 0.18f,
                                fallbackBgColor = android.graphics.Color.parseColor("#100B09")
                            )
                            bar.tag = backdropSource
                        }
                        if (lastBarTab.intValue != activeTabIndex) {
                            lastBarTab.intValue = activeTabIndex
                            bar.selectTab(activeTabIndex, animate = true)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .wrapContentSize()
                )
            }
        }

        if (isAddSheetVisible) {
            AddAccountSheet(
                onDismiss = { viewModel.hideAddSheet() },
                onScanQr = { viewModel.navigateTo(OnyxScreen.QrScanner) },
                onManualEntry = { viewModel.navigateTo(OnyxScreen.ManualEntry) },
                onImportOther = { viewModel.navigateTo(OnyxScreen.BackupSync) },
                onImportFromApps = { viewModel.navigateTo(OnyxScreen.MigrationScanner) },
                onImportBackupFile = {
                    viewModel.onSystemPickerLaunched()
                    competitorImportPicker.launch(arrayOf("*/*"))
                }
            )
        }
    }
}

@Composable
private fun OnyxScreenHost(viewModel: OnyxViewModel) {
    val context = LocalContext.current
    val accounts by viewModel.accounts.collectAsState()
    val isAccountsLoading by viewModel.isAccountsLoading.collectAsState()
    val currentScreen by viewModel.currentScreen.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentTimeSeconds by viewModel.currentTimeSeconds.collectAsState()
    val copiedCodeId by viewModel.copiedCodeId.collectAsState()

    val biometricEnabled by viewModel.biometricEnabled.collectAsState()
    val autoLockOption by viewModel.autoLockOption.collectAsState()
    val hideCodesWhenLocked by viewModel.hideCodesWhenLocked.collectAsState()
    val revealedCodeId by viewModel.revealedCodeId.collectAsState()
    val profileName by viewModel.profileName.collectAsState()
    val profileAvatarPath by viewModel.profileAvatarPath.collectAsState()
    val profileAvatarVersion by viewModel.profileAvatarVersion.collectAsState()
    val backupHealth by viewModel.backupHealth.collectAsState()
    val trashedAccounts by viewModel.trashedAccounts.collectAsState()
    val widgetSelectedAccountIds by viewModel.widgetSelectedAccountIds.collectAsState()
    val pinFoldersState by viewModel.pinFoldersState.collectAsState()
    val activeFolderId by viewModel.activeFolderId.collectAsState()
    val isReorderMode by viewModel.isReorderMode.collectAsState()
    val mainToastMessage by viewModel.mainToastMessage.collectAsState()
    var isInlineSearchOpen by remember { mutableStateOf(false) }

    LaunchedEffect(currentScreen) {
        if (currentScreen !is OnyxScreen.Main && isInlineSearchOpen) {
            isInlineSearchOpen = false
            viewModel.clearSearchQuery()
        }
    }

    LaunchedEffect(isReorderMode) {
        if (isReorderMode && isInlineSearchOpen) {
            isInlineSearchOpen = false
            viewModel.clearSearchQuery()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val screen = currentScreen) {
            is OnyxScreen.Lock -> {
                LockScreen(
                    onUnlocked = { viewModel.unlock() }
                )
            }

            is OnyxScreen.Main -> {
                MainScreen(
                    accounts = accounts,
                    currentTimeSeconds = currentTimeSeconds,
                    copiedCodeId = copiedCodeId,
                    isAccountsLoading = isAccountsLoading,
                    hideCodes = hideCodesWhenLocked,
                    revealedCodeId = revealedCodeId,
                    backupHealth = backupHealth,
                    pinFoldersState = pinFoldersState,
                    activeFolderId = activeFolderId,
                    isReorderMode = isReorderMode,
                    inlineSearchQuery = searchQuery,
                    isInlineSearchOpen = isInlineSearchOpen,
                    mainToastMessage = mainToastMessage,
                    onBackupStatusClick = { viewModel.navigateTo(OnyxScreen.BackupSync) },
                    onRevealCode = { viewModel.revealCode(it.id) },
                    onAccountClick = { account ->
                        viewModel.navigateTo(OnyxScreen.CodeDetail(account.id))
                    },
                    onCopyCode = { account ->
                        viewModel.copyCode(context, account)
                    },
                    onIncrementCounter = { account ->
                        viewModel.incrementHotpCounter(account.id)
                    },
                    onAddClick = { viewModel.showAddSheet() },
                    onSelectFolder = { folderId -> viewModel.setActiveFolder(folderId) },
                    onCreateFolder = { name -> viewModel.createFolder(name) },
                    onTogglePin = { account -> viewModel.togglePinAccount(account.id) },
                    onMoveAccountToFolder = { accountId, folderId ->
                        viewModel.moveAccountToFolder(accountId, folderId)
                    },
                    onSetReorderMode = { enabled -> viewModel.setReorderMode(enabled) },
                    onCommitReorder = { pinnedIds, regularIds ->
                        viewModel.commitAccountReorder(pinnedIds, regularIds)
                    },
                    onDeleteAccount = { account ->
                        authenticateMandatory(
                            context = context,
                            titleRes = R.string.detail_biometric_delete_title,
                            subtitle = context.getString(R.string.detail_biometric_delete_subtitle, account.displayTitle),
                            onVerified = { viewModel.deleteAccount(account.id) }
                        )
                    },
                    onInlineSearchOpenChange = { open ->
                        isInlineSearchOpen = open
                        if (!open) viewModel.clearSearchQuery()
                    },
                    onInlineSearchQueryChange = { query ->
                        viewModel.setSearchQuery(query)
                    }
                )
            }

            is OnyxScreen.CodeDetail -> {
                val account = accounts.find { it.id == screen.accountId } ?: accounts.firstOrNull()
                if (account != null) {
                    CodeDetailScreen(
                        account = account,
                        currentTimeSeconds = currentTimeSeconds,
                        isCopied = copiedCodeId == account.id,
                        onBack = { viewModel.navigateTo(OnyxScreen.Main) },
                        onCopy = { viewModel.copyCode(context, account) },
                        onEdit = {
                            authenticateMandatory(
                                context = context,
                                titleRes = R.string.detail_biometric_edit_title,
                                subtitle = context.getString(R.string.detail_biometric_edit_subtitle),
                                onVerified = { viewModel.navigateTo(OnyxScreen.EditAccount(account.id)) }
                            )
                        },
                        onDelete = {
                            authenticateMandatory(
                                context = context,
                                titleRes = R.string.detail_biometric_delete_title,
                                subtitle = context.getString(R.string.detail_biometric_delete_subtitle, account.displayTitle),
                                onVerified = { viewModel.deleteAccount(account.id) }
                            )
                        },
                        onRequestRevealSecret = { onUnlocked ->
                            authenticateMandatory(
                                context = context,
                                titleRes = R.string.detail_biometric_reveal_title,
                                subtitle = context.getString(R.string.detail_biometric_reveal_subtitle),
                                onVerified = onUnlocked
                            )
                        },
                        onCopySecret = { secret -> viewModel.copySecret(context, secret) },
                        onIncrementHotp = { viewModel.incrementHotpCounter(account.id) },
                        isInWidget = account.id in widgetSelectedAccountIds,
                        onToggleWidget = { enabled -> viewModel.setAccountInWidget(account.id, enabled) },
                        onPickCustomIcon = { uri -> viewModel.setAccountCustomIcon(account.id, uri) },
                        onUseBrandIcon = { viewModel.useBrandIconForAccount(account.id) },
                        onRemoveIcon = { viewModel.removeAccountIcon(account.id) },
                        onSystemPickerLaunched = { viewModel.onSystemPickerLaunched() }
                    )
                } else if (!isAccountsLoading) {
                    viewModel.navigateTo(OnyxScreen.Main)
                }
            }

            is OnyxScreen.Search -> {
                SearchScreen(
                    accounts = accounts,
                    searchQuery = searchQuery,
                    currentTimeSeconds = currentTimeSeconds,
                    copiedCodeId = copiedCodeId,
                    onQueryChange = { viewModel.setSearchQuery(it) },
                    onClearQuery = { viewModel.clearSearchQuery() },
                    onAccountClick = { account ->
                        viewModel.navigateTo(OnyxScreen.CodeDetail(account.id))
                    },
                    onCopyCode = { account ->
                        viewModel.copyCode(context, account)
                    },
                    onIncrementCounter = { account ->
                        viewModel.incrementHotpCounter(account.id)
                    },
                    onCancel = {
                        viewModel.clearSearchQuery()
                        viewModel.navigateTo(OnyxScreen.Main)
                    }
                )
            }

            is OnyxScreen.EmptyState -> {
                EmptyStateScreen(
                    onAddFirst = { viewModel.showAddSheet() },
                    onImport = { viewModel.navigateTo(OnyxScreen.BackupSync) }
                )
            }

            is OnyxScreen.QrScanner -> {
                QrScannerScreen(
                    onClose = { viewModel.navigateTo(OnyxScreen.Main) },
                    onManualEntry = { viewModel.navigateTo(OnyxScreen.ManualEntry) },
                    onSystemPickerLaunched = { viewModel.onSystemPickerLaunched() },
                    onScannedResult = { parsed ->
                        viewModel.addAccount(
                            issuer = parsed.issuer,
                            accountName = parsed.accountName,
                            secret = parsed.secret,
                            algorithm = parsed.algorithm,
                            digits = parsed.digits,
                            period = parsed.period,
                            type = parsed.type,
                            counter = parsed.counter
                        )
                    }
                )
            }

            is OnyxScreen.MigrationScanner -> {
                val migrationSession by viewModel.migrationSession.collectAsState()
                MigrationScannerScreen(
                    session = migrationSession,
                    onClose = {
                        viewModel.resetMigrationSession()
                        viewModel.navigateTo(OnyxScreen.Main)
                    },
                    onMigrationScanned = { raw -> viewModel.importMigrationUri(raw) },
                    onFinishPartial = { viewModel.finishPartialMigrationSession() },
                    onSystemPickerLaunched = { viewModel.onSystemPickerLaunched() }
                )
            }

            is OnyxScreen.ManualEntry -> {
                ManualEntryScreen(
                    onCancel = { viewModel.navigateTo(OnyxScreen.Main) },
                    onSave = { issuer, account, secret, alg, dig, per, type, counter, displayName ->
                        viewModel.addAccount(issuer, account, secret, alg, dig, per, type, counter, displayName)
                    }
                )
            }

            is OnyxScreen.EditAccount -> {
                val account = accounts.find { it.id == screen.accountId }
                if (account != null) {
                    ManualEntryScreen(
                        existing = account,
                        onCancel = { viewModel.navigateTo(OnyxScreen.CodeDetail(account.id)) },
                        onSave = { issuer, acc, secret, alg, dig, per, type, counter, displayName ->
                            viewModel.updateAccount(account.id, issuer, acc, secret, alg, dig, per, type, counter, displayName)
                        }
                    )
                } else {
                    viewModel.navigateTo(OnyxScreen.Main)
                }
            }

            is OnyxScreen.Licenses -> {
                LicensesScreen(onBack = { viewModel.navigateTo(OnyxScreen.Settings) })
            }

            is OnyxScreen.Profile -> {
                ProfileScreen(
                    profileName = profileName,
                    profileAvatarPath = profileAvatarPath,
                    profileAvatarVersion = profileAvatarVersion,
                    biometricEnabled = biometricEnabled,
                    backupHealth = backupHealth,
                    onSaveName = { viewModel.updateProfileName(it) },
                    onPickAvatar = { viewModel.updateProfileAvatar(it) },
                    onRemoveAvatar = { viewModel.removeProfileAvatar() },
                    onOpenBackupSync = { viewModel.navigateTo(OnyxScreen.BackupSync) },
                    onSystemPickerLaunched = { viewModel.onSystemPickerLaunched() },
                    onBack = { viewModel.navigateTo(OnyxScreen.Settings) }
                )
            }

            is OnyxScreen.Settings -> {
                SettingsScreen(
                    biometricEnabled = biometricEnabled,
                    autoLockOption = autoLockOption,
                    hideCodesWhenLocked = hideCodesWhenLocked,
                    profileName = profileName,
                    profileAvatarPath = profileAvatarPath,
                    profileAvatarVersion = profileAvatarVersion,
                    unbackedChangesCount = backupHealth.unbackedCount,
                    trashedCount = trashedAccounts.size,
                    onToggleBiometric = { wanted ->
                        val activity = context.findFragmentActivity()
                        when {
                            activity == null -> Unit
                            !BiometricAuthenticator.isAvailable(activity) -> Toast.makeText(
                                context,
                                context.getString(R.string.biometric_unavailable),
                                Toast.LENGTH_LONG
                            ).show()
                            else -> BiometricAuthenticator.authenticate(
                                activity = activity,
                                title = context.getString(
                                    if (wanted) R.string.biometric_enable_title else R.string.biometric_disable_title
                                ),
                                subtitle = context.getString(R.string.biometric_confirm_subtitle),
                                onSuccess = { viewModel.toggleBiometric(wanted) }
                            )
                        }
                    },
                    onAutoLockChange = { viewModel.setAutoLockOption(it) },
                    onToggleHideCodes = { viewModel.toggleHideCodes(it) },
                    onOpenProfile = { viewModel.navigateTo(OnyxScreen.Profile) },
                    onNavigateToBackupSync = { viewModel.navigateTo(OnyxScreen.BackupSync) },
                    onOpenTrash = {
                        authenticateMandatory(
                            context = context,
                            titleRes = R.string.trash_biometric_title,
                            subtitle = context.getString(R.string.trash_biometric_subtitle),
                            onVerified = { viewModel.navigateTo(OnyxScreen.Trash) }
                        )
                    },
                    onOpenWelcome = { viewModel.navigateTo(OnyxScreen.Welcome) },
                    onOpenTotpMath = { viewModel.navigateTo(OnyxScreen.TotpExplanation) },
                    onOpenLicenses = { viewModel.navigateTo(OnyxScreen.Licenses) }
                )
            }

            is OnyxScreen.Trash -> {
                TrashScreen(
                    trashedAccounts = trashedAccounts,
                    onRestore = { accountId -> viewModel.restoreFromTrash(accountId) },
                    onDeleteForever = { accountId -> viewModel.deleteFromTrashPermanently(accountId) },
                    onOpenDetails = { accountId -> viewModel.navigateTo(OnyxScreen.TrashDetail(accountId)) },
                    onBack = { viewModel.navigateTo(OnyxScreen.Settings) }
                )
            }

            is OnyxScreen.TrashDetail -> {
                val trashed = trashedAccounts.find { it.account.id == screen.accountId }
                if (trashed != null) {
                    CodeDetailScreen(
                        account = trashed.account,
                        currentTimeSeconds = currentTimeSeconds,
                        isCopied = false,
                        onBack = { viewModel.navigateTo(OnyxScreen.Trash) },
                        onCopy = {},
                        onEdit = {},
                        onDelete = {},
                        onRequestRevealSecret = { onUnlocked ->
                            authenticateMandatory(
                                context = context,
                                titleRes = R.string.detail_biometric_reveal_title,
                                subtitle = context.getString(R.string.detail_biometric_reveal_subtitle),
                                onVerified = onUnlocked
                            )
                        },
                        onCopySecret = { secret -> viewModel.copySecret(context, secret) },
                        isTrashed = true,
                        trashedDaysRemaining = trashed.daysRemaining(),
                        onRestoreFromTrash = { viewModel.restoreFromTrash(trashed.account.id) }
                    )
                } else {
                    viewModel.navigateTo(OnyxScreen.Trash)
                }
            }

            is OnyxScreen.BackupSync -> {
                val vaultResult by viewModel.vaultResult.collectAsState()
                val qrExportState by viewModel.qrExportState.collectAsState()
                BackupSyncScreen(
                    accountsCount = accounts.size,
                    folderManager = viewModel.vaultFolders,
                    vaultResult = vaultResult,
                    qrExportState = qrExportState,
                    backupHealth = backupHealth,
                    onExport = { viewModel.exportVault(it) },
                    onImport = { uri, pwd -> viewModel.importVault(uri, pwd) },
                    onClearResult = { viewModel.clearVaultResult() },
                    onStartQrExport = {
                        authenticateMandatory(
                            context = context,
                            titleRes = R.string.qr_export_biometric_title,
                            subtitle = context.getString(R.string.qr_export_biometric_subtitle),
                            onVerified = { viewModel.prepareQrExport() }
                        )
                    },
                    onRequireVaultExportAuth = { onVerified ->
                        authenticateMandatory(
                            context = context,
                            titleRes = R.string.backup_biometric_export_title,
                            subtitle = context.getString(R.string.backup_biometric_export_subtitle),
                            onVerified = onVerified
                        )
                    },
                    onRequireAutoBackupAuth = { onVerified ->
                        authenticateMandatory(
                            context = context,
                            titleRes = R.string.backup_biometric_auto_title,
                            subtitle = context.getString(R.string.backup_biometric_auto_subtitle),
                            onVerified = onVerified
                        )
                    },
                    onEnableAutoBackup = { pwd -> viewModel.enableAutoBackup(pwd) },
                    onDisableAutoBackup = { viewModel.disableAutoBackup() },
                    onImportCompetitorFile = { uri -> viewModel.importCompetitorBackup(uri, navigateToMainOnSuccess = false) },
                    onClearQrExport = { viewModel.clearQrExportState() },
                    onWipeAllAccounts = { viewModel.wipeAllAccountsAfterExport() },
                    onSystemPickerLaunched = { viewModel.onSystemPickerLaunched() },
                    onBack = { viewModel.navigateTo(OnyxScreen.Settings) }
                )
            }

            is OnyxScreen.Welcome -> {
                WelcomeScreen(
                    onContinue = { viewModel.navigateTo(OnyxScreen.TotpExplanation) },
                    onSkip = { viewModel.completeOnboarding() }
                )
            }

            is OnyxScreen.TotpExplanation -> {
                TotpExplanationScreen(
                    currentTimeSeconds = currentTimeSeconds,
                    onContinue = { viewModel.navigateTo(OnyxScreen.AddFirstCode) },
                    onSkip = { viewModel.completeOnboarding() },
                    onBack = { viewModel.navigateTo(OnyxScreen.Welcome) }
                )
            }

            is OnyxScreen.AddFirstCode -> {
                AddFirstCodeScreen(
                    currentTimeSeconds = currentTimeSeconds,
                    onAddFirst = { viewModel.completeOnboarding(); viewModel.showAddSheet() },
                    onDoLater = { viewModel.completeOnboarding() },
                    onSettingsClick = { viewModel.completeOnboarding(OnyxScreen.Settings) }
                )
            }
        }
    }
}

private fun authenticateMandatory(
    context: Context,
    titleRes: Int,
    subtitle: String,
    onVerified: () -> Unit
) {
    val activity = context.findFragmentActivity() ?: return
    if (!BiometricAuthenticator.isAvailable(activity)) {
        Toast.makeText(
            context,
            context.getString(R.string.biometric_unavailable),
            Toast.LENGTH_LONG
        ).show()
        return
    }
    BiometricAuthenticator.authenticate(
        activity = activity,
        title = context.getString(titleRes),
        subtitle = subtitle,
        onSuccess = onVerified
    )
}

/**
 * Only non-sensitive informational/profile/settings screens allow screenshots & screen recording:
 * Profile & Security, Settings, Welcome, and How TOTP Works.
 * All OTP, scanner, key-entry, backup, and lock screens — plus any open Add Account sheet — remain
 * strictly protected by FLAG_SECURE.
 */
internal fun isScreenshotAllowedForScreen(
    screen: OnyxScreen,
    isAddSheetVisible: Boolean
): Boolean {
    if (isAddSheetVisible) return false
    return when (screen) {
        is OnyxScreen.Profile,
        is OnyxScreen.Settings,
        is OnyxScreen.Welcome,
        is OnyxScreen.TotpExplanation -> true
        else -> false
    }
}

