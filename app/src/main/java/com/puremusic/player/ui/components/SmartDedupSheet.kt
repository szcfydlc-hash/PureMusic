@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.puremusic.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puremusic.player.data.model.Song
import com.puremusic.player.data.repository.DuplicateCandidate
import com.puremusic.player.data.repository.DuplicateGroup
import java.util.Locale

@Composable
fun SmartDedupSheet(
    groups: List<DuplicateGroup>,
    isScanning: Boolean,
    onDismiss: () -> Unit,
    onRescan: () -> Unit,
    onConfirmDelete: (List<Song>) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val goldAccent = if (isDark) Color(0xFFD4B886) else Color(0xFF9A7D4A)
    val keepAccent = if (isDark) Color(0xFF78B88E) else Color(0xFF3B6B4C)
    val deleteAccent = if (isDark) Color(0xFFE07A6E) else Color(0xFFA64438)

    var selectedDeleteIds by remember(groups) {
        mutableStateOf(
            groups.flatMap { group ->
                group.items.filter { it.song.id != group.recommendedKeepId }.map { it.song.id }
            }.toSet(),
        )
    }

    LaunchedEffect(Unit) {
        if (groups.isEmpty() && !isScanning) {
            onRescan()
        }
    }

    val selectedCandidates = remember(groups, selectedDeleteIds) {
        groups.flatMap { it.items }.filter { it.song.id in selectedDeleteIds }
    }
    val totalReclaimBytes = remember(selectedCandidates) {
        selectedCandidates.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "曲库智能去重",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "按「歌名 + 歌手 + 时长 ±2.5s」本地聚类，自动优选无损",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isScanning) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "正在扫描本地曲库重复文件...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (groups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .padding(vertical = 28.dp, horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = null,
                            tint = keepAccent,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(
                            text = "曲库非常整洁，未发现重复曲目",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "所有相同歌名与时长的音轨均无冗余副本",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "${groups.size} 组重复",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "已选中 ${selectedCandidates.size} 个冗余副本",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatFileSize(totalReclaimBytes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "预计释放空间",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(groups, key = { it.key }) { group ->
                        DuplicateGroupCard(
                            group = group,
                            selectedDeleteIds = selectedDeleteIds,
                            goldAccent = goldAccent,
                            keepAccent = keepAccent,
                            deleteAccent = deleteAccent,
                            onToggleDelete = { candidate ->
                                val id = candidate.song.id
                                if (id == group.recommendedKeepId) {
                                    // Keep at least one file in the group
                                    return@DuplicateGroupCard
                                }
                                selectedDeleteIds = if (id in selectedDeleteIds) {
                                    selectedDeleteIds - id
                                } else {
                                    selectedDeleteIds + id
                                }
                            },
                        )
                    }
                }

                Button(
                    onClick = {
                        val targets = selectedCandidates.map { it.song }
                        if (targets.isNotEmpty()) {
                            onConfirmDelete(targets)
                        }
                    },
                    enabled = selectedCandidates.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onSurface,
                        contentColor = MaterialTheme.colorScheme.surface,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "安全清理已选副本（${selectedCandidates.size} 个）",
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = "将调起 Android 系统删除确认弹窗，绝不静默误删",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    selectedDeleteIds: Set<Long>,
    goldAccent: Color,
    keepAccent: Color,
    deleteAccent: Color,
    onToggleDelete: (DuplicateCandidate) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
            .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${group.title} · ${group.artist}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${formatDuration(group.durationMs)} · ${group.items.size} 个文件",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        group.items.forEach { candidate ->
            val isRecommendedKeep = candidate.song.id == group.recommendedKeepId
            val isMarkedDelete = !isRecommendedKeep && candidate.song.id in selectedDeleteIds
            val rowBg = when {
                isRecommendedKeep -> keepAccent.copy(alpha = 0.10f)
                isMarkedDelete -> deleteAccent.copy(alpha = 0.10f)
                else -> MaterialTheme.colorScheme.surface
            }
            val rowBorder = when {
                isRecommendedKeep -> keepAccent.copy(alpha = 0.28f)
                isMarkedDelete -> deleteAccent.copy(alpha = 0.28f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(rowBg)
                    .border(0.75.dp, rowBorder, RoundedCornerShape(12.dp))
                    .clickable(enabled = !isRecommendedKeep) { onToggleDelete(candidate) }
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                isRecommendedKeep -> keepAccent
                                isMarkedDelete -> deleteAccent
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isRecommendedKeep) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "保留",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    } else if (isMarkedDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清理",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (candidate.isLossless) goldAccent.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = candidate.formatTag,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (candidate.isLossless) goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = buildString {
                                append(if (candidate.isLossless) "无损音质" else "有损压缩")
                                if (candidate.fileSizeBytes > 0L) {
                                    append(" · ")
                                    append(formatFileSize(candidate.fileSizeBytes))
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (candidate.song.filePath.isNotBlank()) {
                        Text(
                            text = candidate.song.filePath,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            when {
                                isRecommendedKeep -> keepAccent.copy(alpha = 0.14f)
                                isMarkedDelete -> deleteAccent.copy(alpha = 0.14f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = when {
                            isRecommendedKeep -> "保留"
                            isMarkedDelete -> "清理"
                            else -> "跳过"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            isRecommendedKeep -> keepAccent
                            isMarkedDelete -> deleteAccent
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}
