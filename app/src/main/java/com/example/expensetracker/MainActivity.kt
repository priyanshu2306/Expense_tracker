package com.example.expensetracker

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.expensetracker.data.preferences.ThemeMode
import com.example.expensetracker.ui.navigation.AppNavHost
import com.example.expensetracker.ui.theme.AmoledBg
import com.example.expensetracker.ui.theme.BeigeBg
import com.example.expensetracker.ui.theme.DarkBg
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.theme.ExpenseTrackerTheme
import com.example.expensetracker.ui.viewmodel.MainViewModel

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val initialTheme = (application as ExpenseTrackerApp)
            .preferencesRepository
            .getInitialThemePreferences()
            .themeMode
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isInitialDark = when (initialTheme) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.AMOLED -> true
            ThemeMode.SYSTEM -> systemDark
        }
        val initialBg = when (initialTheme) {
            ThemeMode.AMOLED -> AmoledBg
            ThemeMode.DARK -> DarkBg
            ThemeMode.LIGHT -> BeigeBg
            ThemeMode.SYSTEM -> if (systemDark) DarkBg else BeigeBg
        }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(initialBg.toArgb()))
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isInitialDark
            isAppearanceLightNavigationBars = !isInitialDark
        }
        setContent {
            val viewModel: MainViewModel = viewModel()
            val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
            val isUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()

            ExpenseTrackerTheme(themeMode = prefs.themeMode) {
                if (prefs.biometricLockEnabled && !isUnlocked) {
                    AppLockScreen(
                        activity = this,
                        onUnlocked = { viewModel.setAppUnlocked(true) }
                    )
                } else {
                    AppNavHost(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun AppLockScreen(
    activity: FragmentActivity,
    onUnlocked: () -> Unit
) {
    val colors = ExpenseTheme.colors
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun launchPrompt() {
        val manager = BiometricManager.from(activity)
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        }
        val canAuth = manager.canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            onUnlocked()
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    errorMessage = null
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    errorMessage = errString.toString()
                }

                override fun onAuthenticationFailed() {
                    errorMessage = "Authentication failed. Please try again."
                }
            }
        )

        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Expense Tracker")
            .setSubtitle("Confirm your identity to access your finances")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            infoBuilder.setAllowedAuthenticators(authenticators)
        } else {
            infoBuilder.setNegativeButtonText("Cancel")
        }

        prompt.authenticate(infoBuilder.build())
    }

    LaunchedEffect(Unit) {
        launchPrompt()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Expense Tracker Locked",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            errorMessage ?: "Verify your fingerprint, face, or device PIN.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { launchPrompt() },
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Unlock")
        }
    }
}