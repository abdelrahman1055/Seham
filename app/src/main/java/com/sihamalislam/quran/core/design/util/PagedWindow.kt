package com.sihamalislam.quran.core.design.util

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.distinctUntilChanged

/** How many rows a list shows before the user asks for more. */
const val PAGE_SIZE = 20

/** The most rows a single "load more" step is allowed to add. */
const val MAX_PAGE_SIZE = 100

/**
 * The visible window over a long list, plus the action that grows it.
 *
 * [visibleCount] is how many items the caller should draw, [hasMore] says whether
 * anything is left, and [loadMore] grows the window by one page.
 */
class PagedWindow(
    val visibleCount: Int,
    val hasMore: Boolean,
    private val grow: () -> Unit
) {
    fun loadMore() = grow()
}

/**
 * Reveals a long list [pageSize] items at a time and grows the window when the user
 * scrolls to the last visible row. The data behind the list is untouched: only how
 * much of it is drawn changes, so results and order stay exactly as they were.
 *
 * [totalCount] resets the window, which is what a new search or a new surah needs.
 */
@Composable
fun rememberPagedWindow(
    totalCount: Int,
    listState: LazyListState,
    pageSize: Int = PAGE_SIZE
): PagedWindow {
    val step = pageSize.coerceIn(1, MAX_PAGE_SIZE)
    var visibleCount by remember(totalCount) {
        mutableIntStateOf(if (totalCount <= step) totalCount else step)
    }
    val shown = visibleCount.coerceAtMost(totalCount)

    LaunchedEffect(listState, totalCount, shown, step) {
        if (shown >= totalCount) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .distinctUntilChanged()
            .collect { lastVisible ->
                if (lastVisible >= shown - 1) {
                    visibleCount = (shown + step).coerceAtMost(totalCount)
                }
            }
    }

    return PagedWindow(
        visibleCount = shown,
        hasMore = shown < totalCount,
        grow = { visibleCount = (shown + step).coerceAtMost(totalCount) }
    )
}

/**
 * The row a paged list shows under its last item, so the window can also be grown
 * by tapping when the list is already at the bottom.
 */
@Composable
fun LoadMoreRow(
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!hasMore) return
    TextButton(
        onClick = onLoadMore,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(text = "تحميل المزيد")
    }
}
