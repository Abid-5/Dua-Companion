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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abid.duacompanion.data.DuaRepository
import com.abid.duacompanion.di.AppContainer
import com.abid.duacompanion.domain.DuaDraft
import com.abid.duacompanion.domain.TimeSlot
import com.abid.duacompanion.platform.isIosGlass
import com.abid.duacompanion.platform.readClipboardText
import com.abid.duacompanion.platform.rememberImagePicker
import com.abid.duacompanion.storage.ImageStore
import com.abid.duacompanion.ui.adaptive.AdaptiveButton
import com.abid.duacompanion.ui.adaptive.AdaptiveTopBar
import com.abid.duacompanion.ui.adaptive.LocalHazeState
import com.abid.duacompanion.ui.adaptive.optionalHazeSource
import com.abid.duacompanion.ui.components.ConfirmDialog
import com.abid.duacompanion.ui.components.LocalImage
import com.abid.duacompanion.ui.components.PasteButton
import com.abid.duacompanion.ui.icons.NoorIcons
import com.abid.duacompanion.ui.theme.LocalArabicStyle
import com.abid.duacompanion.ui.theme.Spacing
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddEditViewModel(
    private val repository: DuaRepository,
    private val imageStore: ImageStore,
) : ViewModel() {
    val snapshot = repository.snapshot

    suspend fun saveDua(draft: DuaDraft): Long = repository.saveDua(draft)

    suspend fun deleteDua(duaId: Long) = repository.deleteDua(duaId)

    suspend fun createTag(name: String): Long = repository.createOrGetTag(name)

    suspend fun savePickedJpeg(bytes: ByteArray): String = withContext(Dispatchers.IO) {
        imageStore.saveJpeg(bytes)
    }

    suspend fun deleteUnsavedImages(paths: List<String>) = withContext(Dispatchers.IO) {
        paths.forEach { imageStore.delete(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditDuaScreen(
    duaId: Long,
    prefillActivityId: Long,
    onClose: () -> Unit,
    onSaved: (Long) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm: AddEditViewModel = viewModel {
        AddEditViewModel(AppContainer.repository, AppContainer.imageStore)
    }
    val snapshot by vm.snapshot.collectAsState()
    val existing = remember(snapshot.duas, duaId) {
        if (duaId > 0L) snapshot.duas.firstOrNull { it.id == duaId } else null
    }
    val isEdit = duaId > 0L

    var hydrated by remember(duaId) { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var arabic by remember { mutableStateOf("") }
    var translit by remember { mutableStateOf("") }
    var translation by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf("") }
    val selectedActivities = remember { mutableStateListOf<Long>() }
    val selectedTags = remember { mutableStateListOf<Long>() }
    val selectedSlots = remember { mutableStateListOf<TimeSlot>() }
    val attachedImages = remember { mutableStateListOf<String>() }
    val newlyPickedImages = remember { mutableStateListOf<String>() }

    var initialTitle by remember { mutableStateOf("") }
    var initialArabic by remember { mutableStateOf("") }
    var initialTranslit by remember { mutableStateOf("") }
    var initialTranslation by remember { mutableStateOf("") }
    var initialReference by remember { mutableStateOf("") }
    var initialActivities by remember { mutableStateOf(emptySet<Long>()) }
    var initialTags by remember { mutableStateOf(emptySet<Long>()) }
    var initialSlots by remember { mutableStateOf(emptySet<TimeSlot>()) }
    var initialImages by remember { mutableStateOf(emptyList<String>()) }

    LaunchedEffect(snapshot.isLoaded, existing) {
        if (!snapshot.isLoaded || hydrated) return@LaunchedEffect
        if (isEdit && existing != null) {
            title = existing.title
            arabic = existing.arabicText.orEmpty()
            translit = existing.transliteration.orEmpty()
            translation = existing.translation.orEmpty()
            reference = existing.reference.orEmpty()
            selectedActivities.clear(); selectedActivities.addAll(existing.activityIds)
            selectedTags.clear(); selectedTags.addAll(existing.tagIds)
            selectedSlots.clear(); selectedSlots.addAll(existing.timeSlots)
            attachedImages.clear(); attachedImages.addAll(existing.imagePaths)

            initialTitle = title
            initialArabic = arabic
            initialTranslit = translit
            initialTranslation = translation
            initialReference = reference
            initialActivities = existing.activityIds.toSet()
            initialTags = existing.tagIds.toSet()
            initialSlots = existing.timeSlots.toSet()
            initialImages = existing.imagePaths.toList()
            hydrated = true
        } else if (!isEdit) {
            if (prefillActivityId > 0L) {
                selectedActivities.add(prefillActivityId)
                initialActivities = setOf(prefillActivityId)
            }
            hydrated = true
        }
    }

    val isDirty = title != initialTitle ||
        arabic != initialArabic ||
        translit != initialTranslit ||
        translation != initialTranslation ||
        reference != initialReference ||
        selectedActivities.toSet() != initialActivities ||
        selectedTags.toSet() != initialTags ||
        selectedSlots.toSet() != initialSlots ||
        attachedImages.toList() != initialImages

    val canSave = title.isNotBlank() &&
        (arabic.isNotBlank() || translit.isNotBlank() || translation.isNotBlank() || attachedImages.isNotEmpty())

    var showNewTagField by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val hazeState = rememberHazeState()

    val pickImage = rememberImagePicker { bytes ->
        if (bytes != null) {
            scope.launch {
                val rel = vm.savePickedJpeg(bytes)
                attachedImages.add(rel)
                newlyPickedImages.add(rel)
            }
        }
    }

    fun handleClose() {
        if (isDirty) {
            showDiscardConfirm = true
        } else {
            scope.launch {
                vm.deleteUnsavedImages(newlyPickedImages.toList())
                onClose()
            }
        }
    }

    if (showDiscardConfirm) {
        ConfirmDialog(
            title = "Discard changes?",
            message = "Unsaved edits to this Dua will be lost.",
            confirmLabel = "Discard",
            isDestructive = true,
            onConfirm = {
                showDiscardConfirm = false
                scope.launch {
                    vm.deleteUnsavedImages(newlyPickedImages.toList())
                    onClose()
                }
            },
            onDismiss = { showDiscardConfirm = false },
        )
    }

    if (showDeleteConfirm && existing != null) {
        ConfirmDialog(
            title = "Delete Dua?",
            message = "\"${existing.title}\" and any attached reference photos will be permanently deleted.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    vm.deleteUnsavedImages(newlyPickedImages.toList())
                    vm.deleteDua(existing.id)
                    onDeleted()
                }
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    )

    val topTitle = if (isEdit) "Edit Dua" else "Add Custom Dua"
    val saveAction: @Composable () -> Unit = {
        AdaptiveButton(
            onClick = {
                if (!canSave || isSaving) return@AdaptiveButton
                isSaving = true
                scope.launch {
                    val savedId = vm.saveDua(
                        DuaDraft(
                            id = if (isEdit) duaId else 0L,
                            title = title,
                            arabicText = arabic,
                            transliteration = translit,
                            translation = translation,
                            reference = reference,
                            isPreloaded = existing?.isPreloaded ?: false,
                            isBookmarked = existing?.isBookmarked ?: false,
                            activityIds = selectedActivities.toList(),
                            tagIds = selectedTags.toList(),
                            timeSlots = selectedSlots.toList(),
                            imagePaths = attachedImages.toList(),
                        ),
                    )
                    isSaving = false
                    onSaved(savedId)
                }
            },
            enabled = canSave && !isSaving,
            contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
        ) {
            Text("Save Dua", style = MaterialTheme.typography.labelLarge)
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val formBody: @Composable (PaddingValues) -> Unit = { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .optionalHazeSource(hazeState)
                .verticalScroll(rememberScrollState())
                .padding(
                    top = if (isIosGlass) statusTop + 68.dp else innerPadding.calculateTopPadding() + Spacing.xl,
                    bottom = navBottom + Spacing.section * 2,
                    start = Spacing.pageMargin,
                    end = Spacing.pageMargin,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            // Title
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("Title", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("e.g., Rainy Day Commute Dua") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Arabic Text (RTL + Paste)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Arabic Text (Optional)", style = MaterialTheme.typography.labelLarge)
                    PasteButton(onClick = { readClipboardText()?.let { arabic = it } })
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    OutlinedTextField(
                        value = arabic,
                        onValueChange = { arabic = it },
                        placeholder = { Text("Paste Arabic script here...") },
                        textStyle = LocalArabicStyle.current.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(20f, androidx.compose.ui.unit.TextUnitType.Sp),
                            lineHeight = androidx.compose.ui.unit.TextUnit(34f, androidx.compose.ui.unit.TextUnitType.Sp),
                        ),
                        minLines = 3,
                        shape = MaterialTheme.shapes.large,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Transliteration
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("Transliteration", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = translit,
                    onValueChange = { translit = it },
                    placeholder = { Text("Pronunciation guide...") },
                    minLines = 2,
                    shape = MaterialTheme.shapes.large,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Translation (Paste)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Translation (Bangla / English)", style = MaterialTheme.typography.labelLarge)
                    PasteButton(onClick = { readClipboardText()?.let { translation = it } })
                }
                OutlinedTextField(
                    value = translation,
                    onValueChange = { translation = it },
                    placeholder = { Text("Paste meaning from notes or messages...") },
                    minLines = 3,
                    shape = MaterialTheme.shapes.large,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Reference / Notes
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("Reference & Notes (Optional)", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    placeholder = { Text("e.g., Sahih Muslim · Recite when boarding") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Link to Activities
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text("Link to Activities", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    snapshot.activities.forEach { act ->
                        val selected = act.id in selectedActivities
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (selected) selectedActivities.remove(act.id) else selectedActivities.add(act.id)
                            },
                            label = { Text(act.name, style = MaterialTheme.typography.labelMedium) },
                            shape = MaterialTheme.shapes.medium,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ),
                        )
                    }
                }
            }

            // Show on Home at (Time slots)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text("Show on Home at", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    TimeSlot.entries.forEach { slot ->
                        val selected = slot in selectedSlots
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (selected) selectedSlots.remove(slot) else selectedSlots.add(slot)
                            },
                            label = { Text(slot.label, style = MaterialTheme.typography.labelMedium) },
                            shape = MaterialTheme.shapes.medium,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ),
                        )
                    }
                }
            }

            // Tags & Categories
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text("Tags & Categories", style = MaterialTheme.typography.labelLarge)
                val selectedTagItems = snapshot.tags.filter { it.id in selectedTags }
                val unselectedTagItems = snapshot.tags.filter { it.id !in selectedTags }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    selectedTagItems.forEach { tag ->
                        InputChip(
                            selected = true,
                            onClick = { selectedTags.remove(tag.id) },
                            label = { Text(tag.name, style = MaterialTheme.typography.labelMedium) },
                            trailingIcon = {
                                Icon(
                                    imageVector = NoorIcons.Close,
                                    contentDescription = "Remove ${tag.name}",
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            shape = MaterialTheme.shapes.medium,
                            colors = InputChipDefaults.inputChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTrailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        )
                    }
                    unselectedTagItems.forEach { tag ->
                        FilterChip(
                            selected = false,
                            onClick = { selectedTags.add(tag.id) },
                            label = { Text(tag.name, style = MaterialTheme.typography.labelMedium) },
                            shape = MaterialTheme.shapes.medium,
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clickable { showNewTagField = !showNewTagField },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            Icon(
                                imageVector = NoorIcons.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text("New tag", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (showNewTagField) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        OutlinedTextField(
                            value = newTagName,
                            onValueChange = { newTagName = it },
                            placeholder = { Text("Enter tag name...") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.large,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f),
                        )
                        AdaptiveButton(
                            onClick = {
                                val clean = newTagName.trim()
                                if (clean.isNotEmpty()) {
                                    scope.launch {
                                        val tagId = vm.createTag(clean)
                                        if (tagId !in selectedTags) selectedTags.add(tagId)
                                        newTagName = ""
                                        showNewTagField = false
                                    }
                                }
                            },
                            enabled = newTagName.isNotBlank(),
                        ) {
                            Text("Add")
                        }
                    }
                }
            }

            // Attachment (Optional)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("Attachment (Optional)", style = MaterialTheme.typography.labelLarge)
                val outlineColor = MaterialTheme.colorScheme.outline
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .drawBehind {
                            drawRoundRect(
                                color = outlineColor,
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                                ),
                                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                            )
                        }
                        .clickable { pickImage() }
                        .padding(Spacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = NoorIcons.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Text(
                            text = "Attach screenshot or book photo",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Copied safely to app-private offline storage",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (attachedImages.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        modifier = Modifier.padding(top = Spacing.sm),
                    ) {
                        attachedImages.forEach { path ->
                            Box(modifier = Modifier.size(96.dp)) {
                                LocalImage(
                                    relativePath = path,
                                    contentDescription = "Attachment thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(MaterialTheme.shapes.large),
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(24.dp)
                                        .clickable { attachedImages.remove(path) },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = NoorIcons.Close,
                                            contentDescription = "Remove attachment",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Delete custom Dua in edit mode
            if (isEdit && existing != null && !existing.isPreloaded) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = NoorIcons.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = "Delete Dua",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        if (isIosGlass) {
            Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                formBody(PaddingValues(0.dp))
                AdaptiveTopBar(
                    title = topTitle,
                    onBack = ::handleClose,
                    backIcon = NoorIcons.Close,
                    actions = { saveAction() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        } else {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.surface,
                topBar = {
                    AdaptiveTopBar(
                        title = topTitle,
                        onBack = ::handleClose,
                        backIcon = NoorIcons.Close,
                        actions = {
                            Box(modifier = Modifier.padding(end = Spacing.sm)) {
                                saveAction()
                            }
                        },
                    )
                },
            ) { innerPadding ->
                formBody(innerPadding)
            }
        }
    }
}
