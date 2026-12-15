package com.puremusic.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.nio.charset.Charset

private val ALPHABET_INDEX = listOf(
    "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
    "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z", "#",
)

private val GB2312_CHARSET: Charset? = runCatching { Charset.forName("GB2312") }.getOrNull()

// GB2312 Level-1 Hanzi phonetic section boundaries (A..Z excluding I, U, V)
private val GB_BOUNDARIES = intArrayOf(
    1601, 1637, 1833, 2078, 2274, 2302, 2433, 2594, 2787,
    3106, 3212, 3472, 3635, 3722, 3730, 3858, 4027, 4086,
    4390, 4558, 4684, 4925, 5249, 5590,
)
private val GB_LETTERS = arrayOf(
    "A", "B", "C", "D", "E", "F", "G", "H", "J",
    "K", "L", "M", "N", "O", "P", "Q", "R", "S",
    "T", "W", "X", "Y", "Z",
)

/**
 * Returns A-Z initial for ASCII letters and Chinese Hanzi (via GB2312 phonetic table),
 * or "#" for digits/punctuation/other scripts.
 */
fun pinyinInitialFor(text: String): String {
    val ch = text.trimStart().firstOrNull() ?: return "#"
    val upper = ch.uppercaseChar()
    if (upper in 'A'..'Z') return upper.toString()
    val charset = GB2312_CHARSET ?: return "#"
    return runCatching {
        val bytes = ch.toString().toByteArray(charset)
        if (bytes.size < 2) return "#"
        val b0 = (bytes[0].toInt() and 0xFF) - 160
        val b1 = (bytes[1].toInt() and 0xFF) - 160
        if (b0 <= 0 || b1 <= 0) return "#"
        val code = b0 * 100 + b1
        if (code < GB_BOUNDARIES[0] || code >= GB_BOUNDARIES.last()) return "#"
        for (i in 0 until GB_LETTERS.size) {
            if (code >= GB_BOUNDARIES[i] && code < GB_BOUNDARIES[i + 1]) {
                return GB_LETTERS[i]
            }
        }
        "#"
    }.getOrDefault("#")
}

@Composable
fun AlphabetFastScroller(
    onSelectLetter: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var railHeightPx by remember { mutableIntStateOf(1) }
    var activeLetter by remember { mutableStateOf<String?>(null) }
    var hideBubbleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    fun letterForY(y: Float): String {
        val fraction = (y / railHeightPx.coerceAtLeast(1)).coerceIn(0f, 0.999f)
        val idx = (fraction * ALPHABET_INDEX.size).toInt().coerceIn(0, ALPHABET_INDEX.lastIndex)
        return ALPHABET_INDEX[idx]
    }

    Box(modifier = modifier, contentAlignment = Alignment.CenterEnd) {
        activeLetter?.let { letter ->
            val stampShape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .padding(end = 34.dp)
                    .size(50.dp)
                    .clip(stampShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.2.dp, MaterialTheme.colorScheme.primary, stampShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Column(
            modifier = Modifier
                .width(22.dp)
                .fillMaxHeight()
                .padding(vertical = 8.dp)
                .onSizeChanged { railHeightPx = it.height }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        hideBubbleJob?.cancel()
                        val letter = letterForY(offset.y)
                        activeLetter = letter
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectLetter(letter)
                        hideBubbleJob = scope.launch {
                            delay(420L)
                            activeLetter = null
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            hideBubbleJob?.cancel()
                            val letter = letterForY(offset.y)
                            activeLetter = letter
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectLetter(letter)
                        },
                        onVerticalDrag = { change, _ ->
                            val letter = letterForY(change.position.y)
                            if (letter != activeLetter) {
                                activeLetter = letter
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectLetter(letter)
                            }
                        },
                        onDragEnd = { activeLetter = null },
                        onDragCancel = { activeLetter = null },
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            ALPHABET_INDEX.forEach { letter ->
                Text(
                    text = letter,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = if (activeLetter == letter) FontWeight.Bold else FontWeight.Normal,
                    color = if (activeLetter == letter) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    },
                )
            }
        }
    }
}
