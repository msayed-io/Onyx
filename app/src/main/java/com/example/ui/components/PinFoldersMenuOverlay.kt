package com.example.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.crypto.TotpGenerator
import com.example.data.OnyxFolder
import com.example.model.OnyxAccount
import com.example.ui.theme.AppleContinuousRoundedShape
import com.example.ui.theme.Label
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.OnyxAccentBright
import com.example.ui.theme.OpaqueSeparator
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.SecondarySystemBackground
import com.example.ui.theme.Separator
import com.example.ui.theme.SystemBackground
import com.example.ui.theme.SystemGray
import com.example.ui.theme.SystemRed
import com.example.ui.theme.TertiarySystemBackground
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed class ActiveMainMenu {
    data class Categories(val anchorBoundsInRoot: Rect) : ActiveMainMenu()
    data class RowActions(
        val account: OnyxAccount,
        val formattedCode: String,
        val remainingSeconds: Int,
        val rowBoundsInRoot: Rect,
        val pressXInRoot: Float
    ) : ActiveMainMenu()

    data class MoveToFolder(
        val account: OnyxAccount,
        val formattedCode: String,
        val remainingSeconds: Int,
        val rowBoundsInRoot: Rect,
        val pressXInRoot: Float
    ) : ActiveMainMenu()
}

internal data class MenuItemSpec(
    val title: String,
    val iconRes: Int? = null,
    val checked: Boolean? = null,
    val count: Int? = null,
    val destructive: Boolean = false,
    val testTag: String? = null,
    val keepsMenuOpenForSubmenu: Boolean = false,
    val onClick: () -> Unit
)

internal data class ComputedMenuPosition(
    val xPx: Float,
    val yPx: Float,
    val originX: Float,
    val originY: Float
)

internal fun computeMenuPosition(
    containerWidthPx: Float,
    containerHeightPx: Float,
    menuWidthPx: Float,
    menuHeightPx: Float,
    anchorRect: Rect,
    pressXInRoot: Float?,
    edgePaddingPx: Float,
    anchorGapPx: Float,
    flipSafetyPx: Float
): ComputedMenuPosition {
    val cx = pressXInRoot ?: ((anchorRect.left + anchorRect.right) * 0.5f)
    val maxX = (containerWidthPx - menuWidthPx - edgePaddingPx).coerceAtLeast(edgePaddingPx)
    val x = (cx - menuWidthPx * 0.5f).coerceIn(edgePaddingPx, maxX)
    val shouldFlipUp = (anchorRect.bottom + menuHeightPx + flipSafetyPx > containerHeightPx) &&
        (anchorRect.top - menuHeightPx - flipSafetyPx > 0f)
    val y = if (shouldFlipUp) {
        (anchorRect.top - menuHeightPx - anchorGapPx).coerceAtLeast(edgePaddingPx)
    } else {
        (anchorRect.bottom + anchorGapPx).coerceAtMost(
            (containerHeightPx - menuHeightPx - edgePaddingPx).coerceAtLeast(edgePaddingPx)
        )
    }
    val originX = if (menuWidthPx > 0f) ((cx - x) / menuWidthPx).coerceIn(0f, 1f) else 0.5f
    val originY = if (shouldFlipUp) 1f else 0f
    return ComputedMenuPosition(xPx = x, yPx = y, originX = originX, originY = originY)
}

@Composable
fun PinFoldersMenuOverlay(
    activeMenu: ActiveMainMenu?,
    folders: List<OnyxFolder>,
    totalAccountsCount: Int,
    folderCounts: Map<String, Int>,
    activeFolderId: String?,
    pinnedIds: Set<String>,
    accountFolderMap: Map<String, String>,
    hazeState: HazeState?,
    onDismiss: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    onCreateNewFolderClick: () -> Unit,
    onCopyCode: (OnyxAccount) -> Unit,
    onTogglePin: (OnyxAccount) -> Unit,
    onOpenMoveSubmenu: (ActiveMainMenu.RowActions) -> Unit,
    onMoveAccountToFolder: (accountId: String, folderId: String?) -> Unit,
    onEnterReorderMode: () -> Unit,
    onDeleteAccount: (OnyxAccount) -> Unit,
    currentTimeSeconds: Long? = null,
    hideCodes: Boolean = false,
    revealedCodeId: String? = null,
    invalidCodeLabel: String = "------",
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    var renderedMenu by remember { mutableStateOf<ActiveMainMenu?>(activeMenu) }
    val scaleAnim = remember { Animatable(0.4f) }
    val menuAlphaAnim = remember { Animatable(0f) }
    val scrimAlphaAnim = remember { Animatable(0f) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    // Dismiss cleanly when app moves to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, activeMenu != null) {
        if (activeMenu == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                onDismiss()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = activeMenu != null) {
        onDismiss()
    }

    LaunchedEffect(activeMenu) {
        if (activeMenu != null) {
            val isSameRowSubmenuSwap =
                (renderedMenu is ActiveMainMenu.RowActions && activeMenu is ActiveMainMenu.MoveToFolder &&
                    (renderedMenu as ActiveMainMenu.RowActions).account.id == activeMenu.account.id)
            renderedMenu = activeMenu
            if (!isSameRowSubmenuSwap) {
                menuSize = IntSize.Zero
                scaleAnim.snapTo(0.4f)
                menuAlphaAnim.snapTo(0f)
                scrimAlphaAnim.snapTo(0f)
            } else {
                // Re-pop gently when swapping to Move submenu
                scaleAnim.snapTo(0.85f)
            }
            launch {
                scrimAlphaAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(effectiveDuration(PinFoldersMotionTokens.SCRIM_DIM_MS, reducedMotion))
                )
            }
            launch {
                menuAlphaAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(effectiveDuration(PinFoldersMotionTokens.MENU_OPEN_ALPHA_MS, reducedMotion))
                )
            }
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = effectiveDuration(PinFoldersMotionTokens.MENU_OPEN_SCALE_MS, reducedMotion),
                    easing = effectiveEasing(PinFoldersMotionTokens.MenuPopEasing, reducedMotion)
                )
            )
        } else if (renderedMenu != null) {
            val closeMs = effectiveDuration(PinFoldersMotionTokens.MENU_CLOSE_MS, reducedMotion)
            launch { scrimAlphaAnim.animateTo(0f, tween(closeMs)) }
            launch { menuAlphaAnim.animateTo(0f, tween(closeMs)) }
            scaleAnim.animateTo(0.4f, tween(closeMs))
            renderedMenu = null
            menuSize = IntSize.Zero
        }
    }

    val menu = renderedMenu ?: return

    val parentLayoutDir = LocalLayoutDirection.current
    val density = LocalDensity.current
    val isRowContext = menu is ActiveMainMenu.RowActions || menu is ActiveMainMenu.MoveToFolder
    val isClosing = activeMenu == null

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .zIndex(25f)
    ) {
        val containerW = constraints.maxWidth.toFloat()
        val containerH = constraints.maxHeight.toFloat()

        val useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hazeState != null
        val scrimColor = if (isRowContext) {
            SystemBackground.copy(alpha = if (useBlur) 0.48f else 0.70f)
        } else {
            Color.Transparent
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = scrimAlphaAnim.value }
                .background(scrimColor)
                .then(
                    if (isRowContext && useBlur) {
                        Modifier.hazeEffect(
                            state = hazeState,
                            style = HazeStyle(
                                backgroundColor = SystemBackground.copy(alpha = 0.42f),
                                tint = HazeTint(SystemBackground.copy(alpha = 0.36f)),
                                blurRadius = 6.dp
                            )
                        )
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (!isClosing) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures { onDismiss() }
                        }
                    } else Modifier
                )
                .testTag(if (isRowContext) "pf_row_menu_scrim" else "pf_category_menu_scrim")
        )

        // 2. Elevated Lifted Row Copy above dim scrim
        val liftedAccount: OnyxAccount?
        val liftedCode: String?
        val liftedRemainingSeconds: Int
        val liftedBounds: Rect?
        when (menu) {
            is ActiveMainMenu.RowActions -> {
                liftedAccount = menu.account
                liftedCode = menu.formattedCode
                liftedRemainingSeconds = menu.remainingSeconds
                liftedBounds = menu.rowBoundsInRoot
            }
            is ActiveMainMenu.MoveToFolder -> {
                liftedAccount = menu.account
                liftedCode = menu.formattedCode
                liftedRemainingSeconds = menu.remainingSeconds
                liftedBounds = menu.rowBoundsInRoot
            }
            else -> {
                liftedAccount = null
                liftedCode = null
                liftedRemainingSeconds = 30
                liftedBounds = null
            }
        }

        if (liftedAccount != null && liftedCode != null && liftedBounds != null) {
            val liftShape = AppleContinuousRoundedShape(20.dp)
            val liftFraction = scrimAlphaAnim.value.coerceIn(0f, 1f)
            val currentScale = 1f + 0.025f * liftFraction
            CompositionLocalProvider(LocalLayoutDirection provides parentLayoutDir) {
            Row(
                modifier = Modifier
                    .zIndex(30f)
                    .absoluteOffset { IntOffset(liftedBounds.left.roundToInt(), liftedBounds.top.roundToInt()) }
                    .width(with(density) { liftedBounds.width.toDp() })
                    .height(with(density) { liftedBounds.height.toDp() })
                    .graphicsLayer {
                        scaleX = currentScale
                        scaleY = currentScale
                    }
                    .shadow(14.dp, liftShape, ambientColor = Color.Black.copy(0.55f), spotColor = Color.Black.copy(0.55f))
                    .clip(liftShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(TertiarySystemBackground, Color(0xFF231611))
                        )
                    )
                    .border(0.75.dp, OpaqueSeparator, liftShape)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .testTag("pf_lifted_row_${liftedAccount.id}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .onyxCardSurface(shape = CircleShape, elevated = true),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = liftedAccount.badgeLetter,
                            fontFamily = ThmanyahSerifDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Label
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = liftedAccount.issuer,
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = Label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (liftedAccount.id in pinnedIds) {
                                Spacer(modifier = Modifier.width(7.dp))
                                Icon(
                                    painter = painterResource(R.drawable.ic_pf_pin),
                                    contentDescription = null,
                                    tint = OnyxAccentBright,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        if (liftedAccount.isHotp) {
                            Text(
                                text = "${stringResource(R.string.type_hotp)} · #${liftedAccount.counter}",
                                fontFamily = ThmanyahSerifTextFamily,
                                fontSize = 11.sp,
                                color = SecondaryLabel,
                                maxLines = 1
                            )
                        } else if (liftedAccount.isSteam) {
                            Text(
                                text = stringResource(R.string.type_steam),
                                fontFamily = ThmanyahSerifTextFamily,
                                fontSize = 11.sp,
                                color = SecondaryLabel,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                val liveRawCode = if (currentTimeSeconds != null) {
                    TotpGenerator.generateCodeForAccountOrNull(
                        account = liftedAccount,
                        timeSeconds = currentTimeSeconds
                    )
                } else {
                    null
                }
                val liveMasked = hideCodes && revealedCodeId != liftedAccount.id &&
                    (if (currentTimeSeconds != null) liveRawCode != null else !liftedAccount.isHotp)
                val effectiveCode = when {
                    currentTimeSeconds == null -> liftedCode
                    liveMasked -> when {
                        liftedAccount.isSteam -> "•••••"
                        liftedAccount.digits == 8 -> "•••• · ••••"
                        else -> "••• · •••"
                    }
                    else -> liveRawCode?.let { TotpGenerator.formatCodeWithDot(it) } ?: invalidCodeLabel
                }
                val effectiveRemaining = if (currentTimeSeconds != null) {
                    TotpGenerator.getRemainingSeconds(liftedAccount.effectivePeriod, currentTimeSeconds)
                } else {
                    liftedRemainingSeconds
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        if (!liftedAccount.isHotp && !liveMasked) {
                            OnyxCodeTimerGlow(
                                accountKey = liftedAccount.id,
                                formattedCode = effectiveCode,
                                remainingSeconds = effectiveRemaining,
                                period = liftedAccount.effectivePeriod,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.testTag("pf_lifted_timer_glow_${liftedAccount.id}")
                            )
                        } else {
                            Text(
                                text = effectiveCode,
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                letterSpacing = 1.sp,
                                color = Label,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                    if (liftedAccount.isHotp) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(TertiarySystemBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = OnyxAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
            }
        }

        // 3. Build menu groups matching reference closed specification
        val allLabel = stringResource(R.string.pf_filter_all)
        val newFolderLabel = stringResource(R.string.pf_new_folder)
        val copyLabel = stringResource(R.string.pf_copy_code)
        val pinLabel = stringResource(R.string.pf_pin_to_top)
        val unpinLabel = stringResource(R.string.pf_unpin)
        val moveLabel = stringResource(R.string.pf_move_to_folder)
        val noFolderLabel = stringResource(R.string.pf_no_folder)
        val reorderLabel = stringResource(R.string.pf_reorder)
        val deleteLabel = stringResource(R.string.pf_delete_account)

        val groups: List<List<MenuItemSpec>> = when (menu) {
            is ActiveMainMenu.Categories -> {
                val folderGroup = buildList {
                    add(
                        MenuItemSpec(
                            title = allLabel,
                            checked = activeFolderId == null,
                            count = totalAccountsCount,
                            testTag = "pf_menu_cat_all",
                            onClick = { onSelectFolder(null) }
                        )
                    )
                    folders.forEach { folder ->
                        add(
                            MenuItemSpec(
                                title = folder.name,
                                checked = activeFolderId == folder.id,
                                count = folderCounts[folder.id] ?: 0,
                                testTag = "pf_menu_cat_${folder.id}",
                                onClick = { onSelectFolder(folder.id) }
                            )
                        )
                    }
                }
                val createGroup = listOf(
                    MenuItemSpec(
                        title = newFolderLabel,
                        iconRes = R.drawable.ic_pf_plus,
                        testTag = "pf_menu_new_folder",
                        onClick = onCreateNewFolderClick
                    )
                )
                listOf(folderGroup, createGroup)
            }

            is ActiveMainMenu.RowActions -> {
                val isPinned = menu.account.id in pinnedIds
                val primaryGroup = buildList {
                    add(
                        MenuItemSpec(
                            title = copyLabel,
                            iconRes = R.drawable.ic_pf_copy,
                            testTag = "pf_menu_copy",
                            onClick = { onCopyCode(menu.account) }
                        )
                    )
                    add(
                        MenuItemSpec(
                            title = if (isPinned) unpinLabel else pinLabel,
                            iconRes = if (isPinned) R.drawable.ic_pf_unpin else R.drawable.ic_pf_pin,
                            testTag = "pf_menu_pin",
                            onClick = { onTogglePin(menu.account) }
                        )
                    )
                    if (folders.isNotEmpty()) {
                        add(
                            MenuItemSpec(
                                title = moveLabel,
                                iconRes = R.drawable.ic_pf_tray,
                                testTag = "pf_menu_move",
                                keepsMenuOpenForSubmenu = true,
                                onClick = { onOpenMoveSubmenu(menu) }
                            )
                        )
                    }
                    add(
                        MenuItemSpec(
                            title = reorderLabel,
                            iconRes = R.drawable.ic_pf_sort,
                            testTag = "pf_menu_reorder",
                            onClick = onEnterReorderMode
                        )
                    )
                }
                val destructiveGroup = listOf(
                    MenuItemSpec(
                        title = deleteLabel,
                        iconRes = R.drawable.ic_pf_trash,
                        destructive = true,
                        testTag = "pf_menu_delete",
                        onClick = { onDeleteAccount(menu.account) }
                    )
                )
                listOf(primaryGroup, destructiveGroup)
            }

            is ActiveMainMenu.MoveToFolder -> {
                val currentFolderId = accountFolderMap[menu.account.id]
                val moveItems = buildList {
                    add(
                        MenuItemSpec(
                            title = noFolderLabel,
                            checked = currentFolderId == null,
                            testTag = "pf_menu_move_none",
                            onClick = { onMoveAccountToFolder(menu.account.id, null) }
                        )
                    )
                    folders.forEach { folder ->
                        add(
                            MenuItemSpec(
                                title = folder.name,
                                checked = currentFolderId == folder.id,
                                testTag = "pf_menu_move_${folder.id}",
                                onClick = { onMoveAccountToFolder(menu.account.id, folder.id) }
                            )
                        )
                    }
                }
                listOf(moveItems)
            }
        }

        // 4. Compute anchor positioning & pop-in spring transform origin
        val anchorRect = when (menu) {
            is ActiveMainMenu.Categories -> menu.anchorBoundsInRoot
            is ActiveMainMenu.RowActions -> menu.rowBoundsInRoot
            is ActiveMainMenu.MoveToFolder -> menu.rowBoundsInRoot
        }
        val pressX = when (menu) {
            is ActiveMainMenu.Categories -> null
            is ActiveMainMenu.RowActions -> menu.pressXInRoot
            is ActiveMainMenu.MoveToFolder -> menu.pressXInRoot
        }

        val targetMenuWidthDp = 196.dp
        val effectiveMenuWidthPx = with(density) { targetMenuWidthDp.toPx() }
            .coerceAtMost((containerW - with(density) { 32.dp.toPx() }).coerceAtLeast(160f))
        val effectiveMenuWidthDp = with(density) { effectiveMenuWidthPx.toDp() }

        val pos = computeMenuPosition(
            containerWidthPx = containerW,
            containerHeightPx = containerH,
            menuWidthPx = effectiveMenuWidthPx,
            menuHeightPx = menuSize.height.toFloat(),
            anchorRect = anchorRect,
            pressXInRoot = pressX,
            edgePaddingPx = with(density) { 16.dp.toPx() },
            anchorGapPx = with(density) { 8.dp.toPx() },
            flipSafetyPx = with(density) { 14.dp.toPx() }
        )

        val menuShape = AppleContinuousRoundedShape(18.dp)
        val maxMenuHeightDp = with(density) { (containerH * 0.50f).toDp() }
        val isSolidCategories = menu is ActiveMainMenu.Categories
        val menuGradient = Brush.verticalGradient(
            colors = listOf(SecondarySystemBackground, Color(0xFF170F0C))
        )
        val blurTintColor = SecondarySystemBackground.copy(alpha = 0.90f)

        CompositionLocalProvider(LocalLayoutDirection provides parentLayoutDir) {
        Column(
            modifier = Modifier
                .zIndex(40f)
                .absoluteOffset { IntOffset(pos.xPx.roundToInt(), pos.yPx.roundToInt()) }
                .width(effectiveMenuWidthDp)
                .heightIn(max = maxMenuHeightDp)
                .onSizeChanged { menuSize = it }
                .graphicsLayer {
                    val s = if (menuSize.height == 0) 0.4f else scaleAnim.value
                    scaleX = s
                    scaleY = s
                    alpha = if (menuSize.height == 0) 0f else menuAlphaAnim.value
                    transformOrigin = TransformOrigin(pos.originX, pos.originY)
                }
                .shadow(
                    elevation = if (isSolidCategories) 18.dp else 22.dp,
                    shape = menuShape,
                    ambientColor = Color.Black.copy(alpha = 0.58f),
                    spotColor = Color.Black.copy(alpha = 0.58f)
                )
                .clip(menuShape)
                .then(
                    if (!isSolidCategories && useBlur) {
                        Modifier
                            .background(SecondarySystemBackground.copy(alpha = 0.88f))
                            .hazeEffect(
                                state = hazeState,
                                style = HazeStyle(
                                    backgroundColor = blurTintColor,
                                    tint = HazeTint(blurTintColor),
                                    blurRadius = 36.dp
                                )
                            )
                    } else {
                        Modifier.background(menuGradient)
                    }
                )
                .border(0.75.dp, OpaqueSeparator, menuShape)
                .testTag(
                    when (menu) {
                        is ActiveMainMenu.Categories -> "pf_categories_menu"
                        is ActiveMainMenu.RowActions -> "pf_row_actions_menu"
                        is ActiveMainMenu.MoveToFolder -> "pf_move_submenu"
                    }
                )
                .padding(5.dp)
                .verticalScroll(rememberScrollState())
                .semantics { }
        ) {
            groups.forEachIndexed { groupIdx, groupItems ->
                if (groupIdx > 0) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = Separator,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                groupItems.forEach { item ->
                    val itemShape = AppleContinuousRoundedShape(12.dp)
                    val textColor = if (item.destructive) SystemRed else Label
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(itemShape)
                            .clickable(
                                enabled = !isClosing,
                                role = Role.Button,
                                onClick = {
                                    item.onClick()
                                    if (!item.keepsMenuOpenForSubmenu) {
                                        onDismiss()
                                    }
                                }
                            )
                            .padding(horizontal = 10.dp)
                            .then(if (item.testTag != null) Modifier.testTag(item.testTag) else Modifier),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.checked != null) {
                            Box(
                                modifier = Modifier.width(16.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (item.checked) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_pf_check),
                                        contentDescription = null,
                                        tint = OnyxAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Text(
                            text = item.title,
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (item.count != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.count.toString(),
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.sp,
                                color = SystemGray
                            )
                        }

                        if (item.iconRes != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                painter = painterResource(item.iconRes),
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }
    }
}
