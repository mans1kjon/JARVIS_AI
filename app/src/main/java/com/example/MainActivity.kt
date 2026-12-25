package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.configureAppCheck
import com.example.di.AppContainer
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppScreen
import com.example.ui.screens.JarvisHomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.JarvisTheme
import com.example.ui.viewmodel.JarvisViewModel

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: AppContainer
    private lateinit var viewModel: JarvisViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or AI calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        appContainer = AppContainer(applicationContext)
        viewModel = ViewModelProvider(
            this,
            JarvisViewModel.Factory(
                jarvisRepository = appContainer.jarvisRepository,
                settingsRepository = appContainer.settingsRepository,
                voiceManager = appContainer.voiceManager
            )
        )[JarvisViewModel::class.java]

        setContent {
            JarvisTheme {
                JarvisApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun JarvisApp(viewModel: JarvisViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = uiState.currentScreen,
        transitionSpec = {
            if (targetState == AppScreen.SETTINGS) {
                (slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(220))) togetherWith
                    fadeOut(tween(180))
            } else {
                fadeIn(tween(220)) togetherWith
                    (slideOutHorizontally(tween(240)) { it / 4 } + fadeOut(tween(180)))
            }
        },
        label = "screenTransition"
    ) { screen ->
        when (screen) {
            AppScreen.HOME -> JarvisHomeScreen(
                state = uiState,
                onInputChanged = viewModel::onInputTextChanged,
                onSendClick = viewModel::sendCurrentInput,
                onQuickPromptClick = viewModel::sendMessage,
                onToggleListening = viewModel::toggleListening,
                onMicPermissionDenied = viewModel::onMicPermissionDenied,
                onStopAction = viewModel::stopActiveAction,
                onRetry = viewModel::retryLastPrompt,
                onDismissError = viewModel::dismissErrorStatus,
                onSpeakMessage = viewModel::speakMessage,
                onToggleAutoSpeak = {
                    viewModel.setAutoSpeak(!uiState.settings.autoSpeak)
                },
                onSwitchLanguage = {
                    val next = if (uiState.settings.language == AppLanguage.ENGLISH) {
                        AppLanguage.RUSSIAN
                    } else {
                        AppLanguage.ENGLISH
                    }
                    viewModel.setLanguage(next)
                },
                onClearHistory = viewModel::clearHistory,
                onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                onToggleCoreExpanded = viewModel::toggleCoreExpanded
            )

            AppScreen.SETTINGS -> SettingsScreen(
                state = uiState,
                onBack = { viewModel.navigateTo(AppScreen.HOME) },
                onSelectLanguage = viewModel::setLanguage,
                onToggleAutoSpeak = viewModel::setAutoSpeak,
                onSpeechRateChanged = viewModel::setSpeechRate,
                onSpeechPitchChanged = viewModel::setSpeechPitch,
                onTestVoice = viewModel::testVoice,
                onSelectResponseStyle = viewModel::setResponseStyle,
                onToggleHaptics = viewModel::setHapticFeedback,
                onClearHistory = viewModel::clearHistory
            )
        }
    }
}
