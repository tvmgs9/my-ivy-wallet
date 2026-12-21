package com.ivy.wallet

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import com.ivy.IvyWalletShell
import com.ivy.base.legacy.Theme
import com.ivy.domain.RootScreen
import com.ivy.wallet.ui.WalletViewModel
import com.ivy.wallet.ui.applocked.AppLockedScreen
import com.ivy.wallet.ui.i18n.LocalAppLanguage
import com.ivy.wallet.ui.i18n.LocalAppStrings
import com.ivy.wallet.ui.i18n.stringsFor
import com.ivy.wallet.ui.theme.MonefyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class RootActivity : AppCompatActivity(), RootScreen {
    private val rootViewModel: RootViewModel by viewModels()
    private val walletViewModel: WalletViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val isSystemDark = isSystemInDarkTheme()
            val walletState by walletViewModel.uiState.collectAsState()
            val appLocked by rootViewModel.appLocked.collectAsState()
            val initialTxType by rootViewModel.initialTransactionType.collectAsState()

            LaunchedEffect(Unit) {
                rootViewModel.start(intent)
            }

            val dark = when (walletState.theme) {
                Theme.LIGHT -> false
                Theme.DARK, Theme.AMOLED_DARK -> true
                Theme.AUTO -> isSystemDark
            }
            val layoutDirection = if (walletState.language.isRtl) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            MonefyTheme(
                dark = dark,
                isTrueBlack = walletState.theme == Theme.AMOLED_DARK,
            ) {
                CompositionLocalProvider(
                    LocalAppLanguage provides walletState.language,
                    LocalAppStrings provides stringsFor(walletState.language),
                    LocalLayoutDirection provides layoutDirection,
                ) {
                    when (appLocked) {
                        null -> Unit
                        true -> AppLockedScreen(
                            onShowOSBiometricsModal = {
                                authenticateWithOSBiometricsModal(
                                    rootViewModel.handleBiometricAuthResult()
                                )
                            },
                            onContinueWithoutAuthentication = {
                                rootViewModel.unlockApp()
                            },
                        )
                        false -> IvyWalletShell(
                            viewModel = walletViewModel,
                            initialTransactionType = initialTxType,
                            onConsumeInitialTransactionType = rootViewModel::consumeInitialTransactionType,
                            onOpenUrl = ::openUrlInBrowser,
                        )
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (rootViewModel.isAppLockEnabled() && !hasFocus) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onResume() {
        super.onResume()
        if (rootViewModel.isAppLockEnabled()) {
            rootViewModel.checkUserInactiveTimeStatus()
        }
    }

    override fun onPause() {
        super.onPause()
        if (rootViewModel.isAppLockEnabled()) {
            rootViewModel.startUserInactiveTimeCounter()
        }
    }

    private fun authenticateWithOSBiometricsModal(
        biometricPromptCallback: BiometricPrompt.AuthenticationCallback
    ) {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(this, executor, biometricPromptCallback)
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.authentication_required))
            .setSubtitle(getString(R.string.authentication_required_description))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .setConfirmationRequired(false)
            .build()
        biometricPrompt.authenticate(promptInfo)
    }

    override fun openUrlInBrowser(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, "No browser app found. Visit manually: $url", Toast.LENGTH_LONG).show()
        }
    }

    override fun shareIvyWallet() {
        val share = Intent.createChooser(
            Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, "https://github.com/Ivy-Apps/ivy-wallet")
                type = "text/plain"
            },
            null,
        )
        startActivity(share)
    }

    override fun openGooglePlayAppPage(appId: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$appId")))
        } catch (_: ActivityNotFoundException) {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$appId"),
                )
            )
        }
    }

    override fun shareCSVFile(fileUri: Uri) {
        val intent = Intent.createChooser(
            Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_STREAM, fileUri)
                type = "text/csv"
            },
            null,
        )
        startActivity(intent)
    }

    override fun shareZipFile(fileUri: Uri) {
        val intent = Intent.createChooser(
            Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_STREAM, fileUri)
                type = "application/zip"
            },
            null,
        )
        startActivity(intent)
    }

    override val isDebug: Boolean
        get() = BuildConfig.DEBUG
    override val buildVersionName: String
        get() = BuildConfig.VERSION_NAME
    override val buildVersionCode: Int
        get() = BuildConfig.VERSION_CODE

    override fun reviewIvyWallet(dismissReviewCard: Boolean) {
        openGooglePlayAppPage(packageName)
    }

    override fun <T> pinWidget(widget: Class<T>) = Unit
}
