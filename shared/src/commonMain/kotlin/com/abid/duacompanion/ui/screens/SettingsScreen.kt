package com.abid.duacompanion.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abid.duacompanion.backup.BackupManager
import com.abid.duacompanion.data.DuaRepository
import com.abid.duacompanion.di.AppContainer
import com.abid.duacompanion.domain.TimeSlot
import com.abid.duacompanion.domain.formatFileSize
import com.abid.duacompanion.domain.formatTime
import com.abid.duacompanion.domain.validateSlotOrder
import com.abid.duacompanion.platform.isIosGlass
import com.abid.duacompanion.platform.rememberZipExporter
import com.abid.duacompanion.platform.rememberZipImporter
import com.abid.duacompanion.storage.ImageStore
import com.abid.duacompanion.ui.adaptive.AdaptiveButton
import com.abid.duacompanion.ui.adaptive.AdaptiveLoading
import com.abid.duacompanion.ui.adaptive.AdaptiveTonalButton
import com.abid.duacompanion.ui.adaptive.AdaptiveTopBar
import com.abid.duacompanion.ui.adaptive.LocalHazeState
import com.abid.duacompanion.ui.adaptive.optionalHazeSource
import com.abid.duacompanion.ui.components.ArabicText
import com.abid.duacompanion.ui.components.ConfirmDialog
import com.abid.duacompanion.ui.icons.NoorIcons
import com.abid.duacompanion.ui.theme.LocalArabicStyle
import com.abid.duacompanion.ui.theme.Spacing
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Clock

class SettingsViewModel(
    private val repository: DuaRepository,
    private val backupManager: BackupManager,
    private val imageStore: ImageStore,
) : ViewModel() {
    val snapshot = repository.snapshot

    suspend fun saveFontSizes(arabic: Float, translation: Float) {
        repository.updateFontSizes(arabic, translation)
    }

    suspend fun saveSlotTime(slot: TimeSlot, minutes: Int) {
        repository.updateSlotStart(slot, minutes)
    }

    suspend fun exportZip(): ByteArray = withContext(Dispatchers.Default) {
        backupManager.exportZip()
    }

    suspend fun importZip(bytes: ByteArray): Result<Int> = withContext(Dispatchers.Default) {
        backupManager.importZip(bytes)
    }

    suspend fun storageUsage(): Pair<Long, Int> = withContext(Dispatchers.IO) {
        imageStore.usage()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
) {
    val vm: SettingsViewModel = viewModel {
        SettingsViewModel(AppContainer.repository, AppContainer.backupManager, AppContainer.imageStore)
    }
    val snapshot by vm.snapshot.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = rememberHazeState()
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val showCompactIosTitle by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 70 }
    }

    var arabicSlider by remember { mutableFloatStateOf(snapshot.settings.arabicFontSize) }
    var translationSlider by remember { mutableFloatStateOf(snapshot.settings.translationFontSize) }
    LaunchedEffect(snapshot.settings) {
        arabicSlider = snapshot.settings.arabicFontSize
        translationSlider = snapshot.settings.translationFontSize
    }

    var storageStats by remember { mutableStateOf(0L to 0) }
    LaunchedEffect(snapshot.duas, snapshot.activities) {
        storageStats = vm.storageUsage()
    }

    var editingSlot by remember { mutableStateOf<TimeSlot?>(null) }
    var pendingImportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    val exportZipLauncher = rememberZipExporter { ok ->
        scope.launch {
            snackbarHostState.showSnackbar(
                if (ok) "Backup ZIP exported successfully" else "Export cancelled",
            )
        }
    }

    val importZipLauncher = rememberZipImporter { bytes ->
        if (bytes != null) {
            pendingImportBytes = bytes
        }
    }

    if (editingSlot != null) {
        val slot = editingSlot!!
        val currentMins = snapshot.settings.slotStarts[slot] ?: slot.defaultMinutes
        val pickerState = rememberTimePickerState(
            initialHour = currentMins / 60,
            initialMinute = currentMins % 60,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { editingSlot = null },
            title = { Text("${slot.label} Window Start", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = pickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val nextMins = pickerState.hour * 60 + pickerState.minute
                        val proposed = snapshot.settings.slotStarts + (slot to nextMins)
                        if (validateSlotOrder(proposed)) {
                            scope.launch { vm.saveSlotTime(slot, nextMins) }
                            editingSlot = null
                        } else {
                            editingSlot = null
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "Prayer times must stay in order: Fajr < Dhuhr < Asr < Maghrib < Isha",
                                )
                            }
                        }
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSlot = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (pendingImportBytes != null) {
        ConfirmDialog(
            title = "Restore from Backup?",
            message = "Importing a ZIP backup replaces all current Duas, activities, tags, settings, and offline images. This cannot be undone.",
            confirmLabel = "Replace & Restore",
            isDestructive = true,
            onConfirm = {
                val bytes = pendingImportBytes!!
                pendingImportBytes = null
                isBusy = true
                scope.launch {
                    val res = vm.importZip(bytes)
                    storageStats = vm.storageUsage()
                    isBusy = false
                    res.fold(
                        onSuccess = { count ->
                            snackbarHostState.showSnackbar("Restored $count Duas from backup")
                        },
                        onFailure = { err ->
                            snackbarHostState.showSnackbar("Import failed: ${err.message ?: "Invalid archive"}")
                        },
                    )
                }
            },
            onDismiss = { pendingImportBytes = null },
        )
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomPadding = if (isIosGlass) navBottom + 24.dp else Spacing.section * 2

    val content: @Composable (PaddingValues) -> Unit = { innerPadding ->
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
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            if (isIosGlass) {
                item(key = "ios_header") {
                    Column {
                        Text(
                            text = "Offline-first · V1",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Settings & Backup",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Reading Typography
            item(key = "typography_card") {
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
                        Text(
                            text = "Reading Typography",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Arabic Script Size", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "${arabicSlider.roundToInt()} px",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = arabicSlider,
                                onValueChange = { arabicSlider = it },
                                onValueChangeFinished = {
                                    scope.launch { vm.saveFontSizes(arabicSlider, translationSlider) }
                                },
                                valueRange = 18f..40f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                            ArabicText(
                                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                style = LocalArabicStyle.current.copy(
                                    fontSize = arabicSlider.sp,
                                    lineHeight = (arabicSlider * 1.65f).sp,
                                    fontWeight = FontWeight.Medium,
                                    textDirection = TextDirection.Rtl,
                                ),
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Bangla / English Size", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "${translationSlider.roundToInt()} px",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = translationSlider,
                                onValueChange = { translationSlider = it },
                                onValueChangeFinished = {
                                    scope.launch { vm.saveFontSizes(arabicSlider, translationSlider) }
                                },
                                valueRange = 12f..24f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                            Text(
                                text = "In the name of Allah, the Most Gracious, the Most Merciful.",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = translationSlider.sp,
                                    lineHeight = (translationSlider * 1.5f).sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 5 Prayer Time Windows
            item(key = "prayer_windows_card") {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Text(
                                text = "Prayer Time Windows",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Controls when the Home Hero Card switches context.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Column {
                            TimeSlot.entries.forEachIndexed { idx, slot ->
                                val mins = snapshot.settings.slotStarts[slot] ?: slot.defaultMinutes
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { editingSlot = slot }
                                        .padding(vertical = Spacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = slot.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ) {
                                        Text(
                                            text = formatTime(mins),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp),
                                        )
                                    }
                                }
                                if (idx < TimeSlot.entries.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                                }
                            }
                        }
                    }
                }
            }

            // Offline Backup Card
            item(key = "offline_backup_card") {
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
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = Spacing.md),
                                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                Text(
                                    text = "Offline Backup",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Bundles SQLite data & app-private images into one ZIP file.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = NoorIcons.FolderZip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }

                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Private Image Storage",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val (bytes, count) = storageStats
                                Text(
                                    text = "${formatFileSize(bytes)} · $count ${if (count == 1) "file" else "files"}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) {
                            AdaptiveButton(
                                onClick = {
                                    if (isBusy) return@AdaptiveButton
                                    isBusy = true
                                    scope.launch {
                                        val bytes = vm.exportZip()
                                        isBusy = false
                                        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
                                        val stamp = buildString {
                                            append(now.year)
                                            append((now.monthNumber).toString().padStart(2, '0'))
                                            append(now.dayOfMonth.toString().padStart(2, '0'))
                                            append("-")
                                            append(now.hour.toString().padStart(2, '0'))
                                            append(now.minute.toString().padStart(2, '0'))
                                        }
                                        exportZipLauncher("dua-companion-backup-$stamp.zip", bytes)
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(NoorIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(Spacing.xs))
                                Text("Export ZIP", style = MaterialTheme.typography.labelLarge)
                            }

                            AdaptiveTonalButton(
                                onClick = {
                                    if (!isBusy) importZipLauncher()
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = NoorIcons.Upload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text("Import ZIP", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Box(modifier = modifier.fillMaxSize()) {
            if (isIosGlass) {
                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                    content(PaddingValues(0.dp))
                    AdaptiveTopBar(
                        title = "Settings & Backup",
                        showCompactTitleOnIos = showCompactIosTitle,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navBottom + 76.dp),
                    )
                }
            } else {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    containerColor = MaterialTheme.colorScheme.surface,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        AdaptiveTopBar(
                            title = "Settings & Backup",
                            subtitle = "Offline-first · V1",
                            large = true,
                            scrollBehavior = scrollBehavior,
                        )
                    },
                ) { innerPadding ->
                    content(innerPadding)
                }
            }

            if (isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center,
                ) {
                    AdaptiveLoading(contained = true)
                }
            }
        }
    }
}
