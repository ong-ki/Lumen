package com.habittrack.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/**
 * Smart two-stage scroll-to-top Back handler for [LazyListState].
 *
 * Uses [derivedStateOf] on [LazyListState.canScrollBackward] so normal scrolling never triggers
 * unnecessary recompositions. When scrolled down, system Back triggers a light haptic tap and
 * smoothly animates back to item 0; when already at the top, the handler disables itself so
 * system Back falls through to normal back navigation / app exit.
 *
 * Returns an action lambda suitable for top-bar `←` Back buttons so both system Back and top-bar
 * Back share identical two-stage behavior.
 */
@Composable
fun rememberScrollBackAction(
    listState: LazyListState,
    onBackAtTop: (() -> Unit)? = null,
): () -> Unit {
    val scope = rememberCoroutineScope()
    val haptics = LocalLumenHaptics.current
    val isScrolledDown by remember(listState) {
        derivedStateOf { listState.canScrollBackward }
    }
    BackHandler(enabled = isScrolledDown) {
        haptics.tap()
        scope.launch { listState.animateScrollToItem(0) }
    }
    return remember(listState, onBackAtTop) {
        {
            if (listState.canScrollBackward) {
                haptics.tap()
                scope.launch { listState.animateScrollToItem(0) }
            } else {
                onBackAtTop?.invoke()
            }
        }
    }
}

/**
 * Smart two-stage scroll-to-top Back handler for [ScrollState].
 * See [LazyListState] overload for behavior details.
 */
@Composable
fun rememberScrollBackAction(
    scrollState: ScrollState,
    onBackAtTop: (() -> Unit)? = null,
): () -> Unit {
    val scope = rememberCoroutineScope()
    val haptics = LocalLumenHaptics.current
    val isScrolledDown by remember(scrollState) {
        derivedStateOf { scrollState.value > 0 }
    }
    BackHandler(enabled = isScrolledDown) {
        haptics.tap()
        scope.launch { scrollState.animateScrollTo(0) }
    }
    return remember(scrollState, onBackAtTop) {
        {
            if (scrollState.value > 0) {
                haptics.tap()
                scope.launch { scrollState.animateScrollTo(0) }
            } else {
                onBackAtTop?.invoke()
            }
        }
    }
}
