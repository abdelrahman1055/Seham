package com.sihamalislam.quran.features.tasbeeh.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.design.theme.SihamPalette
import com.sihamalislam.quran.features.tasbeeh.domain.model.DefaultTasbeehPresets
import com.sihamalislam.quran.features.tasbeeh.domain.model.TasbeehPreset
import com.sihamalislam.quran.features.tasbeeh.domain.model.VibrationFeedbackMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbeehScreen(
    viewModel: TasbeehViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var showPresetSheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val progress = if (state.targetCycleCount > 0) {
        state.currentCycleCount.toFloat() / state.targetCycleCount.toFloat()
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 150),
        label = "tasbeeh_progress"
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("tasbeeh_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.tasbeehTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tasbeeh_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backContentDesc
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tasbeeh_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.tasbeehResetDesc,
                            tint = extended.goldAccent
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Selected Dhikr Selector Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showPresetSheet = true }
                    .testTag("tasbeeh_preset_selector"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, extended.ornamentBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.selectedPreset.arabicText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = SihamPalette.PrimaryEmerald
                        )
                        if (state.selectedPreset.fadl.isNotBlank()) {
                            Text(
                                text = state.selectedPreset.fadl,
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.goldAccent,
                                maxLines = 1
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = strings.tasbeehChangeDhikrDesc,
                        tint = extended.goldAccent
                    )
                }
            }

            // Target Selector & Vibration Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Target Cycle Chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(33, 100, 1000).forEach { target ->
                        FilterChip(
                            selected = state.targetCycleCount == target,
                            onClick = { viewModel.onSetTarget(target) },
                            label = { Text("$target") },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SihamPalette.PrimaryEmerald.copy(alpha = 0.2f),
                                selectedLabelColor = SihamPalette.PrimaryEmerald
                            )
                        )
                    }
                }

                // Vibration Mode Toggle Chip
                FilterChip(
                    selected = state.vibrationMode != VibrationFeedbackMode.OFF,
                    onClick = {
                        val nextMode = when (state.vibrationMode) {
                            VibrationFeedbackMode.ON_EACH_TAP -> VibrationFeedbackMode.ON_CYCLE_ONLY
                            VibrationFeedbackMode.ON_CYCLE_ONLY -> VibrationFeedbackMode.OFF
                            VibrationFeedbackMode.OFF -> VibrationFeedbackMode.ON_EACH_TAP
                        }
                        viewModel.onSetVibrationMode(nextMode)
                    },
                    label = { Text(strings.vibrationModeLabel(state.vibrationMode)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = RoundedCornerShape(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Giant Tactile Counter Button with Circular Progress
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .clip(CircleShape)
                    .clickable { viewModel.onIncrement(context) }
                    .testTag("tasbeeh_count_button"),
                contentAlignment = Alignment.Center
            ) {
                // Canvas Circular Progress Track & Fill
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2f
                    val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)

                    // Background Track
                    drawCircle(
                        color = Color.LightGray.copy(alpha = 0.3f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokeWidth)
                    )

                    // Foreground Animated Sweep
                    drawArc(
                        color = extended.goldAccent,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                // Inner Display Content
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${state.currentCycleCount}",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 60.sp),
                        fontWeight = FontWeight.Bold,
                        color = SihamPalette.PrimaryEmerald
                    )
                    Text(
                        text = "/ ${state.targetCycleCount}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.tasbeehTapHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.goldAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Lifetime Stats & Completed Cycles Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.tasbeehCompletedCyclesLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${state.completedCycles}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = SihamPalette.PrimaryEmerald
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(40.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.tasbeehTotalLifetimeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${state.totalLifetimeCount}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = extended.goldAccent
                        )
                    }
                }
            }
        }
    }

    // Modal Sheet to Select Dhikr Preset
    if (showPresetSheet) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showPresetSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.tasbeehChoosePresetTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                DefaultTasbeehPresets.presets.forEach { preset ->
                    val isSelected = preset.id == state.selectedPreset.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) SihamPalette.PrimaryEmerald.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable {
                                viewModel.onSelectPreset(preset)
                                showPresetSheet = false
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.arabicText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (preset.fadl.isNotBlank()) {
                                Text(
                                    text = preset.fadl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = SihamPalette.PrimaryEmerald
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Reset Confirmation Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(strings.tasbeehResetDialogTitle, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(strings.tasbeehResetDialogBody)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onResetCurrent()
                        showResetDialog = false
                    }
                ) {
                    Text(strings.tasbeehResetCurrentBtn)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.onResetAll()
                        showResetDialog = false
                    }
                ) {
                    Text(strings.tasbeehResetAllBtn, color = SihamPalette.ErrorLight)
                }
            }
        )
    }
}
