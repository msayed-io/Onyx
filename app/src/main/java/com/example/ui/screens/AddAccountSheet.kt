package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ConfigureEdgeToEdgeDialogWindow
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.onyxCardSurface
import com.example.ui.theme.Label
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.OnyxShapes
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.SecondarySystemBackground
import com.example.ui.theme.Separator
import com.example.ui.theme.TertiaryLabel
import com.example.ui.theme.TertiarySystemBackground
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAccountSheet(
    onDismiss: () -> Unit,
    onScanQr: () -> Unit,
    onManualEntry: () -> Unit,
    onImportOther: () -> Unit,
    onImportFromApps: () -> Unit,
    onImportBackupFile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
        },
        modifier = modifier
    ) {
        ConfigureEdgeToEdgeDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Sheet Header
            OnyxHorizontalText(
                text = stringResource(R.string.add_sheet_title),
                fontFamily = ThmanyahSerifDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                minFontSize = 17.sp,
                color = Label
            )
            OnyxHorizontalText(
                text = stringResource(R.string.add_sheet_subtitle),
                fontFamily = ThmanyahSerifTextFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                minFontSize = 12.sp,
                color = SecondaryLabel,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
            )

            // Grouped Options Container with smooth capsule-aligned continuous corners
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(OnyxShapes.SheetOptionGroup, elevated = true)
            ) {
                SheetOptionRow(
                    icon = Icons.Outlined.QrCodeScanner,
                    title = stringResource(R.string.add_option_scan_qr),
                    testTag = "option_scan_qr",
                    onClick = {
                        onDismiss()
                        onScanQr()
                    }
                )

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = Separator,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                SheetOptionRow(
                    icon = Icons.Outlined.Keyboard,
                    title = stringResource(R.string.add_option_manual_entry),
                    testTag = "option_manual_entry",
                    onClick = {
                        onDismiss()
                        onManualEntry()
                    }
                )

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = Separator,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                SheetOptionRow(
                    icon = Icons.Outlined.SwapHoriz,
                    title = stringResource(R.string.add_option_import_apps),
                    testTag = "option_import_from_apps",
                    onClick = {
                        onDismiss()
                        onImportFromApps()
                    }
                )

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = Separator,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                SheetOptionRow(
                    icon = Icons.Outlined.UploadFile,
                    title = stringResource(R.string.add_option_import_file),
                    testTag = "option_import_file",
                    onClick = {
                        onDismiss()
                        onImportBackupFile()
                    }
                )

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = Separator,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                SheetOptionRow(
                    icon = Icons.Outlined.CloudDownload,
                    title = stringResource(R.string.add_option_import_vault),
                    testTag = "option_import_other",
                    onClick = {
                        onDismiss()
                        onImportOther()
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Cancel Button
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .testTag("add_sheet_cancel_button")
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TertiarySystemBackground,
                    contentColor = OnyxAccent
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = OnyxAccent,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: ImageVector,
    title: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .testTag(testTag)
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .onyxCardSurface(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = OnyxAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            OnyxHorizontalText(
                text = title,
                fontFamily = ThmanyahSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                minFontSize = 13.sp,
                color = Label
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = TertiaryLabel,
            modifier = Modifier.size(20.dp)
        )
    }
}
