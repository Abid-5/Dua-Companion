package com.abid.duacompanion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abid.duacompanion.data.DuaRepository
import com.abid.duacompanion.di.AppContainer
import com.abid.duacompanion.domain.Dua
import com.abid.duacompanion.domain.matchesSearch
import com.abid.duacompanion.platform.isIosGlass
import com.abid.duacompanion.ui.adaptive.AdaptiveLoading
import com.abid.duacompanion.ui.adaptive.AdaptiveSegmented
import com.abid.duacompanion.ui.adaptive.AdaptiveTopBar
import com.abid.duacompanion.ui.adaptive.LocalHazeState
import com.abid.duacompanion.ui.adaptive.optionalHazeSource
import com.abid.duacompanion.ui.components.DuaPreviewCard
import com.abid.duacompanion.ui.components.FilterChipsRow
import com.abid.duacompanion.ui.components.NoorSearchField
import com.abid.duacompanion.ui.theme.Spacing
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val repository: DuaRepository,
) : ViewModel() {
    val snapshot = repository.snapshot

    fun toggleBookmark(dua: Dua) {
        viewModelScope.launch { repository.toggleBookmark(dua.id, dua.isBookmarked) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllDuasScreen(
    onOpenDua: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm: LibraryViewModel = viewModel { LibraryViewModel(AppContainer.repository) }
    val snapshot by vm.snapshot.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("all") }
    var sortIndex by remember { mutableIntStateOf(0) } // 0 = Recent, 1 = A-Z

    val listState = rememberLazyListState()
    val showCompactIosTitle by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 70 }
    }
    val hazeState = rememberHazeState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val tagNameById = remember(snapshot.tags) { snapshot.tags.associate { it.id to it.name } }
    val activityNameById = remember(snapshot.activities) { snapshot.activities.associate { it.id to it.name } }

    val totalCount = snapshot.duas.size
    val bookmarkedCount = remember(snapshot.duas) { snapshot.duas.count { it.isBookmarked } }
    val subtitleText = "$totalCount ${if (totalCount == 1) "Dua" else "Duas"} · $bookmarkedCount Bookmarked"

    val filterChips = remember {
        listOf(
            "all" to "All",
            "bookmarked" to "Bookmarked",
            "preloaded" to "Pre-loaded",
            "custom" to "My Custom",
            "image" to "With Image",
        )
    }

    val filteredDuas = remember(snapshot.duas, searchQuery, selectedFilter, sortIndex, tagNameById) {
        val base = snapshot.duas.filter { dua ->
            val matchesFilter = when (selectedFilter) {
                "bookmarked" -> dua.isBookmarked
                "preloaded" -> dua.isPreloaded
                "custom" -> !dua.isPreloaded
                "image" -> dua.imagePaths.isNotEmpty()
                else -> true
            }
            if (!matchesFilter) return@filter false
            val tags = dua.tagIds.mapNotNull { tagNameById[it] }
            matchesSearch(dua, searchQuery, tags)
        }
        if (sortIndex == 1) {
            base.sortedBy { it.title.lowercase() }
        } else {
            base.sortedWith(compareByDescending<Dua> { it.createdAt }.thenByDescending { it.id })
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomPadding = if (isIosGlass) navBottom + 24.dp else Spacing.section * 2

    val listContent: @Composable (PaddingValues) -> Unit = { innerPadding ->
        if (!snapshot.isLoaded) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AdaptiveLoading(contained = true)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .optionalHazeSource(hazeState),
                contentPadding = PaddingValues(
                    top = if (isIosGlass) statusTop + 56.dp else innerPadding.calculateTopPadding() + Spacing.md,
                    bottom = bottomPadding,
                    start = Spacing.pageMargin,
                    end = Spacing.pageMargin,
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                if (isIosGlass) {
                    item(key = "ios_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.xs),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "All Duas",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            AdaptiveSegmented(
                                options = listOf("Recent", "A–Z"),
                                selectedIndex = sortIndex,
                                onSelect = { sortIndex = it },
                            )
                        }
                    }
                }

                item(key = "search_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        NoorSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Search Arabic, transliteration, or meaning...",
                        )
                        FilterChipsRow(
                            items = filterChips,
                            selectedKey = selectedFilter,
                            onSelect = { selectedFilter = it },
                        )
                    }
                }

                if (filteredDuas.isEmpty()) {
                    item(key = "empty_library") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Spacing.section),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Text(
                                text = "No Duas match this filter",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Clear your search or choose another filter chip.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(filteredDuas, key = { it.id }) { dua ->
                        val firstAct = dua.activityIds.firstOrNull()?.let { activityNameById[it] }
                        val meta = listOfNotNull(
                            firstAct,
                            if (dua.isPreloaded) "Pre-loaded" else "My Custom",
                            if (dua.imagePaths.isNotEmpty()) "Image" else null,
                        ).joinToString(" · ")
                        DuaPreviewCard(
                            dua = dua,
                            metaText = meta,
                            isCustomAccent = !dua.isPreloaded,
                            onClick = { onOpenDua(dua.id) },
                            onToggleBookmark = { vm.toggleBookmark(dua) },
                        )
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        if (isIosGlass) {
            Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                listContent(PaddingValues(0.dp))
                AdaptiveTopBar(
                    title = "All Duas",
                    showCompactTitleOnIos = showCompactIosTitle,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        } else {
            Scaffold(
                modifier = modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                containerColor = MaterialTheme.colorScheme.surface,
                topBar = {
                    AdaptiveTopBar(
                        title = "All Duas",
                        subtitle = subtitleText,
                        large = true,
                        scrollBehavior = scrollBehavior,
                        actions = {
                            Box(modifier = Modifier.padding(end = Spacing.sm)) {
                                AdaptiveSegmented(
                                    options = listOf("Recent", "A–Z"),
                                    selectedIndex = sortIndex,
                                    onSelect = { sortIndex = it },
                                )
                            }
                        },
                    )
                },
            ) { innerPadding ->
                listContent(innerPadding)
            }
        }
    }
}
