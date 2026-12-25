package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.jarvisStringsFor
import com.example.domain.model.AppLanguage
import com.example.domain.model.JarvisUiState
import com.example.domain.model.ResponseStyle
import com.example.ui.components.HudBackground
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcIce
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudBorderSubtle
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.HudSurfaceGlass
import com.example.ui.theme.ListeningMint
import com.example.ui.theme.SapphireFill
import com.example.ui.theme.TextIceMuted
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextIceSecondary
import com.example.ui.theme.VoidBlack
import java.util.Locale

@Composable
fun SettingsScreen(
    state: JarvisUiState,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onSpeechRateChanged: (Float) -> Unit,
    onSpeechPitchChanged: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onSelectResponseStyle: (ResponseStyle) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = jarvisStringsFor(state.settings.language)
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = HudSurfaceElevated,
            titleContentColor = TextIcePrimary,
            textContentColor = TextIceSecondary,
            title = { Text(strings.clearDialogTitle, style = MaterialTheme.typography.titleMedium) },
            text = { Text(strings.clearDialogMessage, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = AlertCrimson),
                    modifier = Modifier.testTag("settings_confirm_clear_button")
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

    HudBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = ArcIce
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextIcePrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Language Selection Card
                    HudSettingsCard(
                        icon = Icons.Outlined.Language,
                        title = strings.sectionLanguage
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = state.settings.language == lang
                                Surface(
                                    onClick = { onSelectLanguage(lang) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) SapphireFill else Color.Transparent,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) ArcCyan else HudBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("lang_option_${lang.code}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = ArcCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = lang.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) ArcIce else TextIceSecondary
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.languageHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextIceSecondary
                        )
                    }

                    // 2. Voice & Speech Card
                    HudSettingsCard(
                        icon = Icons.Outlined.GraphicEq,
                        title = strings.sectionVoice
                    ) {
                        SettingSwitchRow(
                            title = strings.autoSpeakTitle,
                            subtitle = strings.autoSpeakSubtitle,
                            checked = state.settings.autoSpeak,
                            onCheckedChange = onToggleAutoSpeak,
                            testTag = "auto_speak_switch"
                        )

                        HorizontalDivider(color = HudBorderSubtle, modifier = Modifier.padding(vertical = 10.dp))

                        SettingSliderRow(
                            label = strings.speechRateTitle,
                            valueText = String.format(Locale.US, "%.2fx", state.settings.speechRate),
                            value = state.settings.speechRate,
                            valueRange = 0.6f..1.6f,
                            onValueChange = onSpeechRateChanged,
                            testTag = "speech_rate_slider"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingSliderRow(
                            label = strings.speechPitchTitle,
                            valueText = String.format(Locale.US, "%.2fx", state.settings.speechPitch),
                            value = state.settings.speechPitch,
                            valueRange = 0.7f..1.4f,
                            onValueChange = onSpeechPitchChanged,
                            testTag = "speech_pitch_slider"
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = onTestVoice,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArcIce),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("test_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.testVoiceButton, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // 3. AI Core Preferences Card
                    HudSettingsCard(
                        icon = Icons.Outlined.Psychology,
                        title = strings.sectionIntelligence
                    ) {
                        Text(
                            text = strings.responseStyleTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextIcePrimary,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val styles = listOf(
                                ResponseStyle.CONCISE to strings.styleConcise,
                                ResponseStyle.BALANCED to strings.styleBalanced,
                                ResponseStyle.DETAILED to strings.styleDetailed
                            )
                            styles.forEach { (style, label) ->
                                val selected = state.settings.responseStyle == style
                                Surface(
                                    onClick = { onSelectResponseStyle(style) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) SapphireFill else Color.Transparent,
                                    border = BorderStroke(1.dp, if (selected) ArcCyan else HudBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("style_option_${style.id}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) ArcIce else TextIceSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = HudBorderSubtle, modifier = Modifier.padding(vertical = 12.dp))

                        SettingSwitchRow(
                            title = strings.hapticTitle,
                            subtitle = strings.hapticSubtitle,
                            checked = state.settings.hapticFeedback,
                            onCheckedChange = onToggleHaptics,
                            testTag = "haptics_switch"
                        )

                        HorizontalDivider(color = HudBorderSubtle, modifier = Modifier.padding(vertical = 12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.clearHistoryTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextIcePrimary
                                )
                                Text(
                                    text = strings.clearHistorySubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextIceSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            TextButton(
                                onClick = { showClearDialog = true },
                                enabled = state.messages.isNotEmpty(),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = AlertCrimson,
                                    disabledContentColor = TextIceMuted
                                ),
                                modifier = Modifier.testTag("settings_clear_history_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.clearHistoryAction, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    // 4. Diagnostics Card
                    HudSettingsCard(
                        icon = Icons.Outlined.Info,
                        title = strings.sectionDiagnostics
                    ) {
                        DiagnosticRow(strings.diagAppName, "JARVIS AI", ArcIce)
                        DiagnosticRow(strings.diagPackage, "com.jarvis.ai", TextIcePrimary)
                        DiagnosticRow(strings.diagEngine, "Firebase AI • Gemini", ArcCyan)
                        DiagnosticRow(strings.diagSecurity, strings.diagSecurityValue, ListeningMint)
                        DiagnosticRow(
                            strings.diagSpeech,
                            if (state.isSpeechAvailable) strings.diagSpeechReady else strings.diagSpeechUnavailable,
                            if (state.isSpeechAvailable) ListeningMint else AlertCrimson
                        )
                        DiagnosticRow(
                            strings.diagTts,
                            if (state.isTtsReady) strings.diagTtsReady else strings.diagTtsInitializing,
                            if (state.isTtsReady) ListeningMint else TextIceSecondary
                        )
                        DiagnosticRow(strings.diagMinSdk, "Android 8.0 (API 26)", TextIcePrimary)
                        DiagnosticRow(strings.diagHistoryCount, state.messages.size.toString(), ArcCyan, showDivider = false)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun HudSettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudSurfaceGlass)
            .border(1.dp, HudBorder, shape)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ArcCyan,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = ArcCyan
            )
        }
        content()
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = TextIcePrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextIceSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoidBlack,
                checkedTrackColor = ArcCyan,
                uncheckedThumbColor = TextIceSecondary,
                uncheckedTrackColor = HudSurfaceElevated,
                uncheckedBorderColor = HudBorder
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = TextIcePrimary)
            Text(text = valueText, style = MaterialTheme.typography.labelLarge, color = ArcCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = ArcIce,
                activeTrackColor = ArcCyan,
                inactiveTrackColor = HudSurfaceElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    valueColor: Color,
    showDivider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextIceSecondary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showDivider) {
            HorizontalDivider(color = HudBorderSubtle)
        }
    }
}
