package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppThemeId
import com.example.data.model.SecurityPreferences
import com.example.data.model.ThemePreferences
import com.example.data.repository.VaultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BackupOperationState {
    data object Idle : BackupOperationState
    data class Running(val progress: Float, val message: String) : BackupOperationState
    data class Success(val message: String) : BackupOperationState
    data class Error(val message: String) : BackupOperationState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val repository = VaultRepository.getInstance(application)

    val themePreferences: StateFlow<ThemePreferences> = repository.preferences.themePreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemePreferences())

    val securityPreferences: StateFlow<SecurityPreferences> = repository.preferences.securityPreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, SecurityPreferences())

    private val _isAuthChecked = MutableStateFlow(false)
    val isAuthChecked: StateFlow<Boolean> = _isAuthChecked.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _lockError = MutableStateFlow<String?>(null)
    val lockError: StateFlow<String?> = _lockError.asStateFlow()

    private val _backupState = MutableStateFlow<BackupOperationState>(BackupOperationState.Idle)
    val backupState: StateFlow<BackupOperationState> = _backupState.asStateFlow()

    init {
        viewModelScope.launch {
            val sec = repository.preferences.securityPreferences.first()
            _isUnlocked.value = !sec.lockEnabled
            _isAuthChecked.value = true
        }
    }

    fun verifyAndUnlock(password: String) {
        viewModelScope.launch {
            _lockError.value = null
            if (password.isEmpty()) {
                _lockError.value = "أدخل كلمة المرور"
                return@launch
            }
            val valid = repository.preferences.verifyPassword(password)
            if (valid) {
                _isUnlocked.value = true
            } else {
                _lockError.value = "كلمة المرور غير صحيحة"
            }
        }
    }

    fun unlockWithBiometric() {
        _lockError.value = null
        _isUnlocked.value = true
    }

    fun clearLockError() {
        _lockError.value = null
    }

    fun setTheme(themeId: AppThemeId) {
        viewModelScope.launch { repository.preferences.setThemeId(themeId) }
    }

    fun setCustomSeedColor(argb: Long) {
        viewModelScope.launch { repository.preferences.setCustomSeedColor(argb) }
    }

    fun setCustomIsDark(isDark: Boolean) {
        viewModelScope.launch { repository.preferences.setCustomIsDark(isDark) }
    }

    fun setPasswordAndEnableLock(password: String, enableBiometric: Boolean) {
        viewModelScope.launch {
            repository.preferences.setPasswordAndEnableLock(password, enableBiometric)
            _isUnlocked.value = true
        }
    }

    fun toggleLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setLockEnabled(enabled)
        }
    }

    fun toggleBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setBiometricEnabled(enabled)
        }
    }

    fun removePasswordLock() {
        viewModelScope.launch {
            repository.preferences.clearPasswordAndDisableLock()
            _isUnlocked.value = true
        }
    }

    fun exportAllBackup(uri: Uri, password: String) {
        viewModelScope.launch {
            _backupState.value = BackupOperationState.Running(0f, "جاري تشفير وحفظ النسخة...")
            try {
                repository.exportAllBackup(uri, password) { progress ->
                    _backupState.value = BackupOperationState.Running(progress, "جاري تشفير وحفظ النسخة...")
                }
                _backupState.value = BackupOperationState.Success("تم تصدير النسخة المشفرة بنجاح")
            } catch (e: Exception) {
                _backupState.value = BackupOperationState.Error(e.message ?: "تعذر تصدير النسخة")
            }
        }
    }

    fun exportSingleConversationBackup(conversationId: String, uri: Uri, password: String) {
        viewModelScope.launch {
            _backupState.value = BackupOperationState.Running(0f, "جاري تصدير المحادثة المشفرة...")
            try {
                repository.exportSingleConversationBackup(conversationId, uri, password) { progress ->
                    _backupState.value = BackupOperationState.Running(progress, "جاري تصدير المحادثة المشفرة...")
                }
                _backupState.value = BackupOperationState.Success("تم تصدير المحادثة بنجاح")
            } catch (e: Exception) {
                _backupState.value = BackupOperationState.Error(e.message ?: "تعذر تصدير المحادثة")
            }
        }
    }

    fun restoreBackup(uri: Uri, password: String) {
        viewModelScope.launch {
            _backupState.value = BackupOperationState.Running(0.25f, "جاري فك التشفير والاستعادة...")
            try {
                val count = repository.restoreEncryptedBackup(uri, password)
                _backupState.value = BackupOperationState.Success("تمت استعادة $count محادثة مع وسائطها")
            } catch (_: javax.crypto.AEADBadTagException) {
                _backupState.value = BackupOperationState.Error("كلمة المرور غير صحيحة أو الملف تالف")
            } catch (e: Exception) {
                val msg = if (e.cause is javax.crypto.AEADBadTagException) {
                    "كلمة المرور غير صحيحة أو الملف تالف"
                } else {
                    e.message ?: "فشلت استعادة النسخة"
                }
                _backupState.value = BackupOperationState.Error(msg)
            }
        }
    }

    fun clearBackupState() {
        _backupState.value = BackupOperationState.Idle
    }
}
