package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jan.supabase.auth.status.SessionStatus
import com.example.data.local.AppDatabase
import com.example.data.local.AppThemeMode
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.SecureTokenStore
import com.example.data.remote.SupabaseAuthManager
import com.example.data.remote.SupabaseClientProvider
import com.example.data.remote.SupabaseSdkClient
import com.example.data.repository.DebtRepository
import com.example.data.sync.NetworkConnectivityMonitor
import com.example.data.sync.SupabaseSyncEngine
import com.example.ui.navigation.CuentasClarasNavHost
import com.example.ui.theme.CuentasClarasTheme
import com.example.ui.viewmodel.DebtViewModel
import com.example.ui.viewmodel.DebtViewModelFactory

class MainActivity : ComponentActivity() {

    private var connectivityMonitor: NetworkConnectivityMonitor? = null
    private var debtViewModel: DebtViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val preferencesRepository = UserPreferencesRepository(applicationContext)
        val clientProvider = SupabaseClientProvider()
        val sdkClient = SupabaseSdkClient()
        val tokenStore = SecureTokenStore(applicationContext)
        val authManager = SupabaseAuthManager(
            clientProvider = clientProvider,
            tokenStore = tokenStore,
        )

        var syncEngineRef: SupabaseSyncEngine? = null
        val networkMonitor = NetworkConnectivityMonitor(
            context = applicationContext,
            onBecameOnline = { syncEngineRef?.syncIfStale() },
        )
        connectivityMonitor = networkMonitor

        val syncEngine = SupabaseSyncEngine(
            debtDao = database.debtDao(),
            preferencesRepository = preferencesRepository,
            sdkClient = sdkClient,
            isOnlineProvider = { networkMonitor.checkCurrentlyOnline() },
            isOnlineFlow = networkMonitor.isOnline,
        )
        syncEngineRef = syncEngine

        val debtRepository = DebtRepository(
            debtDao = database.debtDao(),
            preferencesRepository = preferencesRepository,
            onLocalMutation = { syncEngine.scheduleDebouncedPush() },
        )

        val factory = DebtViewModelFactory(
            repository = debtRepository,
            preferencesRepository = preferencesRepository,
            authManager = authManager,
            sdkClient = sdkClient,
            syncEngine = syncEngine,
        )
        val viewModel = ViewModelProvider(this, factory)[DebtViewModel::class.java]
        debtViewModel = viewModel

        // Keep native splash screen until auth session & local Room data are ready (no spinner flash)
        val splashStartMillis = System.currentTimeMillis()
        splashScreen.setKeepOnScreenCondition {
            if (System.currentTimeMillis() - splashStartMillis > 2500L) return@setKeepOnScreenCondition false
            val authReady = viewModel.devBypassAuth.value ||
                viewModel.authSessionStatus.value !is SessionStatus.Initializing
            val dataReady = !viewModel.dashboardState.value.isLoading
            !(authReady && dataReady)
        }

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
                onDispose {}
            }

            CuentasClarasTheme(themeMode = themeMode) {
                CuentasClarasNavHost(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        connectivityMonitor?.start()
        debtViewModel?.onAppForeground()
    }

    override fun onStop() {
        debtViewModel?.onAppBackground()
        connectivityMonitor?.stop()
        super.onStop()
    }
}
