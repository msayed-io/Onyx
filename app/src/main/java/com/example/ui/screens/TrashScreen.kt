package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.TrashedAccount
import com.example.ui.components.CapsuleCloseButton
import com.example.ui.components.CardShape
import com.example.ui.components.ConfigureEdgeToEdgeDialogWindow
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.Label
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.OnyxShapes
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.SecondarySystemBackground
import com.example.ui.theme.Separator
import com.example.ui.theme.SystemRed
import com.example.ui.theme.TertiaryLabel
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily

/**
 * Encrypted 30-day Trash screen.
 * Mirrors MainScreen's grouped card layout (Obsidian & Copper squircles):
 *  - Shows circular badge + issuer + remaining days (never reveals live OTP codes)
 *  - Side-by-side rounded-capsule Restore & Permanent Delete buttons on the trailing edge
 *  - Double-tap on a row opens CodeDetailScreen in read-only Trash mode
 */
@Composable
fun TrashScreen(
    trashedAccounts: List<TrashedAccount>,
    onRestore: (String) -> Unit,
    onDeleteForever: (String) -> Unit,
    onOpenDetails: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var pendingPermanentDelete by remember { mutableStateOf<TrashedAccount?>(null) }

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
        topGlowIntensity = 1.0f
    ) {
        if (trashedAccounts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(top = topOffset + 72.dp, bottom = 36.dp, start = 32.dp, end = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trash_empty_state"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(OnyxAccent.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = OnyxAccent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.trash_empty_title),
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Label,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.trash_empty_subtitle),
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 14.sp,
                        color = SecondaryLabel,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .progressiveTopBlurContent(
                        backgroundColor = bgColor,
                        topOffset = topOffset,
                        scrollProgress = scrollProgress
                    ),
                contentPadding = PaddingValues(
                    top = topOffset + 88.dp,
                    bottom = 48.dp,
                    start = 16.dp,
                    end = 16.dp
                )
            ) {
                item {
                    Text(
                        text = stringResource(R.string.trash_subtitle),
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 14.sp,
                        color = SecondaryLabel,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onyxCardSurface(CardShape)
                    ) {
                        trashedAccounts.forEachIndexed { index, trashed ->
                            val account = trashed.account
                            val daysLeft = trashed.daysRemaining()
                            Row(
                                modifier = Modifier
                                    .testTag("trash_item_${account.id}")
                                    .fillMaxWidth()
                                    .pointerInput(account.id) {
                                        detectTapGestures(
                                            onDoubleTap = { onOpenDetails(account.id) }
                                        )
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Start: Circle Badge + Issuer + Days Remaining (no OTP code shown)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .onyxCardSurface(shape = CircleShape, elevated = true),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = account.badgeLetter,
                                            fontFamily = ThmanyahSerifDisplayFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = Label
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = account.issuer,
                                            fontFamily = ThmanyahSansFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            color = Label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(textDirection = TextDirection.ContentOrLtr)
                                        )
                                        Text(
                                            text = pluralStringResource(R.plurals.trash_days_remaining, daysLeft, daysLeft),
                                            fontFamily = ThmanyahSerifTextFamily,
                                            fontSize = 12.sp,
                                            color = TertiaryLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Trailing: Side-by-side rounded-capsule Restore & Permanent Delete buttons
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onRestore(account.id) },
                                        modifier = Modifier
                                            .testTag("trash_restore_${account.id}")
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp),
                                        shape = RoundedCornerShape(percent = 50),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = OnyxAccent.copy(alpha = 0.16f),
                                            contentColor = OnyxAccent
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp)
                                    ) {
                                        OnyxHorizontalText(
                                            text = stringResource(R.string.trash_restore_button),
                                            fontFamily = ThmanyahSansFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            minFontSize = 11.sp,
                                            color = OnyxAccent
                                        )
                                    }

                                    Button(
                                        onClick = { pendingPermanentDelete = trashed },
                                        modifier = Modifier
                                            .testTag("trash_delete_${account.id}")
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp),
                                        shape = RoundedCornerShape(percent = 50),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SystemRed.copy(alpha = 0.14f),
                                            contentColor = SystemRed
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp)
                                    ) {
                                        OnyxHorizontalText(
                                            text = stringResource(R.string.trash_delete_forever_button),
                                            fontFamily = ThmanyahSansFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            minFontSize = 11.sp,
                                            color = SystemRed
                                        )
                                    }
                                }
                            }

                            if (index < trashedAccounts.size - 1) {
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

        pendingPermanentDelete?.let { target ->
            AlertDialog(
                onDismissRequest = { pendingPermanentDelete = null },
                properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
                containerColor = SecondarySystemBackground,
                shape = CardShape,
                title = {
                    ConfigureEdgeToEdgeDialogWindow()
                    Text(
                        text = stringResource(R.string.trash_delete_confirm_title, target.account.issuer),
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        color = Label
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.trash_delete_confirm_message),
                        fontFamily = ThmanyahSerifTextFamily,
                        color = SecondaryLabel
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val id = target.account.id
                            pendingPermanentDelete = null
                            onDeleteForever(id)
                        },
                        modifier = Modifier.testTag("trash_delete_confirm")
                    ) {
                        Text(
                            text = stringResource(R.string.trash_delete_forever_button),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = SystemRed
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { pendingPermanentDelete = null },
                        modifier = Modifier.testTag("trash_delete_cancel")
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            fontFamily = ThmanyahSansFamily,
                            color = OnyxAccent
                        )
                    }
                }
            )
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
            title = stringResource(R.string.trash_header_title),
            backButton = {
                CapsuleCloseButton(onClick = onBack, testTag = "trash_back_button")
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )
    }
}
