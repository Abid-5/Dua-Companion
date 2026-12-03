package com.abid.duacompanion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abid.duacompanion.data.DuaRepository
import com.abid.duacompanion.di.AppContainer
import com.abid.duacompanion.domain.Dua
import com.abid.duacompanion.platform.isIosGlass
import com.abid.duacompanion.ui.adaptive.AdaptiveIconToggle
import com.abid.duacompanion.ui.adaptive.AdaptiveLoading
import com.abid.duacompanion.ui.adaptive.AdaptiveTonalButton
import com.abid.duacompanion.ui.adaptive.AdaptiveTopBar
import com.abid.duacompanion.ui.adaptive.LocalHazeState
import com.abid.duacompanion.ui.adaptive.optionalHazeSource
import com.abid.duacompanion.ui.components.ArabicText
import com.abid.duacompanion.ui.components.FullscreenImageDialog
import com.abid.duacompanion.ui.components.LocalImage
import com.abid.duacompanion.ui.components.icon
import com.abid.duacompanion.ui.icons.NoorIcons
import com.abid.duacompanion.ui.theme.Spacing
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

class DuaDetailViewModel(
    private val repository: DuaRepository,
) : ViewModel() {
    val snapshot = repository.snapshot

    fun toggleBookmark(dua: Dua) {
        viewModelScope.launch {
            repository.toggleBookmark(dua.id, dua.isBookmarked)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DuaDetailScreen(
    duaId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenActivity: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm: DuaDetailViewModel = viewModel { DuaDetailViewModel(AppContainer.repository) }
    val snapshot by vm.snapshot.collectAsState()
    val dua = remember(snapshot.duas, duaId) { snapshot.duas.firstOrNull { it.id == duaId } }

    var previewImagePath by remember { mutableStateOf<String?>(null) }
    val hazeState = rememberHazeState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    if (previewImagePath != null) {
        FullscreenImageDialog(
            relativePath = previewImagePath!!,
            onDismiss = { previewImagePath = null },
        )
    }

    val statusLabel = if (dua?.isPreloaded == true) "Pre-loaded · Verified" else "My Custom"

    val topActions: @Composable () -> Unit = {
        if (dua != null) {
            AdaptiveIconToggle(
                checked = dua.isBookmarked,
                onCheckedChange = { vm.toggleBookmark(dua) },
                icon = NoorIcons.Bookmark,
                checkedIcon = NoorIcons.BookmarkFilled,
                contentDescription = if (dua.isBookmarked) "Remove bookmark" else "Bookmark Dua",
            )
            AdaptiveTonalButton(onClick = { onEdit(dua.id) }, useGlass = isIosGlass) {
                Icon(
                    imageVector = NoorIcons.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text("Edit", style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        val body: @Composable (PaddingValues) -> Unit = { innerPadding ->
            if (!snapshot.isLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AdaptiveLoading(contained = true)
                }
            } else if (dua == null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(Spacing.pageMargin),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        Text(
                            text = "Dua not found",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        AdaptiveTonalButton(onClick = onBack) {
                            Text("Go Back")
                        }
                    }
                }
            } else {
                val linkedActivities = snapshot.activities.filter { it.id in dua.activityIds }
                val linkedTags = snapshot.tags.filter { it.id in dua.tagIds }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .optionalHazeSource(hazeState),
                    contentPadding = PaddingValues(
                        top = if (isIosGlass) statusTop + 64.dp else innerPadding.calculateTopPadding() + Spacing.md,
                        bottom = navBottom + Spacing.section * 2,
                        start = Spacing.pageMargin,
                        end = Spacing.pageMargin,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.section),
                ) {
                    // Title & Context Chips
                    item(key = "title_chips") {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            Text(
                                text = dua.title,
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (linkedActivities.isNotEmpty() || linkedTags.isNotEmpty() || dua.timeSlots.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                                ) {
                                    linkedActivities.forEach { act ->
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .clip(MaterialTheme.shapes.medium)
                                                .clickable { onOpenActivity(act.id) },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                            ) {
                                                Icon(
                                                    imageVector = act.icon(),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = act.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                    linkedTags.forEach { tag ->
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        ) {
                                            Text(
                                                text = tag.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                                            )
                                        }
                                    }
                                    dua.timeSlots.forEach { slot ->
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                            ) {
                                                Icon(
                                                    imageVector = slot.icon(),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = slot.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Distraction-Free Dua Reading Card
                    item(key = "reading_card") {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(Spacing.xl),
                                verticalArrangement = Arrangement.spacedBy(Spacing.xl),
                            ) {
                                if (!dua.arabicText.isNullOrBlank()) {
                                    ArabicText(text = dua.arabicText)
                                }

                                if (!dua.transliteration.isNullOrBlank()) {
                                    if (!dua.arabicText.isNullOrBlank()) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        Text(
                                            text = "Transliteration",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = dua.transliteration,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }

                                if (!dua.translation.isNullOrBlank() || !dua.reference.isNullOrBlank()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        Text(
                                            text = "Translation",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        if (!dua.translation.isNullOrBlank()) {
                                            Text(
                                                text = dua.translation,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        if (!dua.reference.isNullOrBlank()) {
                                            Text(
                                                text = dua.reference,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // V2 Audio Placeholder Card
                    item(key = "audio_v2") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = NoorIcons.GraphicEq,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "Audio & Voice Notes",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Scheduled for V2 release",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = "V2",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                    )
                                }
                            }
                        }
                    }

                    // Attached References
                    if (dua.imagePaths.isNotEmpty()) {
                        item(key = "attachments") {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Attached Reference",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Stored offline",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                dua.imagePaths.forEachIndexed { idx, path ->
                                    Surface(
                                        shape = MaterialTheme.shapes.extraLarge,
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.extraLarge)
                                            .clickable { previewImagePath = path },
                                    ) {
                                        Column {
                                            LocalImage(
                                                relativePath = path,
                                                contentDescription = "Attached reference ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(196.dp),
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = if (dua.imagePaths.size == 1) "Tap to zoom · Offline copy" else "Reference ${idx + 1} · Tap to zoom",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Icon(
                                                    imageVector = NoorIcons.VerifiedUser,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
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
        }

        if (isIosGlass) {
            Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                body(PaddingValues(0.dp))
                AdaptiveTopBar(
                    title = statusLabel,
                    onBack = onBack,
                    showCompactTitleOnIos = false,
                    actions = { topActions() },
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
                        title = "",
                        onBack = onBack,
                        scrollBehavior = scrollBehavior,
                        actions = {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = Spacing.sm),
                            )
                            topActions()
                        },
                    )
                },
            ) { innerPadding ->
                body(innerPadding)
            }
        }
    }
}
