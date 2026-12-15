package com.puremusic.player.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import com.puremusic.player.ui.theme.LocalLayoutDensity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.puremusic.player.ui.theme.resolveLyricFontFamily
import com.puremusic.player.ui.theme.resolveAppFontFamily
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puremusic.player.data.model.AppAccentColor
import com.puremusic.player.data.model.AppFontStyle
import com.puremusic.player.data.model.KaraokeLyricMode
import com.puremusic.player.data.model.TranslationSettings
import com.puremusic.player.data.model.AppFontWeight
import com.puremusic.player.data.model.BackgroundStyle
import com.puremusic.player.data.model.LayoutDensity
import com.puremusic.player.data.model.LayoutMode
import com.puremusic.player.data.model.LiquidGlassLevel
import com.puremusic.player.data.model.LyricFontStyle
import com.puremusic.player.data.model.MinDurationFilter
import com.puremusic.player.data.model.MiniPlayerStyle
import com.puremusic.player.data.model.MusicFolder
import com.puremusic.player.data.model.ScanStatus
import com.puremusic.player.ui.components.liquidGlass
import com.puremusic.player.ui.theme.LocalModularTheme
import kotlin.math.roundToInt

private enum class SettingsPage(val title: String) {
    HUB("设置"),
    APPEARANCE("外观与纸色"),
    TYPOGRAPHY("排印与布局"),
    AUDIO("播放与音效"),
    LIBRARY("曲库与备份"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    songCount: Int,
    albumCount: Int,
    allFolders: List<MusicFolder>,
    excludedFolders: Set<String>,
    customScanFolders: Set<String> = emptySet(),
    onAddCustomScanFolder: (String) -> Unit = {},
    onRemoveCustomScanFolder: (String) -> Unit = {},
    minDurationFilter: MinDurationFilter,
    scanStatus: ScanStatus,
    layoutMode: LayoutMode,
    layoutDensity: LayoutDensity,
    fontScale: Float,
    fontWeight: AppFontWeight,
    fontWeightValue: Int = fontWeight.weightValue,
    fontSlantDegrees: Float,
    playbackSpeed: Float,
    fadeInSeconds: Int,
    volumeNormalizationEnabled: Boolean = false,
    gaplessEnabled: Boolean = true,
    replayGainEnabled: Boolean = true,
    perDeviceEqEnabled: Boolean = true,
    cueSupportEnabled: Boolean = true,
    hapticEnabled: Boolean = true,
    carModeEnabled: Boolean = false,
    keepScreenOn: Boolean,
    liquidGlassEnabled: Boolean,
    floatingControlsEnabled: Boolean,
    liquidGlassLevel: LiquidGlassLevel,
    miniPlayerStyle: MiniPlayerStyle,
    miniPlayerHeightDp: Int,
    accentColor: AppAccentColor,
    fontStyle: AppFontStyle,
    lyricFontStyle: LyricFontStyle,
    backgroundStyle: BackgroundStyle,
    isTabletLayout: Boolean,
    bottomContentPadding: PaddingValues,
    onBackToLibrary: () -> Unit,
    onSelectLayoutMode: (LayoutMode) -> Unit,
    onSelectLayoutDensity: (LayoutDensity) -> Unit,
    onChangeFontScale: (Float) -> Unit,
    onSelectFontWeight: (AppFontWeight) -> Unit,
    onChangeFontWeightValue: (Int) -> Unit = {},
    onChangeFontSlantDegrees: (Float) -> Unit,
    karaokeLyricMode: KaraokeLyricMode = KaraokeLyricMode.SMART,
    onSelectKaraokeLyricMode: (KaraokeLyricMode) -> Unit = {},
    translationSettings: TranslationSettings = TranslationSettings(),
    onUpdateTranslationSettings: (TranslationSettings) -> Unit = {},
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectFadeInSeconds: (Int) -> Unit,
    onToggleVolumeNormalization: (Boolean) -> Unit = {},
    onToggleGapless: (Boolean) -> Unit = {},
    onToggleReplayGain: (Boolean) -> Unit = {},
    onTogglePerDeviceEq: (Boolean) -> Unit = {},
    onToggleCueSupport: (Boolean) -> Unit = {},
    onExportM3u8: () -> Unit = {},
    onImportM3u8: () -> Unit = {},
    onExportBackupJson: () -> Unit = {},
    onImportBackupJson: () -> Unit = {},
    onToggleHaptic: (Boolean) -> Unit = {},
    onToggleCarMode: (Boolean) -> Unit = {},
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onToggleFloatingControls: (Boolean) -> Unit,
    onSelectLiquidGlassLevel: (LiquidGlassLevel) -> Unit,
    onSelectMiniPlayerStyle: (MiniPlayerStyle) -> Unit,
    onChangeMiniPlayerHeightDp: (Int) -> Unit,
    onSelectAccentColor: (AppAccentColor) -> Unit,
    onSelectFontStyle: (AppFontStyle) -> Unit,
    onSelectLyricFontStyle: (LyricFontStyle) -> Unit,
    onSelectBackgroundStyle: (BackgroundStyle) -> Unit,
    onResetAppearance: () -> Unit,
    onRescanLibrary: () -> Unit,
    onToggleFolderExcluded: (String) -> Unit,
    onSelectMinDurationFilter: (MinDurationFilter) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    customFontName: String? = null,
    onImportCustomFont: () -> Unit = {},
    onClearCustomFont: () -> Unit = {},
) {
    BackHandler(onBack = onBackToLibrary)

    var showAppFontDialog by remember { mutableStateOf(false) }
    var showLyricFontDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showFolderManagerDialog by remember { mutableStateOf(false) }
    var activeAdvTab by remember { mutableIntStateOf(0) }
    var showCustomApiDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    // Keep legacy backup callbacks referenced without duplicating UI rows
    @Suppress("UNUSED_EXPRESSION")
    onExportBackup
    @Suppress("UNUSED_EXPRESSION")
    onImportBackup

    val settingsContext = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val modularSpec = LocalModularTheme.current
    val canvasBg = when {
        modularSpec != null -> modularSpec.chassis
        else -> MaterialTheme.colorScheme.background
    }
    val headerBg = canvasBg
    val cardBg = when {
        modularSpec != null -> modularSpec.deck
        else -> MaterialTheme.colorScheme.surface
    }
    val outlineColor = MaterialTheme.colorScheme.outline
    val cardRadius = 14.dp
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
        checkedTrackColor = MaterialTheme.colorScheme.primary,
        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
        uncheckedBorderColor = outlineColor,
    )
    var showAdvancedTypography by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = canvasBg,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .statusBarsPadding(),
        ) {
            // Clean minimalist pinned header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isTabletLayout) {
                    IconButton(onClick = onBackToLibrary) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回曲库")
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = "设置",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            val showHeaderDivider by remember {
                derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
            }
            if (showHeaderDivider) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = outlineColor.copy(alpha = 0.55f),
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 96.dp + bottomContentPadding.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(layoutDensity.sectionGapDp.dp),
            ) {
                item(key = "sec_appearance") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionHeader("外观")
            BookSettingsCard(
                cardBg = cardBg,
                outlineColor = outlineColor,
                radius = cardRadius,
                liquidGlassEnabled = liquidGlassEnabled,
            ) {
                val isModularSkin = backgroundStyle == BackgroundStyle.MODULAR_SYSTEM ||
                    backgroundStyle == BackgroundStyle.MODULAR_ALU ||
                    backgroundStyle == BackgroundStyle.MODULAR_ANODIZED
                val isCurrentlyDark = isDark
                val atmospherePresets = listOf(
                    Triple(
                        "book",
                        "宣纸书卷",
                        Triple(Color(0xFFF5F0E6), MaterialTheme.colorScheme.primary, "经典纸感 · 雅墨排印"),
                    ),
                    Triple(
                        "braun",
                        "博朗黑胶",
                        Triple(Color(0xFFE4E1D9), if (isModularSkin) MaterialTheme.colorScheme.primary else Color(0xFFC96846), "精密暖铝 · 阳极黑胶"),
                    ),
                )
                val activePresetKey = if (isModularSkin) "braun" else "book"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    atmospherePresets.forEach { (key, label, meta) ->
                        val (swatchBg, swatchAccent, subLabel) = meta
                        val active = activePresetKey == key
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                )
                                .border(
                                    width = if (active) 1.3.dp else 0.75.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else outlineColor,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    if (key == "book") {
                                        onSelectBackgroundStyle(
                                            if (isCurrentlyDark) BackgroundStyle.DEEP_INK else BackgroundStyle.WARM_PAPER,
                                        )
                                    } else {
                                        onSelectBackgroundStyle(
                                            if (isCurrentlyDark) BackgroundStyle.MODULAR_ANODIZED else BackgroundStyle.MODULAR_ALU,
                                        )
                                    }
                                }
                                .padding(vertical = 10.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 30.dp, height = 24.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(swatchBg)
                                    .border(0.7.dp, Color.Black.copy(alpha = 0.22f), RoundedCornerShape(6.dp)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(3.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(swatchAccent),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                Text(
                                    text = subLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val toneOptions = listOf(false to "浅色模式", true to "深色模式")
                    toneOptions.forEach { (darkOpt, optLabel) ->
                        val selected = isCurrentlyDark == darkOpt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                )
                                .clickable {
                                    val nextStyle = if (isModularSkin) {
                                        if (darkOpt) BackgroundStyle.MODULAR_ANODIZED else BackgroundStyle.MODULAR_ALU
                                    } else {
                                        if (darkOpt) BackgroundStyle.DEEP_INK else BackgroundStyle.WARM_PAPER
                                    }
                                    onSelectBackgroundStyle(nextStyle)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = optLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showAdvancedTypography = !showAdvancedTypography }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "高级排印、悬浮玻璃与字体设置",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "液态玻璃通透度 · 迷你播放条 · 书脊配色 · 字体与逐字歌词",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (showAdvancedTypography) "收起" else "展开",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = if (showAdvancedTypography) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (showAdvancedTypography) "收起高级设置" else "展开高级设置",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showAdvancedTypography) {
                val trayBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.72f else 0.85f)
                val tabTrackBg = MaterialTheme.colorScheme.surfaceContainerHighest
                val innerCardBg = cardBg
                val statusStripBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.80f else 0.65f)
                val vermilion = MaterialTheme.colorScheme.primary
                val paleVermilion = vermilion.copy(alpha = if (isDark) 0.20f else 0.12f)
                val selectedPillBg = cardBg
                val hairlineColor = outlineColor.copy(alpha = 0.55f)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(trayBg)
                        .border(0.75.dp, outlineColor, RoundedCornerShape(20.dp)),
                ) {
                    // 1. Clean Top Header ("高级排印与外观" + pale vermilion "收起 ∧")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "高级排印与外观",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(paleVermilion)
                                .clickable { showAdvancedTypography = false }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "收起",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = vermilion,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "收起",
                                tint = vermilion,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    // 2. Warm-Beige 4-Tab Segmented Bar
                    val advTabs = listOf("悬浮玻璃", "播放条", "书脊", "字体歌词")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(tabTrackBg)
                            .padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        advTabs.forEachIndexed { tabIdx, tabLabel ->
                            val selected = activeAdvTab == tabIdx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) selectedPillBg else Color.Transparent)
                                    .clickable { activeAdvTab = tabIdx }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) vermilion else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // 3. Single Main Inner Card (#FCFBF8) with smooth tab transitions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(innerCardBg)
                            .padding(16.dp),
                    ) {
                        AnimatedContent(
                            targetState = activeAdvTab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "advTypographyTab",
                        ) { currentTab ->
                            when (currentTab) {
                                0 -> {
                                    // Tab 0: 悬浮玻璃
                                    val modeSummary = when {
                                        floatingControlsEnabled && liquidGlassEnabled -> "当前模式：悬浮液态玻璃"
                                        floatingControlsEnabled -> "当前模式：悬浮实底胶囊"
                                        liquidGlassEnabled -> "当前模式：贴边液态玻璃"
                                        else -> "当前模式：古典书页实底"
                                    }
                                    val rightTag = if (floatingControlsEnabled) "悬浮胶囊" else "贴边排印"
                                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(statusStripBg)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = modeSummary,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(paleVermilion)
                                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = rightTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = vermilion,
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "悬浮控件",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                    Text(
                                                        text = "胶囊导航与播放条",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                                Switch(
                                                    checked = floatingControlsEnabled,
                                                    onCheckedChange = onToggleFloatingControls,
                                                    colors = switchColors,
                                                    modifier = Modifier.graphicsLayer {
                                                        scaleX = 0.85f
                                                        scaleY = 0.85f
                                                    },
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(0.6.dp)
                                                    .height(34.dp)
                                                    .background(hairlineColor),
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(start = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "液态玻璃",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                    Text(
                                                        text = "折射玻璃质感",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                                Switch(
                                                    checked = liquidGlassEnabled,
                                                    onCheckedChange = onToggleLiquidGlass,
                                                    colors = switchColors,
                                                    modifier = Modifier.graphicsLayer {
                                                        scaleX = 0.85f
                                                        scaleY = 0.85f
                                                    },
                                                )
                                            }
                                        }

                                        HorizontalDivider(thickness = 0.6.dp, color = hairlineColor)

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .alpha(if (liquidGlassEnabled) 1f else 0.45f),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Text(
                                                text = "玻璃通透档位",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            val glassTiers = listOf(
                                                LiquidGlassLevel.LOW to "微光",
                                                LiquidGlassLevel.MEDIUM to "标准",
                                                LiquidGlassLevel.HIGH to "高透",
                                                LiquidGlassLevel.FULL to "完全",
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                glassTiers.forEachIndexed { idx, (tier, shortLbl) ->
                                                    val active = liquidGlassEnabled && liquidGlassLevel == tier
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(if (active) paleVermilion else Color.Transparent)
                                                            .clickable(enabled = liquidGlassEnabled) {
                                                                onSelectLiquidGlassLevel(tier)
                                                            }
                                                            .padding(vertical = 8.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Text(
                                                            text = shortLbl,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (active) vermilion else MaterialTheme.colorScheme.onSurface,
                                                        )
                                                    }
                                                    if (idx < glassTiers.lastIndex) {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(0.6.dp)
                                                                .height(14.dp)
                                                                .background(hairlineColor),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    // Tab 1: 播放条
                                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(statusStripBg)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "当前款式：${miniPlayerStyle.label}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(paleVermilion)
                                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = "${miniPlayerHeightDp}dp",
                                                    fontFamily = FontFamily.Monospace,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = vermilion,
                                                )
                                            }
                                        }

                                        Text(
                                            text = "播放条款式",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        SegmentedOptionBar(
                                            items = MiniPlayerStyle.entries.map { it.label },
                                            selectedIndex = MiniPlayerStyle.entries.indexOf(miniPlayerStyle).coerceAtLeast(0),
                                            liquidGlassEnabled = liquidGlassEnabled,
                                            onSelect = { idx -> onSelectMiniPlayerStyle(MiniPlayerStyle.entries[idx]) },
                                        )

                                        HorizontalDivider(thickness = 0.6.dp, color = hairlineColor)

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = "播放条高度",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = "${miniPlayerHeightDp}dp",
                                                    fontFamily = FontFamily.Monospace,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = vermilion,
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Text("纤薄", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                VintageRulerSlider(
                                                    value = miniPlayerHeightDp.toFloat(),
                                                    minValue = 48f,
                                                    maxValue = 68f,
                                                    steps = 10,
                                                    onValueChange = { onChangeMiniPlayerHeightDp(it.roundToInt()) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(34.dp),
                                                )
                                                Text("舒展", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }

                                2 -> {
                                    // Tab 2: 书脊
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(statusStripBg)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${layoutMode.label} · ${layoutDensity.label}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(paleVermilion)
                                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = accentColor.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = vermilion,
                                                )
                                            }
                                        }

                                        Text(
                                            text = "屏幕布局与排版密度",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        SegmentedOptionBar(
                                            items = LayoutMode.entries.map { it.label },
                                            selectedIndex = LayoutMode.entries.indexOf(layoutMode).coerceAtLeast(0),
                                            liquidGlassEnabled = liquidGlassEnabled,
                                            onSelect = { idx -> onSelectLayoutMode(LayoutMode.entries[idx]) },
                                        )
                                        SegmentedOptionBar(
                                            items = LayoutDensity.entries.map { it.label },
                                            selectedIndex = LayoutDensity.entries.indexOf(layoutDensity).coerceAtLeast(0),
                                            liquidGlassEnabled = liquidGlassEnabled,
                                            onSelect = { idx -> onSelectLayoutDensity(LayoutDensity.entries[idx]) },
                                        )

                                        HorizontalDivider(thickness = 0.6.dp, color = hairlineColor)

                                        Text(
                                            text = "书脊装帧色",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AppAccentColor.entries.forEach { colorOption ->
                                                val selected = colorOption == accentColor
                                                val swatch = Color(colorOption.colorHex)
                                                val swatchShape = RoundedCornerShape(8.dp)
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(swatchShape)
                                                            .border(
                                                                width = if (selected) 2.dp else 0.75.dp,
                                                                color = if (selected) MaterialTheme.colorScheme.onBackground else outlineColor,
                                                                shape = swatchShape,
                                                            )
                                                            .padding(if (selected) 2.5.dp else 0.dp)
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(swatch)
                                                            .clickable { onSelectAccentColor(colorOption) },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        if (selected) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = colorOption.label,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(13.dp),
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = colorOption.shortLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) vermilion else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    // Tab 3: 字体歌词
                                    val previewFamily = resolveAppFontFamily(settingsContext, fontStyle, fontWeightValue)
                                    val previewItalic = if (fontStyle == AppFontStyle.SERIF_ITALIC && fontSlantDegrees < 0.5f) FontStyle.Italic else FontStyle.Normal
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(statusStripBg)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = "山海自有归期 · Nocturne",
                                                    fontFamily = previewFamily,
                                                    fontWeight = FontWeight(fontWeightValue.coerceIn(300, 800)),
                                                    fontStyle = previewItalic,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${fontWeight.label}($fontWeightValue) · ${(fontScale * 100).toInt()}% · ${fontSlantDegrees.roundToInt()}°",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(paleVermilion)
                                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = if (customFontName != null) "自定义" else fontStyle.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = vermilion,
                                                )
                                            }
                                        }

                                        // 2-Column Font Selectors + Import Custom Font
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { showAppFontDialog = true }
                                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                            ) {
                                                Text("软件字体", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text(fontStyle.label, style = MaterialTheme.typography.labelSmall, color = vermilion)
                                            }
                                            Box(modifier = Modifier.width(0.6.dp).height(30.dp).background(hairlineColor))
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { showLyricFontDialog = true }
                                                    .padding(vertical = 4.dp, horizontal = 10.dp),
                                            ) {
                                                Text("歌词字体", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text(lyricFontStyle.label, style = MaterialTheme.typography.labelSmall, color = vermilion)
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(statusStripBg)
                                                    .clickable(onClick = onImportCustomFont)
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                            ) {
                                                Text(
                                                    text = if (customFontName != null) "字体：$customFontName" else "导入本地自定义字体 (.ttf / .otf)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (customFontName != null) {
                                                Text(
                                                    text = "清除",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = vermilion,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(paleVermilion)
                                                        .clickable(onClick = onClearCustomFont)
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                )
                                            }
                                        }

                                        HorizontalDivider(thickness = 0.6.dp, color = hairlineColor)

                                        SegmentedOptionBar(
                                            items = AppFontWeight.entries.map { it.label },
                                            selectedIndex = AppFontWeight.entries.indexOf(fontWeight).coerceAtLeast(0),
                                            liquidGlassEnabled = liquidGlassEnabled,
                                            onSelect = { idx -> onSelectFontWeight(AppFontWeight.entries[idx]) },
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text("字重", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            VintageRulerSlider(
                                                value = fontWeightValue.toFloat(),
                                                minValue = 200f,
                                                maxValue = 900f,
                                                steps = 14,
                                                onValueChange = { onChangeFontWeightValue(it.roundToInt()) },
                                                modifier = Modifier.weight(1f).height(30.dp),
                                            )
                                            Text("$fontWeightValue", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = vermilion)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text("A-", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            VintageRulerSlider(
                                                value = fontScale,
                                                minValue = 0.85f,
                                                maxValue = 1.25f,
                                                steps = 8,
                                                onValueChange = onChangeFontScale,
                                                modifier = Modifier.weight(1f).height(30.dp),
                                            )
                                            Text("A+", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text("倾斜", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            VintageRulerSlider(
                                                value = fontSlantDegrees,
                                                minValue = 0f,
                                                maxValue = 16f,
                                                steps = 8,
                                                onValueChange = onChangeFontSlantDegrees,
                                                modifier = Modifier.weight(1f).height(30.dp),
                                            )
                                            Text("${fontSlantDegrees.roundToInt()}°", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = vermilion)
                                        }

                                        HorizontalDivider(thickness = 0.6.dp, color = hairlineColor)

                                        Text(
                                            text = "逐字歌词模式",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            KaraokeLyricMode.entries.forEach { mode ->
                                                val sel = mode == karaokeLyricMode
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (sel) paleVermilion else statusStripBg)
                                                        .border(0.75.dp, if (sel) vermilion else Color.Transparent, RoundedCornerShape(10.dp))
                                                        .clickable { onSelectKaraokeLyricMode(mode) }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = mode.label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (sel) vermilion else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(statusStripBg)
                                                .clickable { showCustomApiDialog = true }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column {
                                                Text("在线翻译接口", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    text = if (translationSettings.customApiKey.isNotBlank()) "自定义 API (${translationSettings.customModel})" else "公开免费接口 (MyMemory)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = vermilion,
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

            if (showCustomApiDialog) {
                var baseUrlDraft by remember(translationSettings) { mutableStateOf(translationSettings.customBaseUrl) }
                var apiKeyDraft by remember(translationSettings) { mutableStateOf(translationSettings.customApiKey) }
                var modelDraft by remember(translationSettings) { mutableStateOf(translationSettings.customModel) }
                AlertDialog(
                    onDismissRequest = { showCustomApiDialog = false },
                    title = { Text("自定义在线翻译 API", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "点选下方常用平台可自动填充接口与模型，填入 API Key 即可同时用于歌词翻译与 AI 曲库管家：",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(
                                    Triple("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
                                    Triple("通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"),
                                    Triple("智谱 GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"),
                                    Triple("Kimi", "https://api.moonshot.cn/v1", "moonshot-v1-8k"),
                                    Triple("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
                                ).forEach { (label, url, mdl) ->
                                    val active = baseUrlDraft.trim() == url
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant,
                                            )
                                            .border(
                                                0.6.dp,
                                                if (active) MaterialTheme.colorScheme.primary else outlineColor,
                                                RoundedCornerShape(12.dp),
                                            )
                                            .clickable {
                                                baseUrlDraft = url
                                                modelDraft = mdl
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = baseUrlDraft,
                                onValueChange = { baseUrlDraft = it },
                                label = { Text("接口地址（默认 OpenAI）") },
                                placeholder = { Text("https://api.openai.com/v1") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = apiKeyDraft,
                                onValueChange = { apiKeyDraft = it },
                                label = { Text("API Key（留空用免费公开接口）") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = modelDraft,
                                onValueChange = { modelDraft = it },
                                label = { Text("模型名称") },
                                placeholder = { Text("gpt-4o-mini") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onUpdateTranslationSettings(
                                    translationSettings.copy(
                                        customBaseUrl = baseUrlDraft.trim(),
                                        customApiKey = apiKeyDraft.trim(),
                                        customModel = modelDraft.trim().ifBlank { "gpt-4o-mini" },
                                    ),
                                )
                                showCustomApiDialog = false
                            },
                        ) {
                            Text("保存", fontWeight = FontWeight.SemiBold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                onUpdateTranslationSettings(
                                    translationSettings.copy(
                                        customBaseUrl = "",
                                        customApiKey = "",
                                        customModel = "gpt-4o-mini",
                                    ),
                                )
                                showCustomApiDialog = false
                            },
                        ) {
                            Text("恢复免费接口")
                        }
                    },
                )
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)
                SettingsActionIconRow(
                    icon = Icons.Rounded.RestartAlt,
                    label = "恢复默认外观",
                    subtitle = "重置为宣纸书卷风默认排印",
                    outlineColor = outlineColor,
                    onClick = onResetAppearance,
                )
            }
                    }
                }
                item(key = "sec_typography") {
                    Spacer(modifier = Modifier.height(0.dp))
                }
                item(key = "sec_library") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionHeader("曲库管理")
            BookSettingsCard(
                cardBg = cardBg,
                outlineColor = outlineColor,
                radius = cardRadius,
                liquidGlassEnabled = liquidGlassEnabled,
            ) {
                Text(
                    text = "当前显示 $songCount 首歌曲 · $albumCount 张专辑 · 已发现 ${allFolders.size} 个目录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))

                val btnShape = RoundedCornerShape(if (liquidGlassEnabled) 14.dp else 7.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(btnShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(enabled = !scanStatus.isScanning, onClick = onRescanLibrary),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (scanStatus.isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "正在扫描本地目录...",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "立即重新扫描本地音频",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (!scanStatus.message.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val pine = Color(0xFF2F5D50)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(pine.copy(alpha = if (isDark) 0.24f else 0.10f))
                            .border(0.6.dp, pine.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = scanStatus.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) Color(0xFF8CC4B4) else pine,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "短音频过滤",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                val chipShape = RoundedCornerShape(6.dp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MinDurationFilter.entries.forEach { filter ->
                        val selected = minDurationFilter == filter
                        Box(
                            modifier = Modifier
                                .clip(chipShape)
                                .background(
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.background
                                    },
                                )
                                .border(
                                    width = 0.75.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else outlineColor,
                                    shape = chipShape,
                                )
                                .clickable { onSelectMinDurationFilter(filter) }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)

                val enabledCount = (allFolders.size - excludedFolders.size).coerceAtLeast(0)
                SettingsListRow(
                    label = "管理扫描文件夹",
                    value = "已启用 $enabledCount / ${allFolders.size}",
                    onClick = { showFolderManagerDialog = true },
                )
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)
                SettingsListRow(
                    label = "歌单导出与数据备份",
                    value = "M3U8 / JSON",
                    onClick = { showBackupDialog = true },
                )
            }

                    }
                }
                item(key = "sec_audio") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionHeader("播放与音效")
            BookSettingsCard(
                cardBg = cardBg,
                outlineColor = outlineColor,
                radius = cardRadius,
                liquidGlassEnabled = liquidGlassEnabled,
            ) {
                SettingsActionIconRow(
                    icon = Icons.Rounded.Equalizer,
                    label = "调音台均衡器",
                    subtitle = "10 段浮点参量调校",
                    outlineColor = outlineColor,
                    onClick = onOpenEqualizer,
                )
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)
                SettingsActionIconRow(
                    icon = Icons.Rounded.Timer,
                    label = "睡眠定时关闭",
                    subtitle = "倒计时或播完本首暂停",
                    outlineColor = outlineColor,
                    onClick = onOpenSleepTimer,
                )
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)
                SettingsListRow(
                    label = "播放倍速",
                    value = "${playbackSpeed}×",
                    onClick = { showSpeedDialog = true },
                )
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "切歌柔和淡入",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "平滑渐入防突兀",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (fadeInSeconds > 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (fadeInSeconds <= 0) "关闭" else "${fadeInSeconds} 秒",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (fadeInSeconds > 0) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("关闭", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = fadeInSeconds.toFloat().coerceIn(0f, 6f),
                            onValueChange = { onSelectFadeInSeconds(it.roundToInt().coerceIn(0, 6)) },
                            valueRange = 0f..6f,
                            steps = 5,
                            modifier = Modifier.weight(1f).height(32.dp),
                        )
                        Text("6 秒", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "响度柔和增强",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "人声细节更饱满",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = volumeNormalizationEnabled,
                        onCheckedChange = onToggleVolumeNormalization,
                        colors = switchColors,
                    )
                }
                SettingsDivider()
                SettingsToggleRow(
                    title = "分设备记忆 EQ",
                    subtitle = "蓝牙/耳机独立保存",
                    checked = perDeviceEqEnabled,
                    onCheckedChange = onTogglePerDeviceEq,
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "ReplayGain 响度均衡",
                    subtitle = "自动补偿前级音量",
                    checked = replayGainEnabled,
                    onCheckedChange = onToggleReplayGain,
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "CUE 整轨分轨",
                    subtitle = "支持无损分曲播放",
                    checked = cueSupportEnabled,
                    onCheckedChange = onToggleCueSupport,
                )
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "细腻触觉反馈",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "按键微震动质感",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = hapticEnabled,
                        onCheckedChange = onToggleHaptic,
                        colors = switchColors,
                        modifier = Modifier.scale(0.86f),
                    )
                }
                HorizontalDivider(thickness = 0.6.dp, color = outlineColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "播放页屏幕常亮",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "聆听时不自动息屏",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = keepScreenOn,
                        onCheckedChange = onToggleKeepScreenOn,
                        colors = switchColors,
                        modifier = Modifier.scale(0.86f),
                    )
                }
            }
                    }
                }
                item(key = "sec_about") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Card 7: 关于
            SettingsSectionHeader("关于")
            BookSettingsCard(
                cardBg = cardBg,
                outlineColor = outlineColor,
                radius = cardRadius,
                liquidGlassEnabled = liquidGlassEnabled,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "简约音乐 (PureMusic)",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(0.6.dp, outlineColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "v1.5",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "回归音乐本身。纯粹、克制、安静陪伴每一张本地唱片。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = outlineColor.copy(alpha = 0.55f),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "PURE MUSIC · 本地离线 · 零广告\n开源许可：Monkey's Audio (MACLib) © Matthew T. Ashland (3-Clause BSD)；media3-decoder-ape / AndroidX Media3 / Jetpack Compose (Apache-2.0)，完整声明见 THIRD_PARTY_LICENSES.txt。",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                )
                    }
                }
            }
            }
        }
        }
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(14.dp),
            title = { Text("歌单导出与数据备份", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        title = "导出 M3U8 歌单",
                        subtitle = "通用播放列表格式",
                        value = "导出",
                        onClick = {
                            showBackupDialog = false
                            onExportM3u8()
                        },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        title = "导入 M3U8 歌单",
                        subtitle = "匹配本地曲库",
                        value = "导入",
                        onClick = {
                            showBackupDialog = false
                            onImportM3u8()
                        },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        title = "全量备份",
                        subtitle = "收藏与歌单 JSON",
                        value = "备份",
                        onClick = {
                            showBackupDialog = false
                            onExportBackupJson()
                        },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        title = "从备份恢复",
                        subtitle = "导入 JSON 备份",
                        value = "恢复",
                        onClick = {
                            showBackupDialog = false
                            onImportBackupJson()
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text("关闭")
                }
            },
        )
    }

    if (showAppFontDialog) {
        OptionPickerDialog(
            title = "选择软件字体",
            options = AppFontStyle.entries.map { it to it.label },
            selected = fontStyle,
            onSelect = {
                onSelectFontStyle(it)
                showAppFontDialog = false
            },
            onDismiss = { showAppFontDialog = false },
            previewFontStyle = { option ->
                val fam = resolveAppFontFamily(settingsContext, option)
                val st = if (option == AppFontStyle.SERIF_ITALIC || option == AppFontStyle.PLAYFAIR) FontStyle.Italic else FontStyle.Normal
                fam to st
            },
        )
    }

    if (showLyricFontDialog) {
        OptionPickerDialog(
            title = "选择歌词字体",
            options = LyricFontStyle.entries.map { it to it.label },
            selected = lyricFontStyle,
            onSelect = {
                onSelectLyricFontStyle(it)
                showLyricFontDialog = false
            },
            onDismiss = { showLyricFontDialog = false },
            previewFontStyle = { option ->
                val fam = resolveLyricFontFamily(settingsContext, option)
                val st = if (option == LyricFontStyle.SERIF_ITALIC || option == LyricFontStyle.PLAYFAIR) FontStyle.Italic else FontStyle.Normal
                fam to st
            },
        )
    }

    if (showSpeedDialog) {
        OptionPickerDialog(
            title = "选择播放倍速",
            options = listOf(0.75f to "0.75× (舒缓)", 1.0f to "1.0× (原速)", 1.25f to "1.25×", 1.5f to "1.5×", 2.0f to "2.0×"),
            selected = playbackSpeed,
            onSelect = {
                onSelectPlaybackSpeed(it)
                showSpeedDialog = false
            },
            onDismiss = { showSpeedDialog = false },
        )
    }

    if (showFolderManagerDialog) {
        FolderManagerDialog(
            allFolders = allFolders,
            excludedFolders = excludedFolders,
            customScanFolders = customScanFolders,
            onToggleFolderExcluded = onToggleFolderExcluded,
            onAddCustomScanFolder = onAddCustomScanFolder,
            onRemoveCustomScanFolder = onRemoveCustomScanFolder,
            onDismiss = { showFolderManagerDialog = false },
        )
    }
}

@Composable
private fun VintageRulerSlider(
    value: Float,
    minValue: Float,
    maxValue: Float,
    steps: Int,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val trackColor = MaterialTheme.colorScheme.outline
    val activeColor = MaterialTheme.colorScheme.primary
    val knobFill = MaterialTheme.colorScheme.surface
    val knobStroke = MaterialTheme.colorScheme.onSurface
    val range = (maxValue - minValue).coerceAtLeast(0.01f)
    val fraction = ((value - minValue) / range).coerceIn(0f, 1f)

    fun snapFromX(x: Float) {
        val rawFrac = (x / widthPx).coerceIn(0f, 1f)
        val snappedFrac = if (steps > 0) {
            (rawFrac * steps).roundToInt().toFloat() / steps.toFloat()
        } else {
            rawFrac
        }
        onValueChange((minValue + snappedFrac * range).coerceIn(minValue, maxValue))
    }

    Box(
        modifier = modifier
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(minValue, maxValue, steps) {
                detectTapGestures { offset -> snapFromX(offset.x) }
            }
            .pointerInput(minValue, maxValue, steps) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    snapFromX(change.position.x)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height * 0.42f
            val padX = 12f
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val thumbX = padX + usableW * fraction

            // Precision ruler ticks below the hairline track
            for (i in 0..steps) {
                val tx = padX + usableW * (i.toFloat() / steps.toFloat())
                val isMajor = i == 0 || i == steps || i == steps / 2
                drawLine(
                    color = trackColor.copy(alpha = if (isMajor) 0.95f else 0.55f),
                    start = Offset(tx, cy + 9f),
                    end = Offset(tx, cy + if (isMajor) 17f else 14f),
                    strokeWidth = if (isMajor) 1.5f else 1.0f,
                )
            }

            // Thin inactive rail
            drawLine(
                color = trackColor,
                start = Offset(padX, cy),
                end = Offset(padX + usableW, cy),
                strokeWidth = 3.6f,
                cap = StrokeCap.Round,
            )

            // Active accent rail
            drawLine(
                color = activeColor,
                start = Offset(padX, cy),
                end = Offset(thumbX, cy),
                strokeWidth = 4.2f,
                cap = StrokeCap.Round,
            )

            // Precision vintage circular knob
            drawCircle(
                color = knobFill,
                radius = 12f,
                center = Offset(thumbX, cy),
            )
            drawCircle(
                color = knobStroke.copy(alpha = 0.85f),
                radius = 12f,
                center = Offset(thumbX, cy),
                style = Stroke(width = 2.0f),
            )
            drawCircle(
                color = activeColor,
                radius = 4f,
                center = Offset(thumbX, cy),
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    indexBadge: String = "",
    categoryTag: String = "",
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (indexBadge.isNotBlank()) {
                Text(
                    text = indexBadge,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                )
            } else {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(13.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.4.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (categoryTag.isNotBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = categoryTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun BookSettingsCard(
    cardBg: Color,
    outlineColor: Color,
    radius: androidx.compose.ui.unit.Dp,
    liquidGlassEnabled: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalLayoutDensity.current
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBg)
            .border(0.75.dp, outlineColor, shape)
            .padding(horizontal = 16.dp, vertical = density.cardVerticalPaddingDp.dp),
        content = content,
    )
}

@Composable
private fun SegmentedOptionBar(
    items: List<String>,
    selectedIndex: Int,
    liquidGlassEnabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    val trackBg = MaterialTheme.colorScheme.surfaceVariant
    val selectedBg = MaterialTheme.colorScheme.surface
    val selectedText = MaterialTheme.colorScheme.primary
    val outerShape = RoundedCornerShape(if (liquidGlassEnabled) 14.dp else 999.dp)
    val innerShape = RoundedCornerShape(if (liquidGlassEnabled) 11.dp else 999.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(trackBg)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        items.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(innerShape)
                    .background(if (selected) selectedBg else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = LocalLayoutDensity.current.controlHeightPaddingDp.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) selectedText else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SettingsListRow(
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    val density = LocalLayoutDensity.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = density.settingRowPaddingDp.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SettingsActionIconRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    outlineColor: Color,
    onClick: () -> Unit,
) {
    val density = LocalLayoutDensity.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = density.settingRowPaddingDp.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(0.6.dp, outlineColor, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun FolderManagerDialog(
    allFolders: List<MusicFolder>,
    excludedFolders: Set<String>,
    customScanFolders: Set<String> = emptySet(),
    onToggleFolderExcluded: (String) -> Unit,
    onAddCustomScanFolder: (String) -> Unit = {},
    onRemoveCustomScanFolder: (String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onAddCustomScanFolder(treeUri.toString())
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(12.dp),
        title = { Text("管理扫描文件夹", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (customScanFolders.isNotEmpty()) {
                    Text(
                        text = "已手动添加目录（支持直接扫描 APE / 无损）",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    customScanFolders.forEach { raw ->
                        val display = runCatching { Uri.decode(raw).substringAfter("/tree/").replace("primary:", "/内部存储/") }
                            .getOrDefault(raw)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = display,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            Text(
                                text = "移除",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onRemoveCustomScanFolder(raw) },
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline)
                }
                if (allFolders.isEmpty()) {
                    Text(
                        text = "暂未发现音频文件夹，可点击下方“+ 添加文件夹”手动指定目录。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    allFolders.forEach { folder ->
                        val included = folder.path !in excludedFolders
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleFolderExcluded(folder.path) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = included,
                                onCheckedChange = { onToggleFolderExcluded(folder.path) },
                            )
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${folder.name} (${folder.songs.size}首)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = folder.path,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { folderPicker.launch(null) }) {
                Text("+ 添加文件夹", fontWeight = FontWeight.SemiBold)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成")
            }
        },
    )
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    previewFontStyle: ((T) -> Pair<FontFamily, FontStyle>)? = null,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 324.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
        ) {
            Column(
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 10.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(14.dp))

                val pairCount = (options.size / 2) * 2
                val pairedOptions = options.take(pairCount)
                val trailingOption = if (options.size % 2 == 1) options.last() else null

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pairedOptions.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { (value, label) ->
                                val isSelected = value == selected
                                val customFont = previewFontStyle?.invoke(value)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelect(value) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.2.dp else 0.7.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                        },
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = if (customFont != null) {
                                                MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = 14.sp,
                                                    fontFamily = customFont.first,
                                                    fontStyle = customFont.second,
                                                )
                                            } else {
                                                MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp)
                                            },
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (trailingOption != null) {
                        val (value, label) = trailingOption
                        val isSelected = value == selected
                        val customFont = previewFontStyle?.invoke(value)
                        val isCustomItem = label.contains("自定义")
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(value) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.2.dp else 0.7.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (isCustomItem) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                } else if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = if (customFont != null) {
                                        MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.sp,
                                            fontFamily = customFont.first,
                                            fontStyle = customFont.second,
                                        )
                                    } else {
                                        MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp)
                                    },
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                    },
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "取消",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun SettingsDivider() {
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}
