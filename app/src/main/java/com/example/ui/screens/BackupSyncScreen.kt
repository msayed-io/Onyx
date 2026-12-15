package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.components.CapsuleCloseButton
import com.example.ui.components.CardShape
import com.example.ui.components.ConfigureEdgeToEdgeDialogWindow
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.IosSwitch
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.formatBackupTimestamp
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.*
import com.example.vault.BackupHealthTracker
import com.example.vault.VaultFolderManager
import com.example.viewmodel.OnyxViewModel

/**
 * Backup screen — everything here is REAL:
 *  • folder: the user grants a location once; an official "Onyx" folder is created inside it.
 *  • export: AES-256-GCM encrypted ".ox" vault written into that folder (biometric-gated).
 *  • auto-backup: user-chosen password protected by Android Keystore updates Onyx-AutoBackup.ox.
 *  • import: system file picker -> password -> decrypt -> merge.
 */
@Composable
fun BackupSyncScreen(
    accountsCount: Int,
    folderManager: VaultFolderManager,
    vaultResult: OnyxViewModel.VaultResult?,
    qrExportState: OnyxViewModel.QrExportState,
    onExport: (password: CharArray) -> Unit,
    onImport: (uri: Uri, password: CharArray) -> Unit,
    onClearResult: () -> Unit,
    onStartQrExport: () -> Unit,
    onClearQrExport: () -> Unit,
    onWipeAllAccounts: () -> Unit,
    onSystemPickerLaunched: () -> Unit,
    onBack: () -> Unit,
    backupHealth: BackupHealthTracker.Status = BackupHealthTracker.Status(
        level = BackupHealthTracker.HealthLevel.NO_ACCOUNTS,
        totalAccounts = accountsCount,
        unbackedCount = accountsCount,
        lastBackupTimestampMs = 0L,
        lastBackupPath = "",
        autoBackupEnabled = false,
        hasStoredAutoPassword = false
    ),
    onRequireVaultExportAuth: (onVerified: () -> Unit) -> Unit = { it() },
    onRequireAutoBackupAuth: (onVerified: () -> Unit) -> Unit = { it() },
    onEnableAutoBackup: (password: CharArray) -> Unit = {},
    onDisableAutoBackup: () -> Unit = {},
    onImportCompetitorFile: (Uri) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var folderReady by remember { mutableStateOf(folderManager.grantedTreeUri != null) }
    var pendingAction by remember { mutableStateOf<PendingAction?>(null) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showAutoBackupSheet by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    var showPostExportDialog by remember { mutableStateOf(false) }
    var showRadicalDeleteDialog by remember { mutableStateOf(false) }
    var pickedImportUri by remember { mutableStateOf<Uri?>(null) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            folderManager.persistTree(uri)
            folderReady = true
            when (pendingAction) {
                PendingAction.EXPORT -> showExportSheet = true
                PendingAction.AUTO_BACKUP -> showAutoBackupSheet = true
                null -> Unit
            }
        }
        pendingAction = null
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedImportUri = uri
    }
    val competitorFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportCompetitorFile(uri)
    }

    fun startExport() {
        if (folderManager.grantedTreeUri == null) {
            pendingAction = PendingAction.EXPORT
            onSystemPickerLaunched()
            folderPicker.launch(null)
        } else {
            showExportSheet = true
        }
    }

    fun startAutoBackupSetup() {
        if (folderManager.grantedTreeUri == null) {
            pendingAction = PendingAction.AUTO_BACKUP
            onSystemPickerLaunched()
            folderPicker.launch(null)
        } else {
            showAutoBackupSheet = true
        }
    }

    val accountsCountText = pluralStringResource(R.plurals.accounts_count, accountsCount, accountsCount)

    val bgColor = MaterialTheme.colorScheme.background
    val scrollState = rememberScrollState()
    val fadeTriggerPx = with(LocalDensity.current) { 28.dp.toPx().coerceAtLeast(1f) }
    val scrollProgress: () -> Float = { (scrollState.value / fadeTriggerPx).coerceIn(0f, 1f) }
    val topOffset = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
        .coerceAtLeast(14.dp)

    OnyxAtmosphericBackground(
        modifier = modifier,
        topGlowIntensity = 1.0f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .progressiveTopBlurContent(
                    backgroundColor = bgColor,
                    topOffset = topOffset,
                    scrollProgress = scrollProgress,
                )
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(top = topOffset + 88.dp, bottom = 32.dp, start = 16.dp, end = 16.dp)
        ) {
            OnyxHorizontalText(
                text = stringResource(R.string.backup_status_format, accountsCountText),
                fontFamily = ThmanyahSerifTextFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                minFontSize = 12.sp,
                color = SecondaryLabel,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, bottom = 16.dp)
            )

            // ---- Backup Health Card ----
            SectionHeader(stringResource(R.string.backup_section_health))
            BackupHealthCard(
                backupHealth = backupHealth,
                accountsCount = accountsCount,
                accountsCountText = accountsCountText,
                timestampLabel = formatBackupTimestamp(context, backupHealth.lastBackupTimestampMs),
                onBackupNow = { onRequireVaultExportAuth { startExport() } }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ---- Folder ----
            SectionHeader(stringResource(R.string.backup_section_folder))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
            ) {
                ActionRow(
                    icon = Icons.Outlined.Folder,
                    title = stringResource(if (folderReady) R.string.backup_folder_ready_title else R.string.backup_folder_pick_title),
                    subtitle = stringResource(if (folderReady) R.string.backup_folder_ready_subtitle else R.string.backup_folder_pick_subtitle),
                    testTag = "backup_choose_folder",
                    trailing = {
                        if (folderReady) {
                            Icon(Icons.Outlined.Check, null, tint = SystemGreen, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = TertiaryLabel, modifier = Modifier.size(18.dp))
                        }
                    },
                    onClick = { pendingAction = null; onSystemPickerLaunched(); folderPicker.launch(null) }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ---- Transfer to another authenticator via QR ----
            SectionHeader(stringResource(R.string.backup_section_transfer))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
            ) {
                ActionRow(
                    icon = Icons.Outlined.QrCode2,
                    title = stringResource(R.string.backup_export_qr_title),
                    subtitle = stringResource(R.string.backup_export_qr_subtitle),
                    testTag = "backup_export_qr_btn",
                    onClick = { onStartQrExport() }
                )
                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))
                ActionRow(
                    icon = Icons.Outlined.UploadFile,
                    title = stringResource(R.string.backup_import_apps_title),
                    subtitle = stringResource(R.string.backup_import_apps_subtitle),
                    testTag = "backup_import_competitor_btn",
                    onClick = {
                        onSystemPickerLaunched()
                        competitorFilePicker.launch(arrayOf("*/*"))
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ---- Vault ----
            SectionHeader(stringResource(R.string.backup_section_vault))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
            ) {
                ActionRow(
                    icon = Icons.Outlined.Lock,
                    title = stringResource(R.string.backup_export_title),
                    subtitle = stringResource(R.string.backup_export_subtitle),
                    testTag = "backup_export_vault_btn",
                    onClick = { onRequireVaultExportAuth { startExport() } }
                )
                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))
                ActionRow(
                    icon = Icons.Outlined.UploadFile,
                    title = stringResource(R.string.backup_import_title),
                    subtitle = stringResource(R.string.backup_import_subtitle),
                    testTag = "backup_import_vault_btn",
                    onClick = { pickedImportUri = null; showImportSheet = true }
                )
                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    (if (backupHealth.autoBackupEnabled) SystemGreen else OnyxAccent).copy(alpha = 0.14f),
                                    OnyxShapes.InnerBadge
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Autorenew,
                                contentDescription = null,
                                tint = if (backupHealth.autoBackupEnabled) SystemGreen else OnyxAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            OnyxHorizontalText(
                                text = stringResource(R.string.backup_auto_title),
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = Label,
                                minFontSize = 13.sp
                            )
                            Text(
                                text = stringResource(
                                    if (backupHealth.autoBackupEnabled) R.string.backup_auto_subtitle_on
                                    else R.string.backup_auto_subtitle_off
                                ),
                                fontFamily = ThmanyahSerifTextFamily,
                                fontSize = 12.sp,
                                color = SecondaryLabel
                            )
                        }
                    }
                    IosSwitch(
                        checked = backupHealth.autoBackupEnabled,
                        onCheckedChange = { wanted ->
                            if (wanted) {
                                onRequireAutoBackupAuth { startAutoBackupSetup() }
                            } else {
                                onRequireAutoBackupAuth { onDisableAutoBackup() }
                            }
                        },
                        testTag = "backup_auto_switch"
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ---- Redesigned Bottom Protection & Privacy Card ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
                    .padding(16.dp)
                    .testTag("backup_security_footer_card"),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(OnyxAccent.copy(alpha = 0.14f), OnyxShapes.InnerBadge),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = OnyxAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    OnyxHorizontalText(
                        text = stringResource(R.string.backup_security_card_title),
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = Label,
                        minFontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.backup_kdf_notice),
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 13.sp,
                        color = SecondaryLabel,
                        lineHeight = 19.sp
                    )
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

        FloatingHeaderCapsule(
            title = stringResource(R.string.backup_header_title),
            backButton = { CapsuleCloseButton(onClick = onBack, testTag = "backup_back_button") },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )

        // ---- Sheets ----
        if (showExportSheet) {
            PasswordSheet(
                title = stringResource(R.string.backup_export_sheet_title),
                subtitle = stringResource(R.string.backup_export_sheet_subtitle, accountsCountText),
                confirmLabel = stringResource(R.string.backup_export_confirm),
                requireConfirm = true,
                onDismiss = { showExportSheet = false },
                onConfirm = { pwd -> showExportSheet = false; onExport(pwd) }
            )
        }

        if (showAutoBackupSheet) {
            PasswordSheet(
                title = stringResource(R.string.backup_auto_sheet_title),
                subtitle = stringResource(R.string.backup_auto_sheet_subtitle),
                confirmLabel = stringResource(R.string.backup_auto_confirm),
                requireConfirm = true,
                onDismiss = { showAutoBackupSheet = false },
                onConfirm = { pwd -> showAutoBackupSheet = false; onEnableAutoBackup(pwd) }
            )
        }

        if (showImportSheet) {
            ImportSheet(
                pickedUri = pickedImportUri,
                onPickFile = { onSystemPickerLaunched(); filePicker.launch(arrayOf("*/*")) },
                onDismiss = { showImportSheet = false; pickedImportUri = null },
                onConfirm = { pwd ->
                    val uri = pickedImportUri
                    showImportSheet = false
                    pickedImportUri = null
                    if (uri != null) onImport(uri, pwd)
                }
            )
        }

        vaultResult?.let { result ->
            ResultSheet(result = result, onDismiss = onClearResult)
        }

        when (qrExportState) {
            is OnyxViewModel.QrExportState.Ready -> {
                QrExportBottomSheet(
                    batches = qrExportState.batches,
                    skippedCount = qrExportState.skippedCount,
                    onDismiss = onClearQrExport,
                    onDone = {
                        onClearQrExport()
                        showPostExportDialog = true
                    }
                )
            }
            is OnyxViewModel.QrExportState.Error -> {
                ResultSheet(
                    result = OnyxViewModel.VaultResult.Error(qrExportState.message),
                    onDismiss = onClearQrExport
                )
            }
            OnyxViewModel.QrExportState.Idle -> Unit
        }

        if (showPostExportDialog) {
            PostExportActionDialog(
                onKeepAccounts = { showPostExportDialog = false },
                onRequestDeleteAll = {
                    showPostExportDialog = false
                    showRadicalDeleteDialog = true
                }
            )
        }

        if (showRadicalDeleteDialog) {
            RadicalDeleteConfirmDialog(
                accountsCount = accountsCount,
                onConfirmWipe = {
                    showRadicalDeleteDialog = false
                    onWipeAllAccounts()
                },
                onCancel = { showRadicalDeleteDialog = false }
            )
        }
    }
}

private enum class PendingAction { EXPORT, AUTO_BACKUP }

// ------------------------------------------------------------------------------------------------
// Backup Health Card & Rows
// ------------------------------------------------------------------------------------------------

@Composable
private fun BackupHealthCard(
    backupHealth: BackupHealthTracker.Status,
    accountsCount: Int,
    accountsCountText: String,
    timestampLabel: String,
    onBackupNow: () -> Unit
) {
    val accentTint = when (backupHealth.level) {
        BackupHealthTracker.HealthLevel.HEALTHY -> SystemGreen
        BackupHealthTracker.HealthLevel.NO_ACCOUNTS -> SecondaryLabel
        else -> SystemOrange
    }
    val statusIcon = when (backupHealth.level) {
        BackupHealthTracker.HealthLevel.HEALTHY -> Icons.Outlined.CheckCircle
        BackupHealthTracker.HealthLevel.NO_ACCOUNTS -> Icons.Outlined.Backup
        else -> Icons.Outlined.WarningAmber
    }
    val titleText = when (backupHealth.level) {
        BackupHealthTracker.HealthLevel.NO_ACCOUNTS -> stringResource(R.string.backup_health_empty_title)
        BackupHealthTracker.HealthLevel.NEVER_BACKED_UP -> stringResource(R.string.backup_health_never_title)
        BackupHealthTracker.HealthLevel.NEEDS_UPDATE -> stringResource(R.string.backup_health_needs_title)
        BackupHealthTracker.HealthLevel.HEALTHY -> stringResource(R.string.backup_health_ok_title)
    }
    val subText = when (backupHealth.level) {
        BackupHealthTracker.HealthLevel.NO_ACCOUNTS -> stringResource(R.string.backup_health_empty_sub)
        BackupHealthTracker.HealthLevel.NEVER_BACKED_UP -> stringResource(R.string.backup_health_never_sub, accountsCountText)
        BackupHealthTracker.HealthLevel.NEEDS_UPDATE -> stringResource(R.string.backup_health_needs_sub, backupHealth.unbackedCount, timestampLabel)
        BackupHealthTracker.HealthLevel.HEALTHY -> stringResource(R.string.backup_health_ok_sub, timestampLabel)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onyxCardSurface(CardShape)
            .padding(16.dp)
            .testTag("backup_health_card")
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(accentTint.copy(alpha = 0.14f), OnyxShapes.InnerBadge),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                OnyxHorizontalText(
                    text = titleText,
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Label,
                    minFontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subText,
                    fontFamily = ThmanyahSerifTextFamily,
                    fontSize = 13.sp,
                    color = SecondaryLabel,
                    lineHeight = 19.sp
                )
            }
        }

        if (accountsCount > 0 && backupHealth.level != BackupHealthTracker.HealthLevel.HEALTHY) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onBackupNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("backup_health_now_btn"),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnyxAccent,
                    contentColor = OnOnyxAccent
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text(
                    text = stringResource(R.string.backup_health_now_cta),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = TertiaryLabel, modifier = Modifier.size(18.dp))
    }
) {
    Row(
        modifier = Modifier
            .testTag(testTag)
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(TertiarySystemBackground, OnyxShapes.InnerBadge),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = Label, modifier = Modifier.size(20.dp)) }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                OnyxHorizontalText(text = title, fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Label, minFontSize = 13.sp)
                Text(text = subtitle, fontFamily = ThmanyahSerifTextFamily, fontSize = 13.sp, color = SecondaryLabel)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        trailing()
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontFamily = ThmanyahSerifTextFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = SecondaryLabel,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
    )
}

// ------------------------------------------------------------------------------------------------
// Sheets (same visual language as AddAccountSheet)
// ------------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnyxSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = ModalBottomSheetProperties(securePolicy = SecureFlagPolicy.SecureOn),
        shape = OnyxShapes.BottomSheet,
        containerColor = SecondarySystemBackground,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(5.dp)
                    .background(SecondaryLabel, CircleShape)
            )
        }
    ) {
        ConfigureEdgeToEdgeDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            content = content
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SheetTitle(title: String, subtitle: String) {
    OnyxHorizontalText(text = title, fontFamily = ThmanyahSerifDisplayFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Label, minFontSize = 17.sp)
    Text(
        text = subtitle,
        fontFamily = ThmanyahSerifTextFamily,
        fontSize = 14.sp,
        color = SecondaryLabel,
        modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
    )
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String
) {
    var visible by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .onyxCardSurface(RoundedCornerShape(percent = 50), elevated = true)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = ThmanyahSansFamily, fontSize = 16.sp, color = Label),
                cursorBrush = SolidColor(OnyxAccent),
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag),
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text(placeholder, fontFamily = ThmanyahSansFamily, fontSize = 15.sp, color = TertiaryLabel)
                    }
                    inner()
                }
            )
        }
        Icon(
            imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
            contentDescription = stringResource(R.string.cd_toggle_secret_visibility),
            tint = SecondaryLabel,
            modifier = Modifier
                .size(20.dp)
                .clickable { visible = !visible }
        )
    }
}

@Composable
private fun PrimaryButton(label: String, enabled: Boolean, testTag: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .testTag(testTag)
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.buttonColors(
            containerColor = OnyxAccent,
            contentColor = OnOnyxAccent,
            disabledContainerColor = OnyxAccent.copy(alpha = 0.35f),
            disabledContentColor = OnOnyxAccent.copy(alpha = 0.65f)
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp)
    ) {
        Text(text = label, fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    }
}

@Composable
private fun SecondaryButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.buttonColors(containerColor = TertiarySystemBackground, contentColor = OnyxAccent),
        elevation = ButtonDefaults.buttonElevation(0.dp)
    ) {
        Text(text = label, fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = OnyxAccent)
    }
}

@Composable
private fun PasswordSheet(
    title: String,
    subtitle: String,
    confirmLabel: String,
    requireConfirm: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val valid = pwd.length >= 6 && (!requireConfirm || confirm == pwd)

    OnyxSheet(onDismiss = onDismiss) {
        SheetTitle(title, subtitle)
        PasswordField(pwd, { pwd = it }, stringResource(R.string.backup_password_placeholder), "vault_password")
        if (requireConfirm) {
            Spacer(modifier = Modifier.height(10.dp))
            PasswordField(confirm, { confirm = it }, stringResource(R.string.backup_password_confirm_placeholder), "vault_password_confirm")
            if (confirm.isNotEmpty() && confirm != pwd) {
                Text(
                    text = stringResource(R.string.backup_password_mismatch),
                    fontFamily = ThmanyahSansFamily,
                    fontSize = 12.sp,
                    color = SystemRed,
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        PrimaryButton(confirmLabel, valid, "vault_confirm_button") { onConfirm(pwd.toCharArray()) }
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(stringResource(R.string.action_cancel), onDismiss)
    }
}

@Composable
private fun ImportSheet(
    pickedUri: Uri?,
    onPickFile: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    val fileName = pickedUri?.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')

    OnyxSheet(onDismiss = onDismiss) {
        SheetTitle(
            stringResource(R.string.backup_import_sheet_title),
            stringResource(R.string.backup_import_sheet_subtitle)
        )

        // Upload box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .onyxCardSurface(CardShape, elevated = true)
                .then(
                    if (pickedUri != null) Modifier.border(1.dp, OnyxAccent, CardShape) else Modifier
                )
                .clickable { onPickFile() }
                .testTag("import_pick_file"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (pickedUri != null) Icons.Outlined.Check else Icons.Outlined.UploadFile,
                contentDescription = null,
                tint = OnyxAccent,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = fileName ?: stringResource(R.string.backup_import_pick_prompt),
                fontFamily = ThmanyahSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = Label,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            if (pickedUri == null) {
                Text(text = "Onyx Vault · .ox", fontFamily = ThmanyahSerifTextFamily, fontSize = 12.sp, color = TertiaryLabel)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        PasswordField(pwd, { pwd = it }, stringResource(R.string.backup_import_password_placeholder), "import_password")
        Spacer(modifier = Modifier.height(18.dp))
        PrimaryButton(stringResource(R.string.backup_import_confirm), pickedUri != null && pwd.isNotEmpty(), "import_confirm_button") { onConfirm(pwd.toCharArray()) }
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(stringResource(R.string.action_cancel), onDismiss)
    }
}

@Composable
private fun ResultSheet(result: OnyxViewModel.VaultResult, onDismiss: () -> Unit) {
    val success = result is OnyxViewModel.VaultResult.Success
    val message = when (result) {
        is OnyxViewModel.VaultResult.Success -> result.message
        is OnyxViewModel.VaultResult.Error -> result.message
    }
    OnyxSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background((if (success) SystemGreen else SystemRed).copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (success) Icons.Outlined.Check else Icons.Outlined.Close,
                    contentDescription = null,
                    tint = if (success) SystemGreen else SystemRed,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(if (success) R.string.backup_result_success_title else R.string.backup_result_error_title),
                fontFamily = ThmanyahSerifDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Label
            )
            Text(
                text = message,
                fontFamily = ThmanyahSerifTextFamily,
                fontSize = 14.sp,
                color = SecondaryLabel,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
            )
            PrimaryButton(stringResource(R.string.action_ok), true, "vault_result_ok", onDismiss)
        }
    }
}
