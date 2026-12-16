package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.R
import com.example.data.FolderValidationResult
import com.example.data.PinFoldersMerger
import com.example.ui.theme.Label
import com.example.ui.theme.OnOnyxAccent
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.OpaqueSeparator
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.SecondarySystemBackground
import com.example.ui.theme.SystemBackground
import com.example.ui.theme.SystemGray5
import com.example.ui.theme.SystemGray6
import com.example.ui.theme.SystemRed
import com.example.ui.theme.TertiaryLabel
import com.example.ui.theme.TertiarySystemBackground
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily

@Composable
fun CreateFolderDialog(
    onDismiss: () -> Unit,
    onConfirmCreate: (String) -> FolderValidationResult
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            securePolicy = SecureFlagPolicy.SecureOn
        )
    ) {
        ConfigureEdgeToEdgeDialogWindow()
        CreateFolderDialogContent(
            onDismiss = onDismiss,
            onConfirmCreate = onConfirmCreate
        )
    }
}

@Composable
internal fun CreateFolderDialogContent(
    onDismiss: () -> Unit,
    onConfirmCreate: (String) -> FolderValidationResult
) {
    val reducedMotion = rememberReducedMotion()
    var nameInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val scaleAnim = remember { Animatable(0.4f) }
    val alphaAnim = remember { Animatable(0f) }

    val emptyErr = stringResource(R.string.pf_create_folder_error_empty)
    val dupErr = stringResource(R.string.pf_create_folder_error_duplicate)
    val maxLenErr = stringResource(R.string.pf_create_folder_error_max_length)

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(1f, tween(effectiveDuration(PinFoldersMotionTokens.MENU_OPEN_ALPHA_MS, reducedMotion)))
    }
    LaunchedEffect(Unit) {
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = effectiveDuration(PinFoldersMotionTokens.MENU_OPEN_SCALE_MS, reducedMotion),
                easing = effectiveEasing(PinFoldersMotionTokens.MenuPopEasing, reducedMotion)
            )
        )
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    fun trySubmit() {
        when (onConfirmCreate(nameInput)) {
            is FolderValidationResult.Valid -> {
                keyboardController?.hide()
                onDismiss()
            }
            FolderValidationResult.Empty -> errorMessage = emptyErr
            FolderValidationResult.Duplicate -> errorMessage = dupErr
            FolderValidationResult.TooLong -> errorMessage = maxLenErr
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SystemBackground.copy(alpha = 0.72f))
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
            .imePadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
            val modalShape = CardShape
            val inputShape = RoundedCornerShape(22.dp)
            val isBlank = nameInput.trim().isEmpty()
            val modalBrush = Brush.verticalGradient(
                colors = listOf(SecondarySystemBackground, Color(0xFF170F0C))
            )

            Column(
                modifier = Modifier
                    .widthIn(max = 316.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                    }
                    .pointerInput(Unit) {
                        // Consume taps inside dialog card so scrim doesn't dismiss
                        detectTapGestures {}
                    }
                    .shadow(
                        elevation = 20.dp,
                        shape = modalShape,
                        ambientColor = Color.Black.copy(alpha = 0.60f),
                        spotColor = Color.Black.copy(alpha = 0.60f)
                    )
                    .clip(modalShape)
                    .background(modalBrush)
                    .border(0.75.dp, OpaqueSeparator, modalShape)
                    .padding(18.dp)
                    .testTag("pf_create_folder_dialog")
            ) {
                Text(
                    text = stringResource(R.string.pf_create_folder_title),
                    fontFamily = ThmanyahSerifDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Label,
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                val inputBorderColor = if (errorMessage != null) {
                    SystemRed.copy(alpha = 0.75f)
                } else {
                    OpaqueSeparator
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(inputShape)
                        .background(SystemGray6)
                        .border(0.75.dp, inputBorderColor, inputShape)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = nameInput,
                        onValueChange = { incoming ->
                            errorMessage = null
                            nameInput = if (incoming.length > PinFoldersMerger.MAX_FOLDER_NAME_LENGTH) {
                                errorMessage = maxLenErr
                                incoming.take(PinFoldersMerger.MAX_FOLDER_NAME_LENGTH)
                            } else {
                                incoming
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            color = Label,
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        cursorBrush = SolidColor(OnyxAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { trySubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("pf_create_folder_input"),
                        decorationBox = { innerTextField ->
                            if (nameInput.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.pf_create_folder_placeholder),
                                    fontFamily = ThmanyahSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = SecondaryLabel,
                                    maxLines = 1
                                )
                            }
                            innerTextField()
                        }
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 12.sp,
                        color = SystemRed,
                        modifier = Modifier
                            .padding(top = 8.dp, start = 6.dp)
                            .testTag("pf_create_folder_error")
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            keyboardController?.hide()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TertiarySystemBackground,
                            contentColor = Label
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pf_create_folder_cancel")
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { trySubmit() },
                        enabled = !isBlank,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OnyxAccent,
                            contentColor = OnOnyxAccent,
                            disabledContainerColor = SystemGray5,
                            disabledContentColor = TertiaryLabel
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pf_create_folder_confirm")
                    ) {
                        Text(
                            text = stringResource(R.string.pf_create_folder_confirm),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
}
