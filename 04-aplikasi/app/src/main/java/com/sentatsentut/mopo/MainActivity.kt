package com.sentatsentut.mopo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentatsentut.mopo.data.local.prefs.MopoPreferences
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import com.sentatsentut.mopo.ui.i18n.stringsForLanguage
import com.sentatsentut.mopo.ui.navigation.MopoAppScaffold
import com.sentatsentut.mopo.ui.navigation.MopoRoutes
import com.sentatsentut.mopo.ui.theme.MopoTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as MopoApplication).container

        setContent {
            val prefs by container.preferences.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = MopoPreferences()
            )
            val startRoute by produceState<String?>(initialValue = null, container) {
                val snap = container.preferences.getSnapshot()
                val hasActiveAccount = snap.activeAccountId.isNotBlank() &&
                    container.authRepository.hasLocalAccount(snap.activeAccountId)
                value = when {
                    !hasActiveAccount -> MopoRoutes.AUTH
                    !snap.onboardingCompleted -> MopoRoutes.ONBOARDING
                    else -> MopoRoutes.SOLO
                }
            }

            MopoTheme(themeMode = prefs.themeMode) {
                CompositionLocalProvider(
                    LocalMopoStrings provides stringsForLanguage(prefs.language)
                ) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        val resolvedStart = startRoute
                        if (resolvedStart == null) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else {
                            MopoAppScaffold(
                                appContext = applicationContext,
                                container = container,
                                startDestination = resolvedStart
                            )
                        }
                    }
                }
            }
        }
    }
}
