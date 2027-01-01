package com.kazemieh.catalog

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.story.GetStoriesUseCase
import com.kazemieh.domain.story.MarkStoryAsSeenUseCase
import com.kazemieh.domain.story.Story
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

// Keep the feed and the open viewer alive when the home list recycles its row.
@Composable
fun rememberHomeStories(
    product: (String) -> Unit,
    category: (Long, String) -> Unit,
    blog: (String) -> Unit,
    load: GetStoriesUseCase = koinInject(),
    seen: MarkStoryAsSeenUseCase = koinInject(),
): @Composable () -> Unit {
    var attempt by remember { mutableIntStateOf(0) }
    val feed by produceState<AppResult<List<Story>>>(AppResult.Loading, attempt) {
        value = AppResult.Loading
        try {
            load().collect { value = it }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            value = AppResult.Error("stories")
        }
    }
    val scope = rememberCoroutineScope()
    var viewer by remember { mutableStateOf<Pair<List<Story>, Int>?>(null) }
    val viewed = remember { mutableStateMapOf<Long, Boolean>() }
    viewer?.let { (stories, index) ->
        StoryDetailScreen(
            stories, index, onClose = { viewer = null },
            onStorySeen = { id ->
                scope.launch {
                    try {
                        seen(id)
                        viewed[id] = true
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        // Leave the ring unread if local storage rejected the update.
                    }
                }
            },
            onProductClick = { viewer = null; product(it.toString()) },
            onCategoryClick = { viewer = null; category(it, "") },
            onBlogClick = { viewer = null; blog(it) },
        )
    }
    return {
        when (val result = feed) {
            is AppResult.Loading -> StoryCircleRow(emptyList(), true) {}
            is AppResult.Error -> TextButton(onClick = { attempt++ }) {
                Text(stringResource(Resources.String.FeatStories) + " · " + stringResource(Resources.String.VwRetry))
            }
            is AppResult.Success -> if (result.data.isNotEmpty()) {
                val items = result.data.map { if (viewed[it.id] == true) it.copy(isSeen = true) else it }
                StoryCircleRow(items, false) { viewer = items to it }
            }
        }
    }
}
