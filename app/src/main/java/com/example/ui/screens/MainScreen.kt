package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.ui.zIndex
import com.example.R
import com.example.crypto.TotpGenerator
import com.example.data.FolderValidationResult
import com.example.data.PinFoldersMerger
import com.example.data.PinFoldersState
import com.example.model.OnyxAccount
import com.example.ui.components.AccountCodeCard
import com.example.ui.components.ActiveMainMenu
import com.example.ui.components.CardShape
import com.example.ui.components.ConfigureEdgeToEdgeDialogWindow
import com.example.ui.components.CopiedToast
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.PinFoldersHeaderCapsule
import com.example.ui.components.PinFoldersMenuOverlay
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.formatBackupTimestamp
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.components.rememberPinFoldersReorderState
import com.example.ui.components.reorderGripDragHandle
import com.example.ui.theme.*
import com.example.vault.BackupHealthTracker
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun MainScreen(
    accounts: List<OnyxAccount>,
    currentTimeSeconds: Long,
    copiedCodeId: String?,
    isAccountsLoading: Boolean = false,
    /** When true, codes are hidden behind dots until the card is tapped once. */
    hideCodes: Boolean = false,
    revealedCodeId: String? = null,
    backupHealth: BackupHealthTracker.Status? = null,
    pinFoldersState: PinFoldersState = PinFoldersState(),
    activeFolderId: String? = null,
    isReorderMode: Boolean = false,
    inlineSearchQuery: String = "",
    isInlineSearchOpen: Boolean = false,
    mainToastMessage: String? = null,
    onBackupStatusClick: () -> Unit = {},
    onRevealCode: (OnyxAccount) -> Unit = {},
    onAccountClick: (OnyxAccount) -> Unit,
    onCopyCode: (OnyxAccount) -> Unit,
    onIncrementCounter: (OnyxAccount) -> Unit = {},
    onSearchClick: () -> Unit = {},
    onAddClick: () -> Unit,
    onSelectFolder: (String?) -> Unit = {},
    onCreateFolder: (String) -> FolderValidationResult = { FolderValidationResult.Empty },
    onTogglePin: (OnyxAccount) -> Unit = {},
    onMoveAccountToFolder: (accountId: String, folderId: String?) -> Unit = { _, _ -> },
    onSetReorderMode: (Boolean) -> Unit = {},
    onCommitReorder: (pinnedIds: List<String>, regularIds: List<String>) -> Unit = { _, _ -> },
    onDeleteAccount: (OnyxAccount) -> Unit = {},
    onInlineSearchOpenChange: (Boolean) -> Unit = {},
    onInlineSearchQueryChange: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val invalidCodeLabel = stringResource(R.string.invalid_code_label)

    val bgColor = MaterialTheme.colorScheme.background
    val listState = rememberLazyListState()
    val fadeTriggerPx = with(LocalDensity.current) { 28.dp.toPx().coerceAtLeast(1f) }

    var activeMenu by remember { mutableStateOf<ActiveMainMenu?>(null) }
    var filterAnchorBounds by remember { mutableStateOf(Rect.Zero) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var pendingDeleteAccount by remember { mutableStateOf<OnyxAccount?>(null) }

    val isRowLifted = activeMenu is ActiveMainMenu.RowActions || activeMenu is ActiveMainMenu.MoveToFolder
    val liftedAccountId = when (val m = activeMenu) {
        is ActiveMainMenu.RowActions -> m.account.id
        is ActiveMainMenu.MoveToFolder -> m.account.id
        else -> null
    }

    val scrollProgress: () -> Float = {
        if (isRowLifted) {
            0f
        } else if (listState.firstVisibleItemIndex > 0) {
            1f
        } else {
            (listState.firstVisibleItemScrollOffset / fadeTriggerPx).coerceIn(0f, 1f)
        }
    }

    val topOffset = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
        .coerceAtLeast(14.dp)

    val hazeState = remember { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) HazeState() else null }

    val visibleAccounts = remember(accounts, pinFoldersState, activeFolderId, inlineSearchQuery) {
        PinFoldersMerger.buildVisibleSections(
            accounts = accounts,
            state = pinFoldersState,
            activeFolderId = activeFolderId,
            query = inlineSearchQuery
        )
    }

    val folderCounts = remember(accounts, pinFoldersState) {
        val counts = HashMap<String, Int>()
        val activeIds = accounts.map { it.id }.toSet()
        pinFoldersState.accountFolderMap.forEach { (accId, folderId) ->
            if (accId in activeIds) {
                counts[folderId] = (counts[folderId] ?: 0) + 1
            }
        }
        counts
    }
    val activeFolder = remember(pinFoldersState.folders, activeFolderId) {
        pinFoldersState.folders.firstOrNull { it.id == activeFolderId }
    }
    val pinnedSet = remember(pinFoldersState.pinnedIds) { pinFoldersState.pinnedIds.toHashSet() }
    val reorderState = rememberPinFoldersReorderState(
        listState = listState,
        pinnedAccounts = visibleAccounts.pinned,
        regularAccounts = visibleAccounts.regular
    )
    val displayPinned = if (isReorderMode) reorderState.workingPinned else visibleAccounts.pinned
    val displayRegular = if (isReorderMode) reorderState.workingRegular else visibleAccounts.regular

    // Back gesture clears inline search or exits reorder mode when no menu/dialog is open
    BackHandler(enabled = activeMenu == null && !showCreateFolderDialog && (isInlineSearchOpen || isReorderMode)) {
        when {
            isReorderMode -> onSetReorderMode(false)
            isInlineSearchOpen -> {
                onInlineSearchQueryChange("")
                onInlineSearchOpenChange(false)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        OnyxAtmosphericBackground(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hazeState != null) {
                        Modifier.hazeSource(hazeState)
                    } else {
                        Modifier
                    }
                ),
            topGlowIntensity = 1.05f
        ) {
            // Scrollable account list beneath floating header & bottom nav bar
            LazyColumn(
                state = listState,
                userScrollEnabled = reorderState.draggedId == null,
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        reorderState.viewportBoundsInRoot = coords.boundsInRoot()
                    }
                    .progressiveTopBlurContent(
                        backgroundColor = bgColor,
                        topOffset = topOffset,
                        scrollProgress = scrollProgress,
                    ),
                contentPadding = PaddingValues(
                    top = topOffset + 88.dp,
                    bottom = 208.dp,
                    start = 16.dp,
                    end = 16.dp
                )
            ) {
                item {
                    OnyxHorizontalText(
                        text = stringResource(R.string.main_title),
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        minFontSize = 18.sp,
                        color = Label,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                }

                // Conditional subtitle: Reorder guide -> Folder count -> Onyx real storage/backup status
                if (!(isAccountsLoading && accounts.isEmpty())) {
                    item {
                        val (statusText, statusColor, isClickable) = when {
                            isReorderMode -> Triple(
                                stringResource(R.string.pf_reorder_subline),
                                SecondaryLabel,
                                false
                            )
                            activeFolder != null -> Triple(
                                stringResource(
                                    R.string.pf_folder_subline,
                                    activeFolder.name,
                                    visibleAccounts.totalVisibleCount
                                ),
                                SecondaryLabel,
                                false
                            )
                            else -> {
                                val countLabel = if (accounts.isEmpty()) {
                                    stringResource(R.string.no_accounts)
                                } else {
                                    pluralStringResource(R.plurals.accounts_count, accounts.size, accounts.size)
                                }
                                val txt = when {
                                    accounts.isEmpty() || backupHealth == null ->
                                        stringResource(R.string.main_sync_status, countLabel)
                                    backupHealth.level == BackupHealthTracker.HealthLevel.HEALTHY && backupHealth.lastBackupTimestampMs > 0L ->
                                        stringResource(
                                            R.string.main_status_backed_up,
                                            countLabel,
                                            formatBackupTimestamp(context, backupHealth.lastBackupTimestampMs)
                                        )
                                    backupHealth.level == BackupHealthTracker.HealthLevel.NEEDS_UPDATE ->
                                        stringResource(R.string.main_status_needs_backup, countLabel)
                                    else ->
                                        stringResource(R.string.main_sync_status, countLabel)
                                }
                                val col = if (backupHealth?.level == BackupHealthTracker.HealthLevel.NEEDS_UPDATE && accounts.isNotEmpty()) {
                                    SystemOrange
                                } else {
                                    SecondaryLabel
                                }
                                Triple(txt, col, accounts.isNotEmpty())
                            }
                        }

                        OnyxHorizontalText(
                            text = statusText,
                            fontFamily = ThmanyahSerifTextFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.sp,
                            minFontSize = 11.sp,
                            color = statusColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isClickable) Modifier.clickable { onBackupStatusClick() } else Modifier
                                )
                                .padding(bottom = 12.dp)
                                .testTag("main_storage_status_text")
                        )
                    }
                }

                // Accounts List Container
                if (isAccountsLoading && accounts.isEmpty()) {
                    // Vault decryption finishes in background without flashing an empty-state placeholder
                } else if (accounts.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.main_empty_hint),
                                fontFamily = ThmanyahSerifTextFamily,
                                fontSize = 15.sp,
                                color = SecondaryLabel
                            )
                        }
                    }
                } else if (visibleAccounts.totalVisibleCount == 0) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onyxCardSurface(CardShape)
                                .padding(horizontal = 20.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.pf_empty_folder),
                                fontFamily = ThmanyahSerifTextFamily,
                                fontSize = 15.sp,
                                color = SecondaryLabel,
                                modifier = Modifier.testTag("pf_empty_folder_text")
                            )
                        }
                    }
                } else {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onyxCardSurface(CardShape)
                        ) {
                            if (visibleAccounts.showSectionHeaders) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 2.dp)
                                        .testTag("pf_section_pinned"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_pf_pin),
                                        contentDescription = null,
                                        tint = OnyxAccentBright,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.pf_section_pinned),
                                        fontFamily = ThmanyahSansFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = SystemGray
                                    )
                                }
                            }

                            displayPinned.forEachIndexed { index, account ->
                                key(account.id) {
                                    val prevIsLifted = index > 0 && displayPinned[index - 1].id == liftedAccountId
                                    val isThisLifted = account.id == liftedAccountId
                                    if (index > 0 && !prevIsLifted && !isThisLifted) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = Separator,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                    MainAccountRowSlot(
                                        account = account,
                                        currentTimeSeconds = currentTimeSeconds,
                                        invalidCodeLabel = invalidCodeLabel,
                                        copiedCodeId = copiedCodeId,
                                        hideCodes = hideCodes,
                                        revealedCodeId = revealedCodeId,
                                        isPinned = true,
                                        isReorderMode = isReorderMode,
                                        reorderState = reorderState,
                                        onRevealCode = onRevealCode,
                                        onAccountClick = onAccountClick,
                                        onCopyCode = onCopyCode,
                                        onIncrementCounter = onIncrementCounter,
                                        onLongPress = { rowBounds, pressRoot, shownCode, remSec ->
                                            activeMenu = ActiveMainMenu.RowActions(
                                                account = account,
                                                formattedCode = shownCode,
                                                remainingSeconds = remSec,
                                                rowBoundsInRoot = rowBounds,
                                                pressXInRoot = pressRoot.x
                                            )
                                        },
                                        onCommitReorder = onCommitReorder
                                    )
                                }
                            }

                            if (visibleAccounts.showSectionHeaders) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 2.dp)
                                        .testTag("pf_section_accounts"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.pf_section_accounts),
                                        fontFamily = ThmanyahSansFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = SystemGray
                                    )
                                }
                            }

                            displayRegular.forEachIndexed { index, account ->
                                key(account.id) {
                                    val prevIsLifted = index > 0 && displayRegular[index - 1].id == liftedAccountId
                                    val isThisLifted = account.id == liftedAccountId
                                    val needsTopDivider = if (index > 0) {
                                        !prevIsLifted && !isThisLifted
                                    } else {
                                        // Only divide from pinned when no section header sits between them
                                        false
                                    }
                                    if (needsTopDivider) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = Separator,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                    MainAccountRowSlot(
                                        account = account,
                                        currentTimeSeconds = currentTimeSeconds,
                                        invalidCodeLabel = invalidCodeLabel,
                                        copiedCodeId = copiedCodeId,
                                        hideCodes = hideCodes,
                                        revealedCodeId = revealedCodeId,
                                        isPinned = account.id in pinnedSet,
                                        isReorderMode = isReorderMode,
                                        reorderState = reorderState,
                                        onRevealCode = onRevealCode,
                                        onAccountClick = onAccountClick,
                                        onCopyCode = onCopyCode,
                                        onIncrementCounter = onIncrementCounter,
                                        onLongPress = { rowBounds, pressRoot, shownCode, remSec ->
                                            activeMenu = ActiveMainMenu.RowActions(
                                                account = account,
                                                formattedCode = shownCode,
                                                remainingSeconds = remSec,
                                                rowBoundsInRoot = rowBounds,
                                                pressXInRoot = pressRoot.x
                                            )
                                        },
                                        onCommitReorder = onCommitReorder
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ProgressiveTopBlurOverlay(
                backgroundColor = bgColor,
                topOffset = topOffset,
                scrollProgress = scrollProgress,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(18f),
            )

            // Compact Floating Header Capsule (Brand pill + Filter/Done + Inline Search)
            PinFoldersHeaderCapsule(
                hasActiveFilter = activeFolderId != null,
                isCategoryMenuOpen = activeMenu is ActiveMainMenu.Categories,
                isReorderMode = isReorderMode,
                isSearchOpen = isInlineSearchOpen,
                searchQuery = inlineSearchQuery,
                onFilterOrDoneClick = {
                    if (isReorderMode) {
                        onSetReorderMode(false)
                    } else if (activeMenu is ActiveMainMenu.Categories) {
                        activeMenu = null
                    } else {
                        activeMenu = ActiveMainMenu.Categories(filterAnchorBounds)
                    }
                },
                onFilterButtonBoundsChanged = { filterAnchorBounds = it },
                onSearchToggleClick = {
                    if (isInlineSearchOpen) {
                        onInlineSearchQueryChange("")
                        onInlineSearchOpenChange(false)
                    } else {
                        onInlineSearchOpenChange(true)
                        onSearchClick()
                    }
                },
                onSearchQueryChange = onInlineSearchQueryChange,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(20f)
            )

            // Keep one clear add action, lifted above the navigation capsule.
            FloatingActionButton(
                onClick = onAddClick,
                shape = CircleShape,
                containerColor = OnyxAccent,
                contentColor = OnOnyxAccent,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .testTag("fab_add_account")
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 100.dp)
                    .size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_add_account),
                    modifier = Modifier.size(28.dp),
                    tint = OnOnyxAccent
                )
            }
        }

        // Dense Regular-material Dropdown Menus + Scrim + Lifted Row Overlay (rendered outside hazeSource!)
        PinFoldersMenuOverlay(
            activeMenu = activeMenu,
            folders = pinFoldersState.folders,
            totalAccountsCount = accounts.size,
            folderCounts = folderCounts,
            activeFolderId = activeFolderId,
            pinnedIds = pinnedSet,
            accountFolderMap = pinFoldersState.accountFolderMap,
            hazeState = hazeState,
            onDismiss = { activeMenu = null },
            onSelectFolder = { folderId ->
                onSelectFolder(folderId)
            },
            onCreateNewFolderClick = {
                showCreateFolderDialog = true
            },
            onCopyCode = onCopyCode,
            onTogglePin = onTogglePin,
            onOpenMoveSubmenu = { rowMenu ->
                activeMenu = ActiveMainMenu.MoveToFolder(
                    account = rowMenu.account,
                    formattedCode = rowMenu.formattedCode,
                    remainingSeconds = rowMenu.remainingSeconds,
                    rowBoundsInRoot = rowMenu.rowBoundsInRoot,
                    pressXInRoot = rowMenu.pressXInRoot
                )
            },
            onMoveAccountToFolder = onMoveAccountToFolder,
            onEnterReorderMode = {
                onInlineSearchQueryChange("")
                onInlineSearchOpenChange(false)
                onSetReorderMode(true)
            },
            onDeleteAccount = { account ->
                pendingDeleteAccount = account
            },
            currentTimeSeconds = currentTimeSeconds,
            hideCodes = hideCodes,
            revealedCodeId = revealedCodeId,
            invalidCodeLabel = invalidCodeLabel
        )

        CopiedToast(
            visible = copiedCodeId != null || mainToastMessage != null,
            text = mainToastMessage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(50f)
        )
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onConfirmCreate = onCreateFolder
        )
    }

    pendingDeleteAccount?.let { accountToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAccount = null },
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
            containerColor = SecondarySystemBackground,
            shape = CardShape,
            title = {
                ConfigureEdgeToEdgeDialogWindow()
                Text(
                    text = stringResource(R.string.detail_delete_confirm_title, accountToDelete.displayTitle),
                    fontFamily = ThmanyahSerifDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    color = Label
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.detail_delete_confirm_message),
                    fontFamily = ThmanyahSerifTextFamily,
                    color = SecondaryLabel
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteAccount = null
                        onDeleteAccount(accountToDelete)
                    },
                    modifier = Modifier.testTag("pf_delete_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = SystemRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAccount = null }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        fontFamily = ThmanyahSansFamily,
                        color = OnyxAccent
                    )
                }
            }
        )
    }
}

@Composable
private fun MainAccountRowSlot(
    account: OnyxAccount,
    currentTimeSeconds: Long,
    invalidCodeLabel: String,
    copiedCodeId: String?,
    hideCodes: Boolean,
    revealedCodeId: String?,
    isPinned: Boolean,
    isReorderMode: Boolean,
    reorderState: com.example.ui.components.PinFoldersReorderState,
    onRevealCode: (OnyxAccount) -> Unit,
    onAccountClick: (OnyxAccount) -> Unit,
    onCopyCode: (OnyxAccount) -> Unit,
    onIncrementCounter: (OnyxAccount) -> Unit,
    onLongPress: (rowBounds: Rect, pressRoot: androidx.compose.ui.geometry.Offset, shownCode: String, remainingSeconds: Int) -> Unit,
    onCommitReorder: (pinnedIds: List<String>, regularIds: List<String>) -> Unit
) {
    val code = TotpGenerator.generateCodeForAccountOrNull(
        account = account,
        timeSeconds = currentTimeSeconds
    )
    val formattedCode = code?.let { TotpGenerator.formatCodeWithDot(it) } ?: invalidCodeLabel
    val remainingSeconds = TotpGenerator.getRemainingSeconds(account.effectivePeriod, currentTimeSeconds)
    val isCopied = copiedCodeId == account.id
    val masked = hideCodes && revealedCodeId != account.id && code != null
    val shownCode = if (masked) {
        when {
            account.isSteam -> "•••••"
            account.digits == 8 -> "•••• · ••••"
            else -> "••• · •••"
        }
    } else formattedCode

    var localBounds by remember { mutableStateOf(Rect.Zero) }
    val isDragging = reorderState.draggedId == account.id
    val translation = if (isReorderMode) reorderState.visualTranslationY(account.id) else 0f

    val dragModifier = if (isReorderMode) {
        Modifier.reorderGripDragHandle(
            accountId = account.id,
            isPinned = isPinned,
            reorderState = reorderState,
            rowBoundsProvider = { localBounds },
            onCommitReorder = onCommitReorder
        )
    } else {
        Modifier
    }

    AccountCodeCard(
        account = account,
        formattedCode = shownCode,
        remainingSeconds = remainingSeconds,
        isCopied = isCopied,
        onCopy = { if (masked) onRevealCode(account) else onCopyCode(account) },
        onOpenDetails = { onAccountClick(account) },
        onIncrementCounter = if (account.isHotp) ({ onIncrementCounter(account) }) else null,
        isPinned = isPinned,
        isReorderMode = isReorderMode,
        isDragging = isDragging,
        onLongPress = { bounds, pressOffset ->
            onLongPress(bounds, pressOffset, shownCode, remainingSeconds)
        },
        dragHandleModifier = dragModifier,
        modifier = Modifier
            .zIndex(if (isDragging) 5f else 0f)
            .onGloballyPositioned { coords ->
                val b = coords.boundsInRoot()
                localBounds = b
                reorderState.updateRowBounds(account.id, b)
            }
            .graphicsLayer {
                translationY = translation
            }
    )
}
