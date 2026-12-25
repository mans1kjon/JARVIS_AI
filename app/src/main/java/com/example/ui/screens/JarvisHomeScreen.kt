package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.localization.JarvisStrings
import com.example.core.localization.jarvisStringsFor
import com.example.domain.model.AppLanguage
import com.example.domain.model.ChatMessage
import com.example.domain.model.JarvisStatus
import com.example.domain.model.JarvisUiState
import com.example.domain.model.MessageSender
import com.example.ui.components.HudBackground
import com.example.ui.components.JarvisOrbVisualizer
import com.example.ui.components.MessageBubble
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertSurface
import com.example.ui.theme.ArcBlue
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcIce
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudBorderStrong
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.HudSurfaceGlass
import com.example.ui.theme.ListeningMint
import com.example.ui.theme.ProcessingAmber
import com.example.ui.theme.TextIceMuted
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextIceSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun JarvisHomeScreen(
    state: JarvisUiState,
    onInputChanged: (String) -> Unit,
    onSendClick: () -> Unit,
    onQuickPromptClick: (String) -> Unit,
    onToggleListening: () -> Unit,
    onMicPermissionDenied: () -> Unit,
    onStopAction: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onSpeakMessage: (ChatMessage) -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onSwitchLanguage: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleCoreExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val strings = jarvisStringsFor(state.settings.language)
    var showClearDialog by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleListening()
        } else {
            onMicPermissionDenied()
        }
    }

    val performHaptic: () -> Unit = {
        if (state.settings.hapticFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val requestVoiceInput: () -> Unit = {
        performHaptic()
        if (state.status == JarvisStatus.LISTENING || state.status == JarvisStatus.PROCESSING) {
            onToggleListening()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                onToggleListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val copyToClipboard: (String) -> Unit = { text ->
        performHaptic()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("JARVIS", text))
        Toast.makeText(context, strings.copiedToast, Toast.LENGTH_SHORT).show()
    }

    val accentColor by animateColorAsState(
        targetValue = when (state.status) {
            JarvisStatus.ONLINE -> ArcCyan
            JarvisStatus.LISTENING -> ListeningMint
            JarvisStatus.PROCESSING -> ProcessingAmber
            JarvisStatus.SPEAKING -> ArcIce
            JarvisStatus.ERROR -> AlertCrimson
        },
        label = "hudAccentColor"
    )

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = HudSurfaceElevated,
            titleContentColor = TextIcePrimary,
            textContentColor = TextIceSecondary,
            title = {
                Text(strings.clearDialogTitle, style = MaterialTheme.typography.titleMedium)
            },
            text = {
                Text(strings.clearDialogMessage, style = MaterialTheme.typography.bodyMedium)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        performHaptic()
                        onClearHistory()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = AlertCrimson),
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text(strings.clear, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = ArcCyan)
                ) {
                    Text(strings.cancel, style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    HudBackground(accentColor = accentColor, modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            val isWideScreen = maxWidth >= 720.dp

            Column(modifier = Modifier.fillMaxSize()) {
                JarvisTopBar(
                    strings = strings,
                    language = state.settings.language,
                    autoSpeak = state.settings.autoSpeak,
                    hasMessages = state.messages.isNotEmpty(),
                    accentColor = accentColor,
                    onSwitchLanguage = {
                        performHaptic()
                        onSwitchLanguage()
                    },
                    onToggleAutoSpeak = {
                        performHaptic()
                        onToggleAutoSpeak()
                    },
                    onClearClick = { showClearDialog = true },
                    onSettingsClick = {
                        performHaptic()
                        onOpenSettings()
                    }
                )

                if (isWideScreen) {
                    // Canonical two-pane tactical layout for tablets & unfolded foldables
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.44f)
                                .fillMaxHeight()
                                .navigationBarsPadding(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CoreSection(
                                state = state,
                                strings = strings,
                                accentColor = accentColor,
                                orbSize = 264.dp,
                                showToggle = false,
                                onOrbClick = requestVoiceInput,
                                onToggleExpand = onToggleCoreExpanded,
                                onDismissError = onDismissError
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.56f)
                                .fillMaxHeight()
                                .imePadding()
                        ) {
                            ConversationFeed(
                                state = state,
                                strings = strings,
                                onQuickPromptClick = { prompt ->
                                    performHaptic()
                                    onQuickPromptClick(prompt)
                                },
                                onCopy = copyToClipboard,
                                onSpeak = { msg ->
                                    performHaptic()
                                    onSpeakMessage(msg)
                                },
                                onRetry = {
                                    performHaptic()
                                    onRetry()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            CommandInputDock(
                                inputText = state.inputText,
                                status = state.status,
                                strings = strings,
                                accentColor = accentColor,
                                onInputChanged = onInputChanged,
                                onSendClick = {
                                    performHaptic()
                                    onSendClick()
                                },
                                onMicClick = requestVoiceInput,
                                onStopClick = {
                                    performHaptic()
                                    onStopAction()
                                }
                            )
                        }
                    }
                } else {
                    // Compact handheld vertical HUD layout
                    val targetOrbSize by animateDpAsState(
                        targetValue = when {
                            state.messages.isEmpty() -> 228.dp
                            state.coreExpanded -> 196.dp
                            else -> 132.dp
                        },
                        animationSpec = spring(stiffness = 220f, dampingRatio = 0.82f),
                        label = "compactOrbSize"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                    ) {
                        CoreSection(
                            state = state,
                            strings = strings,
                            accentColor = accentColor,
                            orbSize = targetOrbSize,
                            showToggle = state.messages.isNotEmpty(),
                            onOrbClick = requestVoiceInput,
                            onToggleExpand = {
                                performHaptic()
                                onToggleCoreExpanded()
                            },
                            onDismissError = onDismissError,
                            modifier = Modifier.fillMaxWidth()
                        )

                        ConversationFeed(
                            state = state,
                            strings = strings,
                            onQuickPromptClick = { prompt ->
                                performHaptic()
                                onQuickPromptClick(prompt)
                            },
                            onCopy = copyToClipboard,
                            onSpeak = { msg ->
                                performHaptic()
                                onSpeakMessage(msg)
                            },
                            onRetry = {
                                performHaptic()
                                onRetry()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )

                        CommandInputDock(
                            inputText = state.inputText,
                            status = state.status,
                            strings = strings,
                            accentColor = accentColor,
                            onInputChanged = onInputChanged,
                            onSendClick = {
                                performHaptic()
                                onSendClick()
                            },
                            onMicClick = requestVoiceInput,
                            onStopClick = {
                                performHaptic()
                                onStopAction()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JarvisTopBar(
    strings: JarvisStrings,
    language: AppLanguage,
    autoSpeak: Boolean,
    hasMessages: Boolean,
    accentColor: Color,
    onSwitchLanguage: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onClearClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Brand emblem + title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextIcePrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Instant EN / RU toggle chip (48dp touch target)
        Surface(
            onClick = onSwitchLanguage,
            shape = RoundedCornerShape(10.dp),
            color = HudSurfaceGlass,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("language_toggle_button")
        ) {
            Text(
                text = language.code.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = ArcIce,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        IconButton(
            onClick = onToggleAutoSpeak,
            modifier = Modifier.testTag("toggle_auto_speak_button")
        ) {
            Icon(
                imageVector = if (autoSpeak) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                contentDescription = stringResource(R.string.cd_toggle_audio),
                tint = if (autoSpeak) ArcCyan else TextIceMuted,
                modifier = Modifier.size(21.dp)
            )
        }

        if (hasMessages) {
            IconButton(
                onClick = onClearClick,
                modifier = Modifier.testTag("clear_history_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = stringResource(R.string.cd_clear_history),
                    tint = TextIceSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.testTag("settings_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                tint = TextIcePrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun CoreSection(
    state: JarvisUiState,
    strings: JarvisStrings,
    accentColor: Color,
    orbSize: androidx.compose.ui.unit.Dp,
    showToggle: Boolean,
    onOrbClick: () -> Unit,
    onToggleExpand: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusHeadline = when (state.status) {
        JarvisStatus.ONLINE -> strings.statusOnline
        JarvisStatus.LISTENING -> strings.statusListening
        JarvisStatus.PROCESSING -> strings.statusProcessing
        JarvisStatus.SPEAKING -> strings.statusSpeaking
        JarvisStatus.ERROR -> strings.statusError
    }

    val statusSubtitle = when {
        state.partialTranscript.isNotBlank() -> state.partialTranscript
        state.statusDetail.isNotBlank() -> state.statusDetail
        state.messages.isEmpty() -> strings.subtitleTapCore
        else -> strings.subtitleSecureLink
    }

    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        JarvisOrbVisualizer(
            status = state.status,
            audioLevel = state.audioLevel,
            orbSize = orbSize,
            onClick = onOrbClick
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Primary Status Readout: "JARVIS ONLINE"
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = statusHeadline,
                style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 2.6.sp),
                color = accentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("jarvis_status_text")
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = statusSubtitle,
            style = MaterialTheme.typography.labelMedium,
            color = if (state.status == JarvisStatus.ERROR) AlertCrimson.copy(alpha = 0.9f) else TextIceSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clickable(enabled = state.status == JarvisStatus.ERROR, onClick = onDismissError)
        )

        if (showToggle) {
            Surface(
                onClick = onToggleExpand,
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_core_size_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.coreExpanded) strings.compactCore else strings.expandCore,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextIceMuted
                    )
                    Icon(
                        imageVector = if (state.coreExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextIceMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationFeed(
    state: JarvisUiState,
    strings: JarvisStrings,
    onQuickPromptClick: (String) -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (ChatMessage) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val hasStreamingBubble = state.status == JarvisStatus.PROCESSING
    val totalCount = state.messages.size + if (hasStreamingBubble) 1 else 0

    LaunchedEffect(totalCount, state.streamingText.length) {
        if (totalCount > 0) {
            listState.animateScrollToItem(totalCount - 1)
        }
    }

    if (state.messages.isEmpty() && !hasStreamingBubble) {
        EmptyStatePromptPanel(
            strings = strings,
            onQuickPromptClick = onQuickPromptClick,
            modifier = modifier
        )
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items = state.messages, key = { it.id }) { msg ->
                val isLastError = msg.isError && msg.id == state.messages.lastOrNull()?.id
                MessageBubble(
                    message = msg,
                    strings = strings,
                    isSpeakingThis = state.speakingMessageId == msg.id,
                    onCopy = onCopy,
                    onSpeak = onSpeak,
                    onRetry = if (isLastError) onRetry else null
                )
            }

            if (hasStreamingBubble) {
                item(key = "streaming_assistant_message") {
                    MessageBubble(
                        message = ChatMessage(
                            id = -1L,
                            sender = MessageSender.ASSISTANT,
                            text = state.streamingText.ifBlank { strings.subtitleAnalyzing },
                            isStreaming = true
                        ),
                        strings = strings,
                        isSpeakingThis = false,
                        onCopy = onCopy,
                        onSpeak = onSpeak
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStatePromptPanel(
    strings: JarvisStrings,
    onQuickPromptClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = ArcCyan.copy(alpha = 0.72f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.emptyTitle,
            style = MaterialTheme.typography.titleMedium,
            color = TextIcePrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = strings.emptySubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextIceSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 310.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Column(
            modifier = Modifier.widthIn(max = 340.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            strings.quickPrompts.forEach { prompt ->
                Surface(
                    onClick = { onQuickPromptClick(prompt) },
                    shape = RoundedCornerShape(14.dp),
                    color = HudSurfaceGlass,
                    border = BorderStroke(1.dp, HudBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("quick_prompt_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ArcCyan)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandInputDock(
    inputText: String,
    status: JarvisStatus,
    strings: JarvisStrings,
    accentColor: Color,
    onInputChanged: (String) -> Unit,
    onSendClick: () -> Unit,
    onMicClick: () -> Unit,
    onStopClick: () -> Unit
) {
    val isListening = status == JarvisStatus.LISTENING
    val isBusy = status == JarvisStatus.PROCESSING || status == JarvisStatus.SPEAKING
    val canSend = inputText.isNotBlank() && status != JarvisStatus.PROCESSING

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        listOf(HudSurfaceElevated.copy(alpha = 0.94f), HudSurface.copy(alpha = 0.94f))
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (isListening) ListeningMint.copy(alpha = 0.8f) else HudBorderStrong.copy(alpha = 0.48f),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Microphone Button (48dp touch target)
            Surface(
                onClick = onMicClick,
                shape = CircleShape,
                color = if (isListening) ListeningMint else ArcBlue.copy(alpha = 0.25f),
                border = BorderStroke(
                    1.dp,
                    if (isListening) ListeningMint else ArcCyan.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Close else Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.cd_microphone),
                        tint = if (isListening) VoidBlack else ArcIce,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Text Input
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (inputText.isEmpty()) {
                    Text(
                        text = if (isListening) strings.subtitleListeningHint else strings.inputPlaceholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextIceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChanged,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextIcePrimary),
                    cursorBrush = SolidColor(accentColor),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (canSend) onSendClick()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("message_input")
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Send / Stop Button (48dp touch target)
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val showStop = isBusy && !canSend
                Surface(
                    onClick = {
                        if (showStop) onStopClick() else if (canSend) onSendClick()
                    },
                    enabled = showStop || canSend,
                    shape = CircleShape,
                    color = when {
                        showStop -> AlertSurface
                        canSend -> ArcCyan
                        else -> HudSurfaceElevated
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            showStop -> AlertCrimson.copy(alpha = 0.7f)
                            canSend -> ArcIce
                            else -> HudBorder
                        }
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(if (showStop) "stop_button" else "send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (showStop) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(if (showStop) R.string.cd_stop else R.string.cd_send),
                            tint = when {
                                showStop -> AlertCrimson
                                canSend -> VoidBlack
                                else -> TextIceMuted
                            },
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}
