package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.ui.components.AccountCodeCard
import com.example.ui.components.CardShape
import com.example.ui.components.CopiedToast
import com.example.ui.components.FloatingCapsuleHeader
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.formatBackupTimestamp
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.*
import com.example.vault.BackupHealthTracker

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
    onBackupStatusClick: () -> Unit = {},
    onRevealCode: (OnyxAccount) -> Unit = {},
    onAccountClick: (OnyxAccount) -> Unit,
    onCopyCode: (OnyxAccount) -> Unit,
    onIncrementCounter: (OnyxAccount) -> Unit = {},
    onSearchClick: () -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val invalidCodeLabel = stringResource(R.string.invalid_code_label)

    val bgColor = MaterialTheme.colorScheme.background
    val listState = rememberLazyListState()
    val fadeTriggerPx = with(LocalDensity.current) { 28.dp.toPx().coerceAtLeast(1f) }
    val scrollProgress: () -> Float = {
        if (listState.firstVisibleItemIndex > 0) 1f
        else (listState.firstVisibleItemScrollOffset / fadeTriggerPx).coerceIn(0f, 1f)
    }
    val topOffset = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
        .coerceAtLeast(14.dp)

    OnyxAtmosphericBackground(
        modifier = modifier,
        topGlowIntensity = 1.05f
    ) {
        // The list scrolls beneath the floating header and the bottom controls.
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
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

            // Subtitle Count & Real Storage / Backup Status
            if (!(isAccountsLoading && accounts.isEmpty())) {
                item {
                    val countLabel = if (accounts.isEmpty()) {
                        stringResource(R.string.no_accounts)
                    } else {
                        pluralStringResource(R.plurals.accounts_count, accounts.size, accounts.size)
                    }
                    val statusText = when {
                        accounts.isEmpty() || backupHealth == null -> stringResource(R.string.main_sync_status, countLabel)
                        backupHealth.level == BackupHealthTracker.HealthLevel.HEALTHY && backupHealth.lastBackupTimestampMs > 0L -> {
                            stringResource(
                                R.string.main_status_backed_up,
                                countLabel,
                                formatBackupTimestamp(context, backupHealth.lastBackupTimestampMs)
                            )
                        }
                        backupHealth.level == BackupHealthTracker.HealthLevel.NEEDS_UPDATE -> {
                            stringResource(R.string.main_status_needs_backup, countLabel)
                        }
                        else -> stringResource(R.string.main_sync_status, countLabel)
                    }
                    val statusColor = if (backupHealth?.level == BackupHealthTracker.HealthLevel.NEEDS_UPDATE && accounts.isNotEmpty()) {
                        SystemOrange
                    } else {
                        SecondaryLabel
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
                                if (accounts.isNotEmpty()) Modifier.clickable { onBackupStatusClick() } else Modifier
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
            } else {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onyxCardSurface(CardShape)
                    ) {
                        accounts.forEachIndexed { index, account ->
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

                            AccountCodeCard(
                                account = account,
                                formattedCode = shownCode,
                                remainingSeconds = remainingSeconds,
                                isCopied = isCopied,
                                onCopy = { if (masked) onRevealCode(account) else onCopyCode(account) },
                                onOpenDetails = { onAccountClick(account) },
                                onIncrementCounter = if (account.isHotp) ({ onIncrementCounter(account) }) else null
                            )

                            if (index < accounts.size - 1) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = Separator,
                                    modifier = Modifier.padding(horizontal = 16.dp)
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

        // Two distinct floating capsules: brand on leading edge, search on trailing edge.
        FloatingCapsuleHeader(
            startContent = {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Label
                    )
                }
            },
            endContent = {
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier.testTag("search_icon_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.cd_search_codes),
                        tint = SecondaryLabel,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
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

        CopiedToast(
            visible = copiedCodeId != null,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
