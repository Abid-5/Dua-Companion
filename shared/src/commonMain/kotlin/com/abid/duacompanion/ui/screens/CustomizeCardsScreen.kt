package com.abid.duacompanion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abid.duacompanion.data.DuaRepository
import com.abid.duacompanion.di.AppContainer
import com.abid.duacompanion.domain.ActivityItem
import com.abid.duacompanion.domain.TagItem
import com.abid.duacompanion.domain.TimeSlot
import com.abid.duacompanion.platform.isIosGlass
import com.abid.duacompanion.platform.rememberImagePicker
import com.abid.duacompanion.storage.ImageStore
import com.abid.duacompanion.ui.adaptive.AdaptiveButton
import com.abid.duacompanion.ui.adaptive.AdaptiveSegmented
import com.abid.duacompanion.ui.adaptive.AdaptiveTonalButton
import com.abid.duacompanion.ui.adaptive.AdaptiveTopBar
import com.abid.duacompanion.ui.adaptive.LocalHazeState
import com.abid.duacompanion.ui.adaptive.optionalHazeSource
import com.abid.duacompanion.ui.adaptive.slotBadgeShape
import com.abid.duacompanion.ui.components.LocalImage
import com.abid.duacompanion.ui.components.SectionHeader
import com.abid.duacompanion.ui.components.icon
import com.abid.duacompanion.ui.icons.NoorIcons
import com.abid.duacompanion.ui.theme.Spacing
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CustomizeViewModel(
    private val repository: DuaRepository,
    private val imageStore: ImageStore,
) : ViewModel() {
    val snapshot = repository.snapshot

    fun setSelected(activityId: Long, selected: Boolean) {
        viewModelScope.launch { repository.setActivitySelected(activityId, selected) }
    }

    fun reorder(ids: List<Long>) {
        viewModelScope.launch { repository.reorderActivities(ids) }
    }

    suspend fun saveActivity(
        id: Long,
        name: String,
        description: String?,
        timeSlot: TimeSlot?,
        cardImagePath: String?,
    ): Long = repository.saveActivity(
        id = id,
        name = name,
        description = description,
        timeSlot = timeSlot,
        cardImagePath = cardImagePath,
    )

    suspend fun deleteActivity(id: Long) = repository.deleteActivity(id)

    suspend fun renameTag(tagId: Long, newName: String): Boolean = repository.renameTag(tagId, newName)

    suspend fun mergeTag(srcId: Long, dstId: Long) = repository.mergeTag(srcId, dstId)

    suspend fun deleteTag(tagId: Long) = repository.deleteTag(tagId)

    suspend fun savePickedJpeg(bytes: ByteArray): String = withContext(Dispatchers.IO) {
        imageStore.saveJpeg(bytes)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomizeCardsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm: CustomizeViewModel = viewModel {
        CustomizeViewModel(AppContainer.repository, AppContainer.imageStore)
    }
    val snapshot by vm.snapshot.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = rememberHazeState()

    val localActivities = remember { mutableStateListOf<ActivityItem>() }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    var rowHeightPx by remember { mutableFloatStateOf(160f) }

    LaunchedEffect(snapshot.activities, draggingId) {
        if (draggingId == null) {
            localActivities.clear()
            localActivities.addAll(snapshot.activities)
        }
    }

    // Activity form state
    var editingActivityId by remember { mutableStateOf(0L) }
    var editingIsDefault by remember { mutableStateOf(false) }
    var activityName by remember { mutableStateOf("") }
    var activityDescription by remember { mutableStateOf("") }
    var selectedSlotIndex by remember { mutableIntStateOf(0) } // 0 = None, 1..5 = TimeSlot
    var pickedCoverPath by remember { mutableStateOf<String?>(null) }

    fun resetForm() {
        editingActivityId = 0L
        editingIsDefault = false
        activityName = ""
        activityDescription = ""
        selectedSlotIndex = 0
        pickedCoverPath = null
    }

    fun loadForEdit(act: ActivityItem) {
        editingActivityId = act.id
        editingIsDefault = act.isDefault
        activityName = act.name
        activityDescription = act.description.orEmpty()
        selectedSlotIndex = act.timeSlot?.let { TimeSlot.entries.indexOf(it) + 1 } ?: 0
        pickedCoverPath = act.cardImagePath
    }

    val pickCover = rememberImagePicker { bytes ->
        if (bytes != null) {
            scope.launch {
                pickedCoverPath = vm.savePickedJpeg(bytes)
            }
        }
    }

    // Tag edit dialog state
    var editingTag by remember { mutableStateOf<TagItem?>(null) }
    var tagRenameInput by remember { mutableStateOf("") }
    var mergeTarget by remember { mutableStateOf<TagItem?>(null) }
    var showMergeMenu by remember { mutableStateOf(false) }

    if (editingTag != null) {
        val tag = editingTag!!
        val otherTags = snapshot.tags.filter { it.id != tag.id }
        AlertDialog(
            onDismissRequest = { editingTag = null },
            title = { Text("Manage Tag", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    OutlinedTextField(
                        value = tagRenameInput,
                        onValueChange = { tagRenameInput = it },
                        label = { Text("Tag name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (otherTags.isNotEmpty()) {
                        Box {
                            OutlinedButton(
                                onClick = { showMergeMenu = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(NoorIcons.Merge, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(Spacing.sm))
                                Text(
                                    text = mergeTarget?.let { "Merge into: ${it.name}" } ?: "Merge into another tag…",
                                )
                            }
                            DropdownMenu(
                                expanded = showMergeMenu,
                                onDismissRequest = { showMergeMenu = false },
                            ) {
                                otherTags.forEach { candidate ->
                                    DropdownMenuItem(
                                        text = { Text("${candidate.name} (${candidate.duaCount})") },
                                        onClick = {
                                            mergeTarget = candidate
                                            showMergeMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (mergeTarget != null) {
                        AdaptiveTonalButton(
                            onClick = {
                                val target = mergeTarget!!
                                scope.launch {
                                    vm.mergeTag(tag.id, target.id)
                                    editingTag = null
                                    snackbarHostState.showSnackbar("Merged \"${tag.name}\" into \"${target.name}\"")
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(NoorIcons.Merge, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Confirm Merge into ${mergeTarget!!.name}")
                        }
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                vm.deleteTag(tag.id)
                                editingTag = null
                                snackbarHostState.showSnackbar("Deleted tag \"${tag.name}\"")
                            }
                        },
                    ) {
                        Text("Delete Tag", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = tagRenameInput.trim()
                        if (clean.isNotEmpty()) {
                            scope.launch {
                                val ok = vm.renameTag(tag.id, clean)
                                if (ok) {
                                    editingTag = null
                                } else {
                                    snackbarHostState.showSnackbar("A tag named \"$clean\" already exists")
                                }
                            }
                        }
                    },
                ) {
                    Text("Save Name")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTag = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    val slotOptions = remember { listOf("None") + TimeSlot.entries.map { it.label } }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val doneAction: @Composable () -> Unit = {
        AdaptiveButton(
            onClick = onBack,
            contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
        ) {
            Text("Done", style = MaterialTheme.typography.labelLarge)
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    )

    val body: @Composable (PaddingValues) -> Unit = { innerPadding ->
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
            // Reorder & Toggle Activity Cards
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                SectionHeader(title = "Home Activity Cards", trailing = "Drag to reorder")
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        localActivities.forEachIndexed { index, activity ->
                            val isDragging = draggingId == activity.id
                            val thumbShape = if (isIosGlass) {
                                RoundedCornerShape(10.dp)
                            } else {
                                slotBadgeShape(activity.timeSlot)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 2f else 0f)
                                    .graphicsLayer {
                                        if (isDragging) {
                                            translationY = dragDeltaY
                                            scaleX = 1.02f
                                            scaleY = 1.02f
                                        }
                                    }
                                    .background(
                                        if (editingActivityId == activity.id) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLowest
                                        },
                                    )
                                    .onSizeChanged {
                                        if (it.height > 0) rowHeightPx = it.height.toFloat()
                                    }
                                    .clickable { loadForEdit(activity) }
                                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .pointerInput(activity.id) {
                                            detectDragGestures(
                                                onDragStart = {
                                                    draggingId = activity.id
                                                    dragDeltaY = 0f
                                                },
                                                onDragEnd = {
                                                    draggingId = null
                                                    dragDeltaY = 0f
                                                    vm.reorder(localActivities.map { it.id })
                                                },
                                                onDragCancel = {
                                                    draggingId = null
                                                    dragDeltaY = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragDeltaY += dragAmount.y
                                                    val curIdx = localActivities.indexOfFirst { it.id == activity.id }
                                                    if (curIdx >= 0) {
                                                        val threshold = rowHeightPx * 0.5f
                                                        if (dragDeltaY > threshold && curIdx < localActivities.lastIndex) {
                                                            val item = localActivities.removeAt(curIdx)
                                                            localActivities.add(curIdx + 1, item)
                                                            dragDeltaY -= rowHeightPx
                                                        } else if (dragDeltaY < -threshold && curIdx > 0) {
                                                            val item = localActivities.removeAt(curIdx)
                                                            localActivities.add(curIdx - 1, item)
                                                            dragDeltaY += rowHeightPx
                                                        }
                                                    }
                                                },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = NoorIcons.DragIndicator,
                                        contentDescription = "Drag to reorder ${activity.name}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                LocalImage(
                                    relativePath = activity.cardImagePath,
                                    defaultCoverKey = activity.defaultCoverKey,
                                    fallbackIcon = activity.icon(),
                                    fallbackIconSize = 20.dp,
                                    contentDescription = activity.name,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(thumbShape),
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activity.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    val sub = buildString {
                                        append(if (activity.isDefault) "Default" else "Custom")
                                        append(" · ")
                                        if (activity.timeSlot != null) {
                                            append("${activity.timeSlot.label} slot")
                                        } else {
                                            append("${activity.duaCount} ${if (activity.duaCount == 1) "Dua" else "Duas"}")
                                        }
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                Switch(
                                    checked = activity.isSelected,
                                    onCheckedChange = { vm.setSelected(activity.id, it) },
                                )
                            }
                            if (index < localActivities.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                            }
                        }
                    }
                }
            }

            // Create / Edit Custom Activity Form
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (editingActivityId > 0L) "Edit Activity" else "Create Custom Activity",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (editingActivityId > 0L) {
                            TextButton(onClick = ::resetForm) {
                                Text("New")
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text(
                            text = "Activity Name",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = activityName,
                            onValueChange = { activityName = it },
                            placeholder = { Text("e.g., Rain & Thunder, Exam Prep") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.large,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text(
                            text = "Subtitle (Optional)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = activityDescription,
                            onValueChange = { activityDescription = it },
                            placeholder = { Text("e.g., Storms & rainy commutes") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.large,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text(
                            text = "Prayer Time Slot (Optional)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AdaptiveSegmented(
                            options = slotOptions,
                            selectedIndex = selectedSlotIndex,
                            onSelect = { selectedSlotIndex = it },
                        )
                    }

                    if (pickedCoverPath != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) {
                            LocalImage(
                                relativePath = pickedCoverPath,
                                contentDescription = "Selected cover preview",
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(MaterialTheme.shapes.medium),
                            )
                            TextButton(onClick = { pickedCoverPath = null }) {
                                Text("Remove custom cover")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AdaptiveTonalButton(onClick = { pickCover() }) {
                            Icon(
                                imageVector = NoorIcons.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text("Pick cover photo", style = MaterialTheme.typography.labelMedium)
                        }

                        AdaptiveButton(
                            onClick = {
                                val clean = activityName.trim()
                                if (clean.isEmpty()) return@AdaptiveButton
                                val slot = if (selectedSlotIndex > 0) TimeSlot.entries[selectedSlotIndex - 1] else null
                                val wasEdit = editingActivityId > 0L
                                scope.launch {
                                    vm.saveActivity(
                                        id = editingActivityId,
                                        name = clean,
                                        description = activityDescription,
                                        timeSlot = slot,
                                        cardImagePath = pickedCoverPath,
                                    )
                                    resetForm()
                                    snackbarHostState.showSnackbar(
                                        if (wasEdit) "Activity updated" else "Custom activity added",
                                    )
                                }
                            },
                            enabled = activityName.isNotBlank(),
                        ) {
                            Icon(
                                imageVector = if (editingActivityId > 0L) NoorIcons.Check else NoorIcons.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(Spacing.xs))
                            Text(
                                text = if (editingActivityId > 0L) "Save Activity" else "Add Activity",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    if (editingActivityId > 0L && !editingIsDefault) {
                        OutlinedButton(
                            onClick = {
                                val targetId = editingActivityId
                                scope.launch {
                                    vm.deleteActivity(targetId)
                                    resetForm()
                                    snackbarHostState.showSnackbar("Activity deleted")
                                }
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(NoorIcons.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(Spacing.sm))
                            Text("Delete Custom Activity", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Custom Tags Manager
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                SectionHeader(title = "Custom Tags", trailing = "Tap to rename or merge")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    snapshot.tags.forEach { tag ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    editingTag = tag
                                    tagRenameInput = tag.name
                                    mergeTarget = null
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                Text(
                                    text = "${tag.name} (${tag.duaCount})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Icon(
                                    imageVector = NoorIcons.Edit,
                                    contentDescription = "Edit ${tag.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        if (isIosGlass) {
            Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                body(PaddingValues(0.dp))
                AdaptiveTopBar(
                    title = "Customize Cards",
                    onBack = onBack,
                    actions = { doneAction() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navBottom + Spacing.md),
                )
            }
        } else {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.surface,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    AdaptiveTopBar(
                        title = "Customize Cards",
                        onBack = onBack,
                        actions = {
                            Box(modifier = Modifier.padding(end = Spacing.sm)) {
                                doneAction()
                            }
                        },
                    )
                },
            ) { innerPadding ->
                body(innerPadding)
            }
        }
    }
}
