package com.abid.duacompanion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abid.duacompanion.data.DuaRepository
import com.abid.duacompanion.di.AppContainer
import com.abid.duacompanion.domain.Dua
import com.abid.duacompanion.domain.TimeSlot
import com.abid.duacompanion.domain.formatTime
import com.abid.duacompanion.platform.isIosGlass
import com.abid.duacompanion.ui.adaptive.AdaptiveButton
import com.abid.duacompanion.ui.adaptive.AdaptiveLoading
import com.abid.duacompanion.ui.adaptive.AdaptiveTonalButton
import com.abid.duacompanion.ui.adaptive.GlassSurface
import com.abid.duacompanion.ui.adaptive.LocalHazeState
import com.abid.duacompanion.ui.adaptive.optionalHazeSource
import com.abid.duacompanion.ui.components.DuaPreviewCard
import com.abid.duacompanion.ui.components.LinkDuaSheet
import com.abid.duacompanion.ui.components.LocalImage
import com.abid.duacompanion.ui.components.icon
import com.abid.duacompanion.ui.icons.NoorIcons
import com.abid.duacompanion.ui.theme.Spacing
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

class CollectionViewModel(
    private val repository: DuaRepository,
) : ViewModel() {
    val snapshot = repository.snapshot

    fun toggleBookmark(dua: Dua) {
        viewModelScope.launch { repository.toggleBookmark(dua.id, dua.isBookmarked) }
    }

    fun setActivityLinked(duaId: Long, activityId: Long, linked: Boolean) {
        viewModelScope.launch { repository.setDuaActivityLinked(duaId, activityId, linked) }
    }

    fun setSlotLinked(duaId: Long, slot: TimeSlot, linked: Boolean) {
        viewModelScope.launch { repository.setDuaSlotLinked(duaId, slot, linked) }
    }
}

@Composable
fun ActivityCollectionScreen(
    activityId: Long?,
    slotKey: String?,
    onBack: () -> Unit,
    onOpenDua: (Long) -> Unit,
    onAddNewDua: (prefillActivityId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm: CollectionViewModel = viewModel { CollectionViewModel(AppContainer.repository) }
    val snapshot by vm.snapshot.collectAsState()
    var showLinkSheet by remember { mutableStateOf(false) }

    val slot = remember(slotKey) { TimeSlot.fromStorageKey(slotKey) }
    val activity = remember(snapshot.activities, activityId) {
        activityId?.let { id -> snapshot.activities.firstOrNull { it.id == id } }
    }

    val tagNameById = remember(snapshot.tags) { snapshot.tags.associate { it.id to it.name } }

    val linkedDuas = remember(snapshot.duas, snapshot.activities, activityId, slot) {
        when {
            activity != null -> snapshot.duas.filter { activity.id in it.activityIds }
            slot != null -> {
                val actIdsInSlot = snapshot.activities.filter { it.timeSlot == slot }.mapTo(HashSet()) { it.id }
                snapshot.duas.filter { dua ->
                    slot in dua.timeSlots || dua.activityIds.any { it in actIdsInSlot }
                }
            }
            else -> emptyList()
        }
    }

    val directlyLinkedIds = remember(snapshot.duas, activityId, slot) {
        when {
            activity != null -> snapshot.duas.filter { activity.id in it.activityIds }.mapTo(HashSet()) { it.id }
            slot != null -> snapshot.duas.filter { slot in it.timeSlots }.mapTo(HashSet()) { it.id }
            else -> emptySet()
        }
    }

    if (showLinkSheet) {
        LinkDuaSheet(
            title = if (activity != null) "Link Duas to ${activity.name}" else "Link Duas to ${slot?.label ?: "Slot"}",
            allDuas = snapshot.duas,
            linkedIds = directlyLinkedIds,
            tagMap = tagNameById,
            onToggleLink = { duaId, linked ->
                if (activity != null) {
                    vm.setActivityLinked(duaId, activity.id, linked)
                } else if (slot != null) {
                    vm.setSlotLinked(duaId, slot, linked)
                }
            },
            onDismiss = { showLinkSheet = false },
        )
    }

    val hazeState = rememberHazeState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
        ) { _ ->
            if (!snapshot.isLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AdaptiveLoading(contained = true)
                }
                return@Scaffold
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .optionalHazeSource(hazeState),
                contentPadding = PaddingValues(bottom = navBottom + Spacing.section * 2),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                // Cover / Slot Header
                item(key = "cover_header") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(228.dp),
                    ) {
                        if (activity != null) {
                            LocalImage(
                                relativePath = activity.cardImagePath,
                                defaultCoverKey = activity.defaultCoverKey,
                                fallbackIcon = activity.icon(),
                                fallbackIconSize = 64.dp,
                                contentDescription = activity.name,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x66191C1D),
                                                Color(0xBF191C1D),
                                                Color(0xF2191C1D),
                                            ),
                                        ),
                                    ),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.colorScheme.primary,
                                            ),
                                        ),
                                    ),
                            ) {
                                if (slot != null) {
                                    Icon(
                                        imageVector = slot.icon(),
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = Spacing.xl)
                                            .size(96.dp),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(Spacing.pageMargin),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (isIosGlass) {
                                    GlassSurface(
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clickable(role = Role.Button, onClick = onBack),
                                    ) {
                                        Icon(
                                            imageVector = NoorIcons.ChevronLeft,
                                            contentDescription = "Back",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(22.dp),
                                        )
                                    }
                                    GlassSurface(
                                        shape = CircleShape,
                                        modifier = Modifier.clickable(role = Role.Button) { showLinkSheet = true },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                        ) {
                                            Icon(
                                                imageVector = NoorIcons.AddLink,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Link Dua",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clickable(role = Role.Button, onClick = onBack),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = NoorIcons.ArrowBack,
                                                contentDescription = "Back",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                    AdaptiveTonalButton(onClick = { showLinkSheet = true }) {
                                        Icon(
                                            imageVector = NoorIcons.AddLink,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text("Link Dua", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                val metaLine = if (activity != null) {
                                    val coverType = if (activity.cardImagePath != null) "Custom cover" else "Default cover"
                                    "${linkedDuas.size} ${if (linkedDuas.size == 1) "Dua" else "Duas"} linked · $coverType"
                                } else if (slot != null) {
                                    val startMin = snapshot.settings.slotStarts[slot] ?: slot.defaultMinutes
                                    "${linkedDuas.size} ${if (linkedDuas.size == 1) "Dua" else "Duas"} · ${slot.label} · ${formatTime(startMin)}"
                                } else {
                                    ""
                                }
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.92f),
                                )
                                Text(
                                    text = activity?.name ?: slot?.let { "${it.label} Duas" } ?: "Collection",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                if (linkedDuas.isEmpty()) {
                    item(key = "empty_collection") {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.pageMargin),
                        ) {
                            Column(
                                modifier = Modifier.padding(Spacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                            ) {
                                Text(
                                    text = "No Duas linked yet",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Link existing supplications from your library or create a new custom Dua for this routine.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AdaptiveTonalButton(onClick = { showLinkSheet = true }) {
                                        Text("Link Dua", style = MaterialTheme.typography.labelMedium)
                                    }
                                    AdaptiveButton(
                                        onClick = { onAddNewDua(activity?.id ?: -1L) },
                                    ) {
                                        Text("Add new Dua", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(linkedDuas, key = { it.id }) { dua ->
                        val firstTag = dua.tagIds.firstOrNull()?.let { tagNameById[it] }
                        val meta = listOfNotNull(
                            if (dua.isPreloaded) "Pre-loaded" else "My Custom",
                            firstTag,
                        ).joinToString(" · ")
                        DuaPreviewCard(
                            dua = dua,
                            metaText = meta,
                            isCustomAccent = !dua.isPreloaded,
                            showReadFooter = true,
                            onClick = { onOpenDua(dua.id) },
                            onToggleBookmark = { vm.toggleBookmark(dua) },
                            modifier = Modifier.padding(horizontal = Spacing.pageMargin),
                        )
                    }
                }
            }
        }
    }
}
