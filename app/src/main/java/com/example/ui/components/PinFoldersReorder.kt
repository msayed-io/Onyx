package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.example.model.OnyxAccount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

@Stable
class PinFoldersReorderState(
    private val scope: CoroutineScope,
    private val listState: LazyListState,
    private val reducedMotion: Boolean
) {
    var workingPinned by mutableStateOf<List<OnyxAccount>>(emptyList())
        internal set
    var workingRegular by mutableStateOf<List<OnyxAccount>>(emptyList())
        internal set

    var draggedId by mutableStateOf<String?>(null)
        internal set
    var draggedIsPinned by mutableStateOf(false)
        internal set
    var dragTranslationY by mutableFloatStateOf(0f)
        internal set
    internal var lastFingerRootY by mutableFloatStateOf(0f)
    internal var viewportBoundsInRoot by mutableStateOf(Rect.Zero)

    private val rowBoundsInRoot = HashMap<String, Rect>()
    private val flipOffsets = HashMap<String, Animatable<Float, AnimationVector1D>>()

    fun syncItems(pinned: List<OnyxAccount>, regular: List<OnyxAccount>) {
        if (draggedId == null) {
            workingPinned = pinned
            workingRegular = regular
        }
    }

    fun updateRowBounds(accountId: String, bounds: Rect) {
        rowBoundsInRoot[accountId] = bounds
    }

    fun visualTranslationY(accountId: String): Float {
        return if (draggedId == accountId) {
            dragTranslationY
        } else {
            flipOffsets[accountId]?.value ?: 0f
        }
    }

    internal fun startDrag(accountId: String, isPinned: Boolean, fingerRootY: Float) {
        draggedId = accountId
        draggedIsPinned = isPinned
        dragTranslationY = 0f
        lastFingerRootY = fingerRootY
    }

    internal fun onDragBy(deltaY: Float, currentFingerRootY: Float) {
        if (draggedId == null) return
        dragTranslationY += deltaY
        lastFingerRootY = currentFingerRootY
        checkAndSwapNeighbors()
    }

    internal fun onAutoScrolled(consumedScrollDelta: Float) {
        if (draggedId == null) return
        // Scrolling content downward (consumed > 0) shifts slots up visually, so keep
        // the dragged card locked beneath the stationary finger by offsetting +consumedScrollDelta.
        dragTranslationY += consumedScrollDelta
        checkAndSwapNeighbors()
    }

    internal fun finishDrag(onCommit: (pinnedIds: List<String>, regularIds: List<String>) -> Unit) {
        if (draggedId == null) return
        val pinnedIds = workingPinned.map { it.id }
        val regularIds = workingRegular.map { it.id }
        draggedId = null
        dragTranslationY = 0f
        flipOffsets.values.forEach { anim ->
            scope.launch { anim.snapTo(0f) }
        }
        onCommit(pinnedIds, regularIds)
    }

    private fun checkAndSwapNeighbors() {
        val activeId = draggedId ?: return
        val activeBaseBounds = rowBoundsInRoot[activeId] ?: return
        val activeCenterY = activeBaseBounds.top + activeBaseBounds.height * 0.5f + dragTranslationY

        val groupList = if (draggedIsPinned) workingPinned else workingRegular
        val currentIdx = groupList.indexOfFirst { it.id == activeId }
        if (currentIdx < 0) return

        val adjacentIndices = buildList {
            if (currentIdx + 1 < groupList.size) add(currentIdx + 1)
            if (currentIdx - 1 >= 0) add(currentIdx - 1)
        }

        for (candidateIdx in adjacentIndices) {
            val candidate = groupList[candidateIdx]
            val candidateBounds = rowBoundsInRoot[candidate.id] ?: continue
            val candidateCenterY = candidateBounds.top + candidateBounds.height * 0.5f

            val isNeighborAfter = candidateIdx > currentIdx
            val crossed = if (isNeighborAfter) {
                activeCenterY > candidateCenterY
            } else {
                activeCenterY < candidateCenterY
            }

            if (crossed) {
                val mutable = groupList.toMutableList()
                val draggedItem = mutable.removeAt(currentIdx)
                mutable.add(candidateIdx, draggedItem)

                if (draggedIsPinned) {
                    workingPinned = mutable
                } else {
                    workingRegular = mutable
                }

                val newCandidateTop: Float
                val newActiveTop: Float
                if (isNeighborAfter) {
                    newCandidateTop = activeBaseBounds.top
                    newActiveTop = candidateBounds.top + (candidateBounds.height - activeBaseBounds.height)
                } else {
                    newActiveTop = candidateBounds.top
                    newCandidateTop = candidateBounds.top + (activeBaseBounds.height - candidateBounds.height) + activeBaseBounds.height
                }

                // Exact distance between the swapped neighbor slots so visual card stays glued under finger
                val shift = newActiveTop - activeBaseBounds.top
                dragTranslationY -= shift

                rowBoundsInRoot[activeId] = Rect(
                    left = activeBaseBounds.left,
                    top = newActiveTop,
                    right = activeBaseBounds.right,
                    bottom = newActiveTop + activeBaseBounds.height
                )
                rowBoundsInRoot[candidate.id] = Rect(
                    left = candidateBounds.left,
                    top = newCandidateTop,
                    right = candidateBounds.right,
                    bottom = newCandidateTop + candidateBounds.height
                )

                // Animate displaced neighbor from its previous vertical position smoothly (250ms)
                val neighborOffset = flipOffsets.getOrPut(candidate.id) { Animatable(0f) }
                val animDuration = effectiveDuration(PinFoldersMotionTokens.NEIGHBOR_SWAP_MS, reducedMotion)
                val initialNeighborDelta = candidateBounds.top - newCandidateTop
                scope.launch {
                    neighborOffset.snapTo(initialNeighborDelta)
                    neighborOffset.animateTo(0f, tween(animDuration))
                }
                break
            }
        }
    }

    suspend fun runAutoScrollTick(topZonePx: Float, bottomZonePx: Float, maxStepPx: Float) {
        val bounds = viewportBoundsInRoot
        if (bounds.height <= 0f || draggedId == null) return
        val y = lastFingerRootY
        var velocity = 0f
        if (y < bounds.top + topZonePx) {
            velocity = -((bounds.top + topZonePx - y) / 5f)
        } else if (y > bounds.bottom - bottomZonePx) {
            velocity = (y - (bounds.bottom - bottomZonePx)) / 4f
        }
        velocity = velocity.coerceIn(-maxStepPx, maxStepPx)
        if (abs(velocity) > 0.2f) {
            val consumed = listState.scrollBy(velocity)
            if (abs(consumed) > 0.05f) {
                onAutoScrolled(consumed)
            }
        }
    }
}

@Composable
fun rememberPinFoldersReorderState(
    listState: LazyListState,
    pinnedAccounts: List<OnyxAccount>,
    regularAccounts: List<OnyxAccount>
): PinFoldersReorderState {
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val state = remember(listState, reducedMotion) {
        PinFoldersReorderState(scope = scope, listState = listState, reducedMotion = reducedMotion)
    }
    state.syncItems(pinnedAccounts, regularAccounts)

    val topZonePx = with(androidx.compose.ui.platform.LocalDensity.current) { 112.dp.toPx() }
    val bottomZonePx = with(androidx.compose.ui.platform.LocalDensity.current) { 80.dp.toPx() }
    val maxStepPx = 20f

    LaunchedEffect(state.draggedId) {
        while (state.draggedId != null) {
            withFrameMillis {
                // frame pacing
            }
            if (state.draggedId != null) {
                state.runAutoScrollTick(topZonePx, bottomZonePx, maxStepPx)
            }
        }
    }

    return state
}

@Composable
fun Modifier.reorderGripDragHandle(
    accountId: String,
    isPinned: Boolean,
    reorderState: PinFoldersReorderState,
    rowBoundsProvider: () -> Rect,
    onCommitReorder: (pinnedIds: List<String>, regularIds: List<String>) -> Unit
): Modifier {
    val latestCommit by rememberUpdatedState(onCommitReorder)
    val latestBoundsProvider by rememberUpdatedState(rowBoundsProvider)
    var gripCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    return this
        .onGloballyPositioned { coords ->
            gripCoords = coords
        }
        .pointerInput(accountId, reorderState) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                val startRootY = gripCoords?.takeIf { it.isAttached }?.localToRoot(down.position)?.y
                    ?: (latestBoundsProvider().top + down.position.y)
                var lastFingerRootY = startRootY
                reorderState.startDrag(
                    accountId = accountId,
                    isPinned = isPinned,
                    fingerRootY = lastFingerRootY
                )
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                    if (change == null || !change.pressed) {
                        reorderState.finishDrag(latestCommit)
                        break
                    }
                    val currentRootY = gripCoords?.takeIf { it.isAttached }?.localToRoot(change.position)?.y
                        ?: (latestBoundsProvider().top + change.position.y + reorderState.dragTranslationY)
                    val deltaRootY = currentRootY - lastFingerRootY
                    if (abs(deltaRootY) > 0.05f) {
                        change.consume()
                        lastFingerRootY = currentRootY
                        reorderState.onDragBy(deltaRootY, currentRootY)
                    }
                }
            }
        }
}
