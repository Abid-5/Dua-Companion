package com.abid.duacompanion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abid.duacompanion.data.DuaRepository
import com.abid.duacompanion.di.AppContainer
import com.abid.duacompanion.domain.ActivityItem
import com.abid.duacompanion.domain.Dua
import com.abid.duacompanion.domain.HIJRI_MONTH_NAMES
import com.abid.duacompanion.domain.TimeSlot
import com.abid.duacompanion.domain.currentSlot
import com.abid.duacompanion.domain.formatCityFromTimeZone
import com.abid.duacompanion.domain.greetingForHour
import com.abid.duacompanion.domain.matchesSearch
import com.abid.duacompanion.domain.slotOrderFrom
import com.abid.duacompanion.platform.currentHijriDate
import com.abid.duacompanion.platform.isIosGlass
import com.abid.duacompanion.ui.adaptive.AdaptiveFab
import com.abid.duacompanion.ui.adaptive.AdaptiveLoading
import com.abid.duacompanion.ui.adaptive.AdaptiveTonalButton
import com.abid.duacompanion.ui.adaptive.LocalHazeState
import com.abid.duacompanion.ui.adaptive.optionalHazeSource
import com.abid.duacompanion.ui.components.CoverBanner
import com.abid.duacompanion.ui.components.DuaPreviewCard
import com.abid.duacompanion.ui.components.FilterChipsRow
import com.abid.duacompanion.ui.components.NoorSearchField
import com.abid.duacompanion.ui.components.SectionHeader
import com.abid.duacompanion.ui.components.TimeSlotHeroCard
import com.abid.duacompanion.ui.icons.NoorIcons
import com.abid.duacompanion.ui.theme.Spacing
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class HomeViewModel(
    private val repository: DuaRepository,
) : ViewModel() {
    val snapshot = repository.snapshot

    fun toggleBookmark(dua: Dua) {
        viewModelScope.launch {
            repository.toggleBookmark(dua.id, dua.isBookmarked)
        }
    }
}

@Composable
fun HomeScreen(
    onOpenCustomize: () -> Unit,
    onOpenDua: (Long) -> Unit,
    onAddDua: () -> Unit,
    onOpenActivity: (Long) -> Unit,
    onOpenSlot: (TimeSlot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm: HomeViewModel = viewModel { HomeViewModel(AppContainer.repository) }
    val snapshot by vm.snapshot.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("all") }

    val initialTime = remember {
        runCatching {
            val tz = TimeZone.currentSystemDefault()
            val local = Clock.System.now().toLocalDateTime(tz)
            val city = formatCityFromTimeZone(tz.id)
            val (day, monthIdx, _) = currentHijriDate()
            val monthName = HIJRI_MONTH_NAMES.getOrElse(monthIdx) { "" }
            Triple(local.hour, local.hour * 60 + local.minute, "$city · $day $monthName")
        }.getOrElse { Triple(12, 12 * 60, "Dhaka") }
    }
    var nowMinutes by remember { mutableIntStateOf(initialTime.second) }
    var nowHour by remember { mutableIntStateOf(initialTime.first) }
    var hijriLabel by remember { mutableStateOf(initialTime.third) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            runCatching {
                val tz = TimeZone.currentSystemDefault()
                val local = Clock.System.now().toLocalDateTime(tz)
                nowHour = local.hour
                nowMinutes = local.hour * 60 + local.minute
                val city = formatCityFromTimeZone(tz.id)
                val (day, monthIdx, _) = currentHijriDate()
                val monthName = HIJRI_MONTH_NAMES.getOrElse(monthIdx) { "" }
                hijriLabel = "$city · $day $monthName"
            }
        }
    }

    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 80 }
    }
    val hazeState = rememberHazeState()
    val scope = rememberCoroutineScope()

    val tagNameById = remember(snapshot.tags) { snapshot.tags.associate { it.id to it.name } }
    val activityNameById = remember(snapshot.activities) { snapshot.activities.associate { it.id to it.name } }

    val activeSlot = remember(nowMinutes, snapshot.settings.slotStarts) {
        currentSlot(nowMinutes, snapshot.settings.slotStarts)
    }
    val orderedSlots = remember(activeSlot) { slotOrderFrom(activeSlot) }

    val duasBySlot = remember(snapshot.duas, snapshot.activities) {
        val activitySlotById = snapshot.activities.associate { it.id to it.timeSlot }
        TimeSlot.entries.associateWith { slot ->
            snapshot.duas.filter { dua ->
                slot in dua.timeSlots || dua.activityIds.any { actId -> activitySlotById[actId] == slot }
            }
        }
    }

    val filterChips = remember(snapshot.tags) {
        buildList {
            add("all" to "All")
            snapshot.tags.forEach { tag -> add("tag:${tag.id}" to tag.name) }
            add("custom" to "My Custom")
        }
    }

    val isFiltering = searchQuery.isNotBlank() || selectedFilter != "all"
    val filteredDuas = remember(snapshot.duas, searchQuery, selectedFilter, tagNameById) {
        if (!isFiltering) {
            emptyList()
        } else {
            snapshot.duas.filter { dua ->
                val matchesChip = when {
                    selectedFilter == "all" -> true
                    selectedFilter == "custom" -> !dua.isPreloaded
                    selectedFilter.startsWith("tag:") -> {
                        val tagId = selectedFilter.removePrefix("tag:").toLongOrNull()
                        tagId != null && tagId in dua.tagIds
                    }
                    else -> true
                }
                if (!matchesChip) return@filter false
                val tagNames = dua.tagIds.mapNotNull { tagNameById[it] }
                matchesSearch(dua, searchQuery, tagNames)
            }
        }
    }

    val selectedActivities: List<ActivityItem> = remember(snapshot.activities) {
        snapshot.activities.filter { it.isSelected }
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val listBottomPadding = if (isIosGlass) {
        navBottomInset + 92.dp
    } else {
        Spacing.section + 88.dp
    }

    val homeContent: @Composable () -> Unit = {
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
                    top = statusTopInset + Spacing.lg,
                    bottom = listBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.xl),
            ) {
                // Header
                item(key = "header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.pageMargin),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = Spacing.md)) {
                            Text(
                                text = hijriLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = greetingForHour(nowHour),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        AdaptiveTonalButton(onClick = onOpenCustomize) {
                            Icon(
                                imageVector = NoorIcons.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text("Customize", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Search & Filter Chips
                item(key = "search_filters") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.pageMargin),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        NoorSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Search Duas, tags, or moments...",
                        )
                        FilterChipsRow(
                            items = filterChips,
                            selectedKey = selectedFilter,
                            onSelect = { selectedFilter = it },
                        )
                    }
                }

                if (isFiltering) {
                    item(key = "results_header") {
                        SectionHeader(
                            title = "Results",
                            trailing = "${filteredDuas.size} ${if (filteredDuas.size == 1) "Dua" else "Duas"}",
                            modifier = Modifier.padding(horizontal = Spacing.pageMargin),
                        )
                    }

                    if (filteredDuas.isEmpty()) {
                        item(key = "results_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.pageMargin, vertical = Spacing.section),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                            ) {
                                Text(
                                    text = "No matching Duas found",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Try searching another phrase or add your own custom Dua.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(filteredDuas, key = { it.id }) { dua ->
                            val firstAct = dua.activityIds.firstOrNull()?.let { activityNameById[it] }
                            val firstTag = dua.tagIds.firstOrNull()?.let { tagNameById[it] }
                            val meta = listOfNotNull(
                                firstAct,
                                if (dua.isPreloaded) "Pre-loaded" else "My Custom",
                                firstTag,
                            ).joinToString(" · ")
                            DuaPreviewCard(
                                dua = dua,
                                metaText = meta.ifEmpty { if (dua.isPreloaded) "Pre-loaded" else "My Custom" },
                                isCustomAccent = !dua.isPreloaded,
                                onClick = { onOpenDua(dua.id) },
                                onToggleBookmark = { vm.toggleBookmark(dua) },
                                modifier = Modifier.padding(horizontal = Spacing.pageMargin),
                            )
                        }
                    }
                } else {
                    // 5-Prayer-Time Hero Carousel
                    item(key = "hero_carousel") {
                        val pagerState = rememberPagerState(pageCount = { orderedSlots.size })
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            HorizontalPager(
                                state = pagerState,
                                contentPadding = PaddingValues(start = Spacing.pageMargin, end = 52.dp),
                                pageSpacing = Spacing.md,
                            ) { page ->
                                val slot = orderedSlots[page]
                                val startMinutes = snapshot.settings.slotStarts[slot] ?: slot.defaultMinutes
                                val slotDuas = duasBySlot[slot].orEmpty()
                                TimeSlotHeroCard(
                                    slot = slot,
                                    startMinutes = startMinutes,
                                    duas = slotDuas,
                                    onOpenSlotCollection = { onOpenSlot(slot) },
                                    onOpenDua = onOpenDua,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                orderedSlots.forEachIndexed { idx, slot ->
                                    val selected = pagerState.currentPage == idx
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .height(8.dp)
                                            .width(if (selected) 24.dp else 8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant,
                                            )
                                            .clickable {
                                                scope.launch { pagerState.animateScrollToPage(idx) }
                                            },
                                    )
                                }
                            }
                        }
                    }

                    // Everyday Activities Section
                    item(key = "activities_header") {
                        SectionHeader(
                            title = "Everyday Activities",
                            trailing = "${selectedActivities.size} active",
                            modifier = Modifier.padding(horizontal = Spacing.pageMargin),
                        )
                    }

                    if (selectedActivities.isEmpty()) {
                        item(key = "activities_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.pageMargin),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                            ) {
                                Text(
                                    text = "No activity cards active. Tap Customize to enable or create activity cards.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(selectedActivities, key = { "act_${it.id}" }) { activity ->
                            CoverBanner(
                                activity = activity,
                                onClick = { onOpenActivity(activity.id) },
                                modifier = Modifier.padding(horizontal = Spacing.pageMargin),
                            )
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        if (isIosGlass) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                homeContent()
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = Spacing.pageMargin, bottom = navBottomInset + 14.dp),
                ) {
                    AdaptiveFab(
                        text = "Add Dua",
                        icon = NoorIcons.Add,
                        expanded = true,
                        onClick = onAddDua,
                    )
                }
            }
        } else {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.surface,
                floatingActionButton = {
                    Box(modifier = Modifier.padding(bottom = Spacing.md)) {
                        AdaptiveFab(
                            text = "Add Dua",
                            icon = NoorIcons.Add,
                            expanded = fabExpanded,
                            onClick = onAddDua,
                        )
                    }
                },
            ) { _ ->
                homeContent()
            }
        }
    }
}
