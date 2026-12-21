package com.ivy.wallet

import android.content.Intent
import androidx.biometric.BiometricPrompt
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivy.base.legacy.SharedPrefs
import com.ivy.base.legacy.Theme
import com.ivy.base.legacy.stringRes
import com.ivy.base.model.TransactionType
import com.ivy.data.db.dao.read.SettingsDao
import com.ivy.wallet.migrations.MigrationsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
    private val sharedPrefs: SharedPrefs,
    private val migrationsManager: MigrationsManager,
) : ViewModel() {

    companion object {
        const val EXTRA_ADD_TRANSACTION_TYPE = "add_transaction_type_extra"
        const val USER_INACTIVITY_TIME_LIMIT = 60
    }

    private var appLockEnabled = false

    private val _appLocked = MutableStateFlow<Boolean?>(null)
    val appLocked: StateFlow<Boolean?> = _appLocked.asStateFlow()

    private val _theme = MutableStateFlow(Theme.AUTO)
    val theme: StateFlow<Theme> = _theme.asStateFlow()

    private val _initialTransactionType = MutableStateFlow<TransactionType?>(null)
    val initialTransactionType: StateFlow<TransactionType?> = _initialTransactionType.asStateFlow()

    fun start(intent: Intent) {
        viewModelScope.launch {
            val savedTheme = withContext(Dispatchers.IO) {
                settingsDao.findAll().firstOrNull()?.theme ?: Theme.AUTO
            }
            _theme.value = savedTheme
            appLockEnabled = sharedPrefs.getBoolean(SharedPrefs.APP_LOCK_ENABLED, false)
            _appLocked.value = appLockEnabled
            _initialTransactionType.value = extractTransactionType(intent)
        }

        viewModelScope.launch {
            migrationsManager.executeMigrations()
        }
    }

    fun consumeInitialTransactionType() {
        _initialTransactionType.value = null
    }

    private fun extractTransactionType(intent: Intent): TransactionType? {
        return try {
            @Suppress("DEPRECATION")
            (intent.getSerializableExtra(EXTRA_ADD_TRANSACTION_TYPE) as? TransactionType)
                ?: intent.getStringExtra(EXTRA_ADD_TRANSACTION_TYPE)?.let(TransactionType::valueOf)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun handleBiometricAuthResult(
        onAuthSuccess: () -> Unit = {}
    ): BiometricPrompt.AuthenticationCallback {
        return object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                Timber.d(stringRes(R.string.authentication_succeeded))
                unlockApp()
                onAuthSuccess()
            }

            override fun onAuthenticationFailed() {
                Timber.d(stringRes(R.string.authentication_failed))
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = Unit
        }
    }

    fun isAppLockEnabled(): Boolean = appLockEnabled

    fun isAppLocked(): Boolean = appLocked.value ?: true

    fun lockApp() {
        _appLocked.value = true
    }

    fun unlockApp() {
        _appLocked.value = false
    }

    private val userInactiveTime = AtomicLong(0)
    private var userInactiveJob: Job? = null

    fun startUserInactiveTimeCounter() {
        if (userInactiveJob != null && userInactiveJob!!.isActive) return

        userInactiveJob = viewModelScope.launch(Dispatchers.IO) {
            while (userInactiveTime.get() < USER_INACTIVITY_TIME_LIMIT &&
                userInactiveJob != null && userInactiveJob?.isCancelled == false
            ) {
                delay(1000)
                userInactiveTime.incrementAndGet()
            }
            if (!isAppLocked()) {
                lockApp()
            }
            cancel()
        }
    }

    fun checkUserInactiveTimeStatus() {
        if (userInactiveTime.get() < USER_INACTIVITY_TIME_LIMIT) {
            if (userInactiveJob != null && userInactiveJob?.isCancelled == false) {
                userInactiveJob?.cancel()
                userInactiveTime.set(0)
            }
        }
    }
}
