package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.JarvisStrings
import com.example.domain.model.ChatMessage
import com.example.domain.model.MessageSender
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertSurface
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcIce
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudBorderSubtle
import com.example.ui.theme.HudSurfaceGlass
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SapphireFill
import com.example.ui.theme.TextIceMuted
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextIceSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MessageBubble(
    message: ChatMessage,
    strings: JarvisStrings,
    isSpeakingThis: Boolean,
    onCopy: (String) -> Unit,
    onSpeak: (ChatMessage) -> Unit,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isUser = message.sender == MessageSender.USER
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeLabel = remember(message.timestamp) { timeFormatter.format(Date(message.timestamp)) }

    val formattedText = remember(message.text, message.isStreaming) {
        formatHudMarkdown(message.text)
    }

    val bubbleShape = if (isUser) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    }

    val borderColor = when {
        message.isError -> AlertCrimson.copy(alpha = 0.55f)
        isUser -> ArcCyan.copy(alpha = 0.34f)
        isSpeakingThis -> ArcIce.copy(alpha = 0.65f)
        else -> HudBorder
    }

    val backgroundBrush = when {
        message.isError -> Brush.linearGradient(
            listOf(AlertSurface.copy(alpha = 0.92f), AlertSurface.copy(alpha = 0.7f))
        )
        isUser -> Brush.linearGradient(
            listOf(SapphireFill.copy(alpha = 0.88f), SapphireFill.copy(alpha = 0.55f))
        )
        else -> Brush.linearGradient(
            listOf(HudSurfaceGlass, HudSurfaceGlass.copy(alpha = 0.68f))
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .clip(bubbleShape)
                .background(backgroundBrush)
                .border(width = 1.dp, color = borderColor, shape = bubbleShape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Header telemetry row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isUser) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (message.isError) AlertCrimson else ArcCyan)
                    )
                }
                Text(
                    text = if (isUser) strings.youLabel else strings.jarvisLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        message.isError -> AlertCrimson
                        isUser -> ArcIce
                        else -> ArcCyan
                    },
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• $timeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextIceMuted
                )
                if (message.isError) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = AlertCrimson,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Message body + pulsing streaming cursor
            if (message.isStreaming) {
                val pulseTransition = rememberInfiniteTransition(label = "streamCursor")
                val cursorAlpha by pulseTransition.animateFloat(
                    initialValue = 0.25f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(420),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "cursorAlpha"
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = buildAnnotatedString {
                            append(formattedText)
                            append(
                                AnnotatedString(
                                    " ▍",
                                    SpanStyle(color = ArcCyan.copy(alpha = cursorAlpha))
                                )
                            )
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextIcePrimary
                    )
                }
            } else {
                Text(
                    text = formattedText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (message.isError) Color(0xFFFFD8DD) else TextIcePrimary
                )
            }

            // Action strip on completed assistant messages
            if (!isUser && !message.isStreaming) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.isError) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (message.isError && onRetry != null) {
                        TextButton(
                            onClick = onRetry,
                            colors = ButtonDefaults.textButtonColors(contentColor = ArcCyan),
                            modifier = Modifier.testTag("retry_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.retry,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { onSpeak(message) },
                            modifier = Modifier.testTag("speak_message_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeakingThis) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.cd_speak_message),
                                tint = if (isSpeakingThis) ArcIce else TextIceSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = { onCopy(message.text) },
                            modifier = Modifier.testTag("copy_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_message),
                                tint = TextIceSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatHudMarkdown(raw: String): AnnotatedString {
    val lines = raw.lines()
    return buildAnnotatedString {
        lines.forEachIndexed { index, originalLine ->
            val line = when {
                originalLine.trimStart().startsWith("- ") -> "  • " + originalLine.trimStart().removePrefix("- ")
                originalLine.trimStart().startsWith("* ") -> "  • " + originalLine.trimStart().removePrefix("* ")
                else -> originalLine
            }
            appendInlineStyles(line)
            if (index < lines.lastIndex) append("\n")
        }
    }
}

private fun AnnotatedString.Builder.appendInlineStyles(line: String) {
    val pattern = Regex("(\\*\\*[^*]+\\*\\*|`[^`]+`)")
    var cursor = 0
    for (match in pattern.findAll(line)) {
        if (match.range.first > cursor) {
            append(line.substring(cursor, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ArcIce))
                append(token.removeSurrounding("**"))
                pop()
            }
            token.startsWith("`") && token.endsWith("`") -> {
                pushStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = ArcCyan,
                        background = HudBorderSubtle
                    )
                )
                append(" ${token.removeSurrounding("`")} ")
                pop()
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < line.length) {
        append(line.substring(cursor))
    }
}
