package com.example.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.brandicons.BrandIconRegistry
import com.example.crypto.CompetitorBackupImporter
import com.example.crypto.MigrationPayloadDecoder
import com.example.crypto.MigrationPayloadEncoder
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.model.TrashedAccount
import com.example.security.SecurityPreferences
import com.example.data.AccountIconBitmapCache
import com.example.data.AccountIconStore
import com.example.data.AccountsStore
import com.example.data.FolderValidationResult
import com.example.data.OnyxFolder
import com.example.data.PinFoldersMerger
import com.example.data.PinFoldersState
import com.example.data.PinFoldersStore
import com.example.data.ProfileStore
import com.example.data.TogglePinResult
import com.example.data.TrashStore
import com.example.vault.BackupHealthTracker
import com.example.vault.OnyxVault
import com.example.vault.VaultFolderManager
import com.example.widget.WidgetAccountsResolver
import com.example.widget.WidgetSelectionStore
import com.example.widget.WidgetUpdateDispatcher
import android.net.Uri
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed class OnyxScreen {
    object Main : OnyxScreen()
    object Lock : OnyxScreen()
    data class CodeDetail(val accountId: String) : OnyxScreen()
    object Search : OnyxScreen()
    object EmptyState : OnyxScreen()
    object QrScanner : OnyxScreen()
    object MigrationScanner : OnyxScreen()
    object ManualEntry : OnyxScreen()
    data class EditAccount(val accountId: String) : OnyxScreen()
    object Licenses : OnyxScreen()
    object Settings : OnyxScreen()
    object Trash : OnyxScreen()
    data class TrashDetail(val accountId: String) : OnyxScreen()
    object Profile : OnyxScreen()
    object BackupSync : OnyxScreen()
    object Welcome : OnyxScreen()
    object TotpExplanation : OnyxScreen()
    object AddFirstCode : OnyxScreen()
}

class OnyxViewModel(application: Application) : AndroidViewModel(application) {

    private val securityPrefs = SecurityPreferences(application)
    private val accountsStore = AccountsStore(application)
    private val trashStore = TrashStore(application)
    private val pinFoldersStore = PinFoldersStore(application)
    private val profileStore = ProfileStore(application)
    private val accountIconStore = AccountIconStore(application)
    private val backupHealthTracker = BackupHealthTracker(application)
    val vaultFolders = VaultFolderManager(application)
    private val widgetSelectionStore = WidgetSelectionStore(application)

    private val _accounts = MutableStateFlow<List<OnyxAccount>>(emptyList())
    val accounts: StateFlow<List<OnyxAccount>> = _accounts.asStateFlow()

    private val _pinFoldersState = MutableStateFlow(PinFoldersState())
    val pinFoldersState: StateFlow<PinFoldersState> = _pinFoldersState.asStateFlow()

    // Active folder filter is transient per session (always starts at null = "الكل").
    private val _activeFolderId = MutableStateFlow<String?>(null)
    val activeFolderId: StateFlow<String?> = _activeFolderId.asStateFlow()

    private val _isReorderMode = MutableStateFlow(false)
    val isReorderMode: StateFlow<Boolean> = _isReorderMode.asStateFlow()

    private val _mainToastMessage = MutableStateFlow<String?>(null)
    val mainToastMessage: StateFlow<String?> = _mainToastMessage.asStateFlow()

    private val _trashedAccounts = MutableStateFlow<List<TrashedAccount>>(emptyList())
    val trashedAccounts: StateFlow<List<TrashedAccount>> = _trashedAccounts.asStateFlow()

    private val _widgetSelectedAccountIds = MutableStateFlow(widgetSelectionStore.getSelectedAccountIds())
    val widgetSelectedAccountIds: StateFlow<List<String>> = _widgetSelectedAccountIds.asStateFlow()

    private val _profileName = MutableStateFlow(profileStore.loadDisplayName())
    val profileName: StateFlow<String> = _profileName.asStateFlow()

    private val _profileAvatarPath = MutableStateFlow(profileStore.loadAvatarFile()?.absolutePath)
    val profileAvatarPath: StateFlow<String?> = _profileAvatarPath.asStateFlow()

    private val _profileAvatarVersion = MutableStateFlow(0)
    val profileAvatarVersion: StateFlow<Int> = _profileAvatarVersion.asStateFlow()

    private val _backupHealth = MutableStateFlow(backupHealthTracker.evaluate(emptyList()))
    val backupHealth: StateFlow<BackupHealthTracker.Status> = _backupHealth.asStateFlow()

    // Start order: first launch -> onboarding; locked -> Lock; otherwise Main.
    private val _currentScreen = MutableStateFlow<OnyxScreen>(
        when {
            securityPrefs.isFirstLaunch -> OnyxScreen.Welcome
            securityPrefs.biometricEnabled -> OnyxScreen.Lock
            else -> OnyxScreen.Main
        }
    )
    val currentScreen: StateFlow<OnyxScreen> = _currentScreen.asStateFlow()

    private val _isAddSheetVisible = MutableStateFlow(false)
    val isAddSheetVisible: StateFlow<Boolean> = _isAddSheetVisible.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentTimeSeconds = MutableStateFlow(System.currentTimeMillis() / 1000L)
    val currentTimeSeconds: StateFlow<Long> = _currentTimeSeconds.asStateFlow()

    // Settings - Android Biometric (persisted)
    private val _biometricEnabled = MutableStateFlow(securityPrefs.biometricEnabled)
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()


    private val _autoLockOption = MutableStateFlow(securityPrefs.autoLockOption)
    val autoLockOption: StateFlow<String> = _autoLockOption.asStateFlow()

    private val _hideCodesWhenLocked = MutableStateFlow(securityPrefs.hideCodesWhenLocked)
    val hideCodesWhenLocked: StateFlow<Boolean> = _hideCodesWhenLocked.asStateFlow()

    private val _copiedCodeId = MutableStateFlow<String?>(null)
    val copiedCodeId: StateFlow<String?> = _copiedCodeId.asStateFlow()

    private val storeMutex = Mutex()
    @Volatile
    private var hasLocalAccountMutation = false
    @Volatile
    private var hasLocalPinFoldersMutation = false

    private val _isAccountsLoading = MutableStateFlow(true)
    val isAccountsLoading: StateFlow<Boolean> = _isAccountsLoading.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    storeMutex.withLock { accountsStore.load() }
                }.onFailure {
                    Log.e("OnyxViewModel", "Failed to load accounts from encrypted store", it)
                }.getOrDefault(emptyList()).map { account ->
                    val path = account.customIconPath
                    if (!path.isNullOrBlank() && !File(path).exists()) {
                        account.copy(customIconPath = null)
                    } else {
                        if (!path.isNullOrBlank()) {
                            AccountIconBitmapCache.loadOrGet(path, account.customIconVersion)
                        }
                        account
                    }
                }
            }
            val loadedTrash = withContext(Dispatchers.IO) {
                runCatching {
                    storeMutex.withLock { trashStore.loadActive() }
                }.onFailure {
                    Log.e("OnyxViewModel", "Failed to load trashed accounts from encrypted store", it)
                }.getOrDefault(emptyList()).map { trashed ->
                    val path = trashed.account.customIconPath
                    if (!path.isNullOrBlank() && !File(path).exists()) {
                        trashed.copy(account = trashed.account.copy(customIconPath = null))
                    } else {
                        if (!path.isNullOrBlank()) {
                            AccountIconBitmapCache.loadOrGet(path, trashed.account.customIconVersion)
                        }
                        trashed
                    }
                }
            }
            val loadedPinFolders = withContext(Dispatchers.IO) {
                runCatching {
                    storeMutex.withLock { pinFoldersStore.load() }
                }.onFailure {
                    Log.e("OnyxViewModel", "Failed to load pin/folders metadata", it)
                }.getOrDefault(PinFoldersState())
            }
            if (!hasLocalAccountMutation) {
                _accounts.value = loaded
                _trashedAccounts.value = loadedTrash
            } else {
                if (loaded.isNotEmpty()) {
                    val merged = (_accounts.value + loaded).distinctBy { it.id }
                    _accounts.value = merged
                    withContext(Dispatchers.IO) {
                        runCatching {
                            storeMutex.withLock { accountsStore.save(merged) }
                        }.onFailure {
                            Log.e("OnyxViewModel", "Failed to save merged accounts", it)
                        }
                    }
                }
                if (loadedTrash.isNotEmpty() && _trashedAccounts.value.isEmpty()) {
                    _trashedAccounts.value = loadedTrash
                }
            }
            if (!hasLocalPinFoldersMutation) {
                _pinFoldersState.value = loadedPinFolders
            }
            _isAccountsLoading.value = false
            syncWidgetsWithAccounts(_accounts.value, pruneMissing = true)
            refreshBackupHealth()
            if (backupHealthTracker.shouldRunScheduledBackup(_accounts.value)) {
                runAutoBackup(force = false)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                _currentTimeSeconds.value = System.currentTimeMillis() / 1000L
                delay(500)
            }
        }
    }

    private fun refreshBackupHealth(accountsSnapshot: List<OnyxAccount> = _accounts.value) {
        _backupHealth.value = backupHealthTracker.evaluate(accountsSnapshot)
    }

    private fun persistAccountsAsync(snapshot: List<OnyxAccount>) {
        syncWidgetsWithAccounts(snapshot, pruneMissing = true)
        refreshBackupHealth(snapshot)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                storeMutex.withLock {
                    accountsStore.save(snapshot)
                }
            }.onFailure {
                Log.e("OnyxViewModel", "Failed to persist accounts", it)
            }
        }
        if (snapshot.isNotEmpty() && backupHealthTracker.autoBackupEnabled) {
            runAutoBackup(force = false)
        }
    }

    private fun persistTrashAsync(snapshot: List<TrashedAccount>) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                storeMutex.withLock {
                    trashStore.save(snapshot)
                }
            }.onFailure {
                Log.e("OnyxViewModel", "Failed to persist trash", it)
            }
        }
    }

    private fun persistPinFoldersAsync(snapshot: PinFoldersState) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                storeMutex.withLock {
                    pinFoldersStore.save(snapshot)
                }
            }.onFailure {
                Log.e("OnyxViewModel", "Failed to persist pin/folders metadata", it)
            }
        }
    }

    private var mainToastJob: Job? = null

    fun showMainToast(message: String) {
        _copiedCodeId.value = null
        _mainToastMessage.value = message
        mainToastJob?.cancel()
        mainToastJob = viewModelScope.launch {
            delay(1800)
            if (_mainToastMessage.value == message) {
                _mainToastMessage.value = null
            }
        }
    }

    fun setActiveFolder(folderId: String?) {
        val valid = if (folderId == null) {
            null
        } else {
            folderId.takeIf { id -> _pinFoldersState.value.folders.any { it.id == id } }
        }
        _activeFolderId.value = valid
    }

    fun setReorderMode(enabled: Boolean) {
        _isReorderMode.value = enabled
        if (enabled) {
            _searchQuery.value = ""
        }
    }

    fun createFolder(rawName: String): FolderValidationResult {
        val app = getApplication<Application>()
        val current = _pinFoldersState.value
        val result = PinFoldersMerger.validateFolderName(rawName, current.folders)
        if (result is FolderValidationResult.Valid) {
            hasLocalPinFoldersMutation = true
            val (updated, created) = PinFoldersMerger.createFolder(current, result.normalizedName)
            _pinFoldersState.value = updated
            _activeFolderId.value = created.id
            persistPinFoldersAsync(updated)
            showMainToast(app.getString(R.string.pf_new_folder_created_toast, created.name))
        }
        return result
    }

    fun togglePinAccount(accountId: String) {
        val app = getApplication<Application>()
        val activeIds = _accounts.value.map { it.id }.toSet()
        if (accountId !in activeIds) return
        hasLocalPinFoldersMutation = true
        when (val res = PinFoldersMerger.togglePin(_pinFoldersState.value, accountId, activeIds)) {
            is TogglePinResult.Pinned -> {
                _pinFoldersState.value = res.state
                persistPinFoldersAsync(res.state)
                showMainToast(app.getString(R.string.pf_pinned_toast))
            }
            is TogglePinResult.Unpinned -> {
                _pinFoldersState.value = res.state
                persistPinFoldersAsync(res.state)
                showMainToast(app.getString(R.string.pf_unpinned_toast))
            }
            is TogglePinResult.LimitReached -> {
                showMainToast(app.getString(R.string.pf_pinned_limit_toast))
            }
        }
    }

    fun moveAccountToFolder(accountId: String, folderId: String?) {
        val app = getApplication<Application>()
        val current = _pinFoldersState.value
        hasLocalPinFoldersMutation = true
        val updated = PinFoldersMerger.moveToFolder(current, accountId, folderId)
        _pinFoldersState.value = updated
        persistPinFoldersAsync(updated)
        if (folderId != null) {
            val folderName = updated.folders.firstOrNull { it.id == folderId }?.name
            if (folderName != null) {
                showMainToast(app.getString(R.string.pf_moved_to_folder_toast, folderName))
            }
        }
    }

    fun commitAccountReorder(
        reorderedPinnedIds: List<String>,
        reorderedRegularIds: List<String>
    ) {
        hasLocalPinFoldersMutation = true
        val updated = PinFoldersMerger.applyViewReorder(
            accounts = _accounts.value,
            state = _pinFoldersState.value,
            reorderedPinnedIds = reorderedPinnedIds,
            reorderedRegularIds = reorderedRegularIds
        )
        _pinFoldersState.value = updated
        persistPinFoldersAsync(updated)
    }

    fun navigateTo(screen: OnyxScreen) {
        if (screen !is OnyxScreen.Main) {
            _isReorderMode.value = false
        }
        _currentScreen.value = screen
    }

    fun showAddSheet() { _isAddSheetVisible.value = true }
    fun hideAddSheet() { _isAddSheetVisible.value = false }
    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun clearSearchQuery() { _searchQuery.value = "" }

    /** Call ONLY after the system BiometricPrompt succeeded; persists the new state. */
    fun toggleBiometric(enabled: Boolean) {
        _biometricEnabled.value = enabled
        securityPrefs.biometricEnabled = enabled
    }

    fun setAutoLockOption(option: String) {
        _autoLockOption.value = option
        securityPrefs.autoLockOption = option
    }

    fun toggleHideCodes(hide: Boolean) {
        _hideCodesWhenLocked.value = hide
        securityPrefs.hideCodesWhenLocked = hide
    }

    /** Called when the onboarding flow ends (finished or skipped). */
    fun completeOnboarding(next: OnyxScreen = OnyxScreen.Main) {
        securityPrefs.isFirstLaunch = false
        _currentScreen.value = if (next == OnyxScreen.Main && _biometricEnabled.value) OnyxScreen.Lock else next
    }

    /** One-shot user-facing error (e.g. invalid QR); UI shows it and calls [clearUserMessage]. */
    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()
    fun showUserMessage(message: String) { _userMessage.value = message }
    fun clearUserMessage() { _userMessage.value = null }

    /** Codes are masked on the main list when the setting is on; a tap reveals one card. */
    private val _revealedCodeId = MutableStateFlow<String?>(null)
    val revealedCodeId: StateFlow<String?> = _revealedCodeId.asStateFlow()
    fun revealCode(accountId: String) {
        _revealedCodeId.value = accountId
        viewModelScope.launch {
            delay(10_000)
            if (_revealedCodeId.value == accountId) _revealedCodeId.value = null
        }
    }

    // ---- Lock lifecycle -------------------------------------------------------------------

    private var backgroundedAt: Long = -1L

    fun unlock() {
        backgroundedAt = -1L
        _currentScreen.value = OnyxScreen.Main
    }

    /** Called ONLY after biometric verification and single-use Quick Tile token consumption. */
    fun unlockToWidgetDetail(accountId: String) {
        backgroundedAt = -1L
        securityPrefs.isFirstLaunch = false
        _currentScreen.value = OnyxScreen.CodeDetail(accountId)
    }

    fun lock() {
        if (_biometricEnabled.value) _currentScreen.value = OnyxScreen.Lock
    }

    /**
     * Set right before we hand control to a system picker (folder / file chooser) launched by us.
     * That round-trip stops/starts the Activity exactly like leaving the app, which would otherwise
     * trigger auto-lock, dispose the screen that launched the picker and drop its result.
     */
    private var systemPickerInFlight = false
    fun onSystemPickerLaunched() { systemPickerInFlight = true }

    /** Activity.onStop: remember when we left. */
    fun onAppBackgrounded() {
        if (systemPickerInFlight) return
        if (_biometricEnabled.value) backgroundedAt = SystemClock.elapsedRealtime()
    }

    /** Activity.onStart: re-lock if the configured grace period has elapsed, prune expired trash, and run scheduled backup if due. */
    fun onAppForegrounded() {
        val now = System.currentTimeMillis()
        val currentTrash = _trashedAccounts.value
        val expiredTrash = currentTrash.filter { it.isExpired(now) }
        val activeTrash = currentTrash.filterNot { it.isExpired(now) }
        if (activeTrash.size != currentTrash.size) {
            _trashedAccounts.value = activeTrash
            persistTrashAsync(activeTrash)
            if (expiredTrash.isNotEmpty()) {
                hasLocalPinFoldersMutation = true
                var meta = _pinFoldersState.value
                expiredTrash.forEach { expired ->
                    meta = PinFoldersMerger.removeAccountPermanently(meta, expired.account.id)
                }
                _pinFoldersState.value = meta
                persistPinFoldersAsync(meta)
                viewModelScope.launch(Dispatchers.IO) {
                    expiredTrash.forEach { expired ->
                        accountIconStore.deleteIcon(expired.account.id, expired.account.customIconPath)
                    }
                }
            }
        }
        if (backupHealthTracker.shouldRunScheduledBackup(_accounts.value)) {
            runAutoBackup(force = false)
        }
        if (systemPickerInFlight) { systemPickerInFlight = false; return }
        if (!_biometricEnabled.value || backgroundedAt < 0L) return
        val elapsed = SystemClock.elapsedRealtime() - backgroundedAt
        backgroundedAt = -1L
        if (elapsed >= SecurityPreferences.autoLockMillis(_autoLockOption.value)) {
            _currentScreen.value = OnyxScreen.Lock
        }
    }

    // ---- Local Profile Customization -------------------------------------------------------

    fun updateProfileName(name: String) {
        val trimmed = name.trim()
        profileStore.saveDisplayName(trimmed)
        _profileName.value = trimmed
    }

    fun updateProfileAvatar(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { profileStore.saveAvatarFromUri(uri) }
            if (saved != null) {
                _profileAvatarPath.value = saved.absolutePath
                _profileAvatarVersion.value = _profileAvatarVersion.value + 1
                showUserMessage(app.getString(R.string.profile_saved_toast))
            } else {
                showUserMessage(app.getString(R.string.profile_avatar_error))
            }
        }
    }

    fun removeProfileAvatar() {
        profileStore.removeAvatar()
        _profileAvatarPath.value = null
        _profileAvatarVersion.value = _profileAvatarVersion.value + 1
    }

    // ---- Per-Account Avatar & Brand Icon Customization -------------------------------------

    fun setAccountCustomIcon(accountId: String, uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val existing = _accounts.value.firstOrNull { it.id == accountId } ?: return@launch
            val nextVersion = existing.customIconVersion + 1
            val saved = withContext(Dispatchers.IO) {
                accountIconStore.saveIconFromUri(accountId, uri)?.also { file ->
                    AccountIconBitmapCache.loadOrGet(file.absolutePath, nextVersion)
                }
            }
            if (saved != null) {
                val latest = _accounts.value.firstOrNull { it.id == accountId } ?: return@launch
                val updated = latest.copy(
                    customIconPath = saved.absolutePath,
                    customIconVersion = nextVersion,
                    brandIconSuppressed = false
                )
                hasLocalAccountMutation = true
                val updatedList = _accounts.value.map { if (it.id == accountId) updated else it }
                _accounts.value = updatedList
                persistAccountsAsync(updatedList)
                showUserMessage(app.getString(R.string.account_icon_updated_toast))
            } else {
                showUserMessage(app.getString(R.string.account_icon_error_toast))
            }
        }
    }

    fun useBrandIconForAccount(accountId: String) {
        val app = getApplication<Application>()
        val existing = _accounts.value.firstOrNull { it.id == accountId } ?: return
        val oldPath = existing.customIconPath
        val updated = existing.copy(
            customIconPath = null,
            customIconVersion = existing.customIconVersion + 1,
            brandIconSuppressed = false
        )
        hasLocalAccountMutation = true
        val updatedList = _accounts.value.map { if (it.id == accountId) updated else it }
        _accounts.value = updatedList
        persistAccountsAsync(updatedList)
        if (!oldPath.isNullOrBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                accountIconStore.deleteIcon(accountId, oldPath)
            }
        }
        showUserMessage(app.getString(R.string.account_icon_updated_toast))
    }

    fun removeAccountIcon(accountId: String) {
        val app = getApplication<Application>()
        val existing = _accounts.value.firstOrNull { it.id == accountId } ?: return
        val oldPath = existing.customIconPath
        val updated = existing.copy(
            customIconPath = null,
            customIconVersion = existing.customIconVersion + 1,
            brandIconSuppressed = true
        )
        hasLocalAccountMutation = true
        val updatedList = _accounts.value.map { if (it.id == accountId) updated else it }
        _accounts.value = updatedList
        persistAccountsAsync(updatedList)
        if (!oldPath.isNullOrBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                accountIconStore.deleteIcon(accountId, oldPath)
            }
        }
        showUserMessage(app.getString(R.string.account_icon_removed_toast))
    }

    private var clipboardClearJob: Job? = null

    fun copyCode(context: Context, account: OnyxAccount) {
        val code = TotpGenerator.generateCodeForAccountOrNull(
            account = account,
            timeSeconds = _currentTimeSeconds.value
        )
        if (code == null) {
            showUserMessage(getApplication<Application>().getString(R.string.error_cannot_copy_invalid_key))
            return
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("TOTP Code", code).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
            }
        }
        clipboard.setPrimaryClip(clip)

        _mainToastMessage.value = null
        mainToastJob?.cancel()
        _copiedCodeId.value = account.id
        viewModelScope.launch {
            delay(1600)
            if (_copiedCodeId.value == account.id) _copiedCodeId.value = null
        }

        // Security: wipe the clipboard 30 s after copying, only if it still holds our code.
        clipboardClearJob?.cancel()
        clipboardClearJob = viewModelScope.launch {
            delay(CLIPBOARD_TTL_MS)
            val current = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
            if (current == code) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) clipboard.clearPrimaryClip()
                else clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }

    /** Copies a Base32 account secret to clipboard as sensitive data and clears it after 30 s. */
    fun copySecret(context: Context, rawSecret: String) {
        val secret = rawSecret.trim().uppercase().replace(" ", "")
        if (secret.isEmpty()) return
        val app = getApplication<Application>()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Onyx Secret Key", secret).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
            }
        }
        clipboard.setPrimaryClip(clip)
        showUserMessage(app.getString(R.string.detail_secret_copied_toast))

        clipboardClearJob?.cancel()
        clipboardClearJob = viewModelScope.launch {
            delay(CLIPBOARD_TTL_MS)
            val current = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
            if (current == secret) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) clipboard.clearPrimaryClip()
                else clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }

    /** Advances RFC 4226 HOTP counter by +1 and persists encrypted accounts store. */
    fun incrementHotpCounter(accountId: String) {
        val target = _accounts.value.firstOrNull { it.id == accountId } ?: return
        if (!target.isHotp) return
        val updated = target.copy(counter = (target.counter + 1L).coerceAtLeast(0L))
        hasLocalAccountMutation = true
        val updatedList = _accounts.value.map { if (it.id == accountId) updated else it }
        _accounts.value = updatedList
        persistAccountsAsync(updatedList)
    }

    /**
     * Validates and adds an account. Returns null on success or an error message.
     * Supports TOTP, HOTP (counter), and Steam Guard.
     */
    fun addAccount(
        issuer: String,
        accountName: String,
        secret: String,
        algorithm: String = "SHA-1",
        digits: Int = 6,
        period: Int = 30,
        type: String = OnyxAccount.TYPE_TOTP,
        counter: Long = 0L,
        displayName: String = ""
    ): String? {
        val normalizedType = OnyxAccount.normalizeType(type)
        val effectiveDigits = if (normalizedType == OnyxAccount.TYPE_STEAM) OnyxAccount.STEAM_DIGITS else digits
        val effectiveAlgorithm = if (normalizedType == OnyxAccount.TYPE_STEAM) "SHA-1" else algorithm
        val effectivePeriod = if (normalizedType == OnyxAccount.TYPE_TOTP) period else 30
        val effectiveCounter = if (normalizedType == OnyxAccount.TYPE_HOTP) counter else 0L
        val trimmedDisplayName = displayName.trim()
        val effectiveIssuer = issuer.trim().ifEmpty { trimmedDisplayName }

        validateAccountInput(
            issuer = effectiveIssuer,
            accountName = accountName,
            secret = secret,
            algorithm = effectiveAlgorithm,
            digits = effectiveDigits,
            period = effectivePeriod,
            type = normalizedType,
            counter = effectiveCounter
        )?.let { return it }

        val newAccount = OnyxAccount(
            id = "acc_${System.currentTimeMillis()}",
            issuer = effectiveIssuer,
            accountName = accountName.trim(),
            secret = secret.trim().uppercase().replace(" ", ""),
            algorithm = effectiveAlgorithm,
            digits = effectiveDigits,
            period = effectivePeriod,
            addedDate = todayLabel(),
            type = normalizedType,
            counter = effectiveCounter,
            displayName = trimmedDisplayName
        )
        hasLocalAccountMutation = true
        val updatedList = listOf(newAccount) + _accounts.value
        _accounts.value = updatedList
        persistAccountsAsync(updatedList)
        _currentScreen.value = OnyxScreen.Main
        return null
    }

    /** Updates issuer/account name, display name, and OTP parameters of an existing account. */
    fun updateAccount(
        accountId: String,
        issuer: String,
        accountName: String,
        secret: String,
        algorithm: String,
        digits: Int,
        period: Int,
        type: String = OnyxAccount.TYPE_TOTP,
        counter: Long = 0L,
        displayName: String = ""
    ): String? {
        val normalizedType = OnyxAccount.normalizeType(type)
        val effectiveDigits = if (normalizedType == OnyxAccount.TYPE_STEAM) OnyxAccount.STEAM_DIGITS else digits
        val effectiveAlgorithm = if (normalizedType == OnyxAccount.TYPE_STEAM) "SHA-1" else algorithm
        val effectivePeriod = if (normalizedType == OnyxAccount.TYPE_TOTP) period else 30
        val effectiveCounter = if (normalizedType == OnyxAccount.TYPE_HOTP) counter else 0L
        val trimmedDisplayName = displayName.trim()
        val effectiveIssuer = issuer.trim().ifEmpty { trimmedDisplayName }

        validateAccountInput(
            issuer = effectiveIssuer,
            accountName = accountName,
            secret = secret,
            algorithm = effectiveAlgorithm,
            digits = effectiveDigits,
            period = effectivePeriod,
            type = normalizedType,
            counter = effectiveCounter
        )?.let { return it }

        val existing = _accounts.value.firstOrNull { it.id == accountId }
            ?: return getApplication<Application>().getString(R.string.error_account_not_found)
        val trimmedAccount = accountName.trim()
        val oldBrandId = BrandIconRegistry.match(existing.issuer, existing.accountName)?.id
        val newBrandId = BrandIconRegistry.match(effectiveIssuer, trimmedAccount)?.id
        val updated = existing.copy(
            issuer = effectiveIssuer,
            accountName = trimmedAccount,
            secret = secret.trim().uppercase().replace(" ", ""),
            algorithm = effectiveAlgorithm,
            digits = effectiveDigits,
            period = effectivePeriod,
            type = normalizedType,
            counter = effectiveCounter,
            brandIconSuppressed = if (oldBrandId != newBrandId) false else existing.brandIconSuppressed,
            displayName = trimmedDisplayName
        )
        hasLocalAccountMutation = true
        val updatedList = _accounts.value.map { if (it.id == accountId) updated else it }
        _accounts.value = updatedList
        persistAccountsAsync(updatedList)
        _currentScreen.value = OnyxScreen.CodeDetail(accountId)
        return null
    }

    private fun validateAccountInput(
        issuer: String,
        accountName: String,
        secret: String,
        algorithm: String,
        digits: Int,
        period: Int,
        type: String = OnyxAccount.TYPE_TOTP,
        counter: Long = 0L
    ): String? {
        val app = getApplication<Application>()
        val normalizedType = OnyxAccount.normalizeType(type)
        val validDigits = if (normalizedType == OnyxAccount.TYPE_STEAM) {
            digits == OnyxAccount.STEAM_DIGITS
        } else {
            digits in TotpGenerator.SUPPORTED_DIGITS
        }
        return when {
            issuer.isBlank() -> app.getString(R.string.error_issuer_required)
            accountName.isBlank() -> app.getString(R.string.error_account_name_required)
            secret.isBlank() -> app.getString(R.string.error_secret_required)
            !TotpGenerator.isValidSecret(secret) -> app.getString(R.string.error_secret_invalid_base32)
            TotpGenerator.normalizeAlgorithm(algorithm) == null -> app.getString(R.string.error_unsupported_algorithm)
            !validDigits -> app.getString(R.string.error_invalid_digits)
            normalizedType == OnyxAccount.TYPE_TOTP && (period <= 0 || period > 3600) -> app.getString(R.string.error_invalid_period)
            normalizedType == OnyxAccount.TYPE_HOTP && counter < 0L -> app.getString(R.string.error_invalid_counter)
            else -> null
        }
    }

    private fun todayLabel(): String {
        val locale = Locale.getDefault()
        val pattern = if (locale.language == "ar") "d MMMM yyyy" else "MMM d, yyyy"
        return SimpleDateFormat(pattern, locale).format(Date())
    }

    /** Moves a single deleted account into the encrypted 30-day Trash instead of losing it immediately. */
    fun deleteAccount(accountId: String) {
        val target = _accounts.value.firstOrNull { it.id == accountId } ?: return
        hasLocalAccountMutation = true
        val now = System.currentTimeMillis()
        val updatedActive = _accounts.value.filterNot { it.id == accountId }
        val updatedTrash = listOf(
            TrashedAccount(account = target, deletedAtMs = now, expiresAtMs = now + TrashedAccount.RETENTION_MS)
        ) + _trashedAccounts.value.filterNot { it.account.id == accountId }

        _accounts.value = updatedActive
        _trashedAccounts.value = updatedTrash
        hasLocalPinFoldersMutation = true
        val updatedMeta = PinFoldersMerger.onAccountMovedToTrash(_pinFoldersState.value, accountId)
        _pinFoldersState.value = updatedMeta
        if (updatedActive.isEmpty()) {
            _isReorderMode.value = false
            _activeFolderId.value = null
        }
        persistAccountsAsync(updatedActive)
        persistTrashAsync(updatedTrash)
        persistPinFoldersAsync(updatedMeta)

        showUserMessage(getApplication<Application>().getString(R.string.trash_moved_toast))
        _currentScreen.value = if (updatedActive.isEmpty()) OnyxScreen.EmptyState else OnyxScreen.Main
    }

    fun restoreFromTrash(accountId: String) {
        val trashed = _trashedAccounts.value.firstOrNull { it.account.id == accountId } ?: return
        hasLocalAccountMutation = true
        val updatedTrash = _trashedAccounts.value.filterNot { it.account.id == accountId }
        val updatedActive = (listOf(trashed.account) + _accounts.value).distinctBy { it.id }

        _trashedAccounts.value = updatedTrash
        _accounts.value = updatedActive
        persistTrashAsync(updatedTrash)
        persistAccountsAsync(updatedActive)

        showUserMessage(getApplication<Application>().getString(R.string.trash_restored_toast))
        if (_currentScreen.value is OnyxScreen.TrashDetail) {
            _currentScreen.value = OnyxScreen.Trash
        }
    }

    fun deleteFromTrashPermanently(accountId: String) {
        val target = _trashedAccounts.value.firstOrNull { it.account.id == accountId }
        hasLocalAccountMutation = true
        hasLocalPinFoldersMutation = true
        val updatedTrash = _trashedAccounts.value.filterNot { it.account.id == accountId }
        val updatedMeta = PinFoldersMerger.removeAccountPermanently(_pinFoldersState.value, accountId)
        _trashedAccounts.value = updatedTrash
        _pinFoldersState.value = updatedMeta
        persistTrashAsync(updatedTrash)
        persistPinFoldersAsync(updatedMeta)
        viewModelScope.launch(Dispatchers.IO) {
            accountIconStore.deleteIcon(accountId, target?.account?.customIconPath)
        }

        showUserMessage(getApplication<Application>().getString(R.string.trash_deleted_forever_toast))
        if (_currentScreen.value is OnyxScreen.TrashDetail) {
            _currentScreen.value = OnyxScreen.Trash
        }
    }

    fun clearAllAccounts() {
        hasLocalAccountMutation = true
        hasLocalPinFoldersMutation = true
        _accounts.value = emptyList()
        _trashedAccounts.value = emptyList()
        _pinFoldersState.value = PinFoldersState()
        _activeFolderId.value = null
        _isReorderMode.value = false
        _mainToastMessage.value = null
        _copiedCodeId.value = null
        _revealedCodeId.value = null
        _searchQuery.value = ""
        backupHealthTracker.clearHistoryOnWipe()
        widgetSelectionStore.clearAll()
        _widgetSelectedAccountIds.value = emptyList()
        syncWidgetsWithAccounts(emptyList(), pruneMissing = true)
        refreshBackupHealth(emptyList())
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                storeMutex.withLock {
                    accountsStore.wipeAll()
                    trashStore.wipeAll()
                    pinFoldersStore.wipeAll()
                    accountIconStore.wipeAll()
                }
            }.onFailure {
                Log.e("OnyxViewModel", "Failed to wipe accounts store", it)
            }
        }
        _currentScreen.value = OnyxScreen.EmptyState
    }

    // ---- Import from other apps (Google Authenticator / multi-QR migration) -----------------

    data class MigrationSessionState(
        val batchId: Int? = null,
        val totalBatches: Int = 0,
        val scannedIndices: Set<Int> = emptySet(),
        val collectedAccounts: List<OnyxAccount> = emptyList(),
        val skippedHotpCount: Int = 0
    )

    sealed class MigrationScanOutcome {
        data class ContinueScanning(
            val scannedCount: Int,
            val totalBatches: Int,
            val alreadyScannedBatch: Boolean = false
        ) : MigrationScanOutcome()
        object Completed : MigrationScanOutcome()
        data class Error(val message: String) : MigrationScanOutcome()
    }

    private val _migrationSession = MutableStateFlow(MigrationSessionState())
    val migrationSession: StateFlow<MigrationSessionState> = _migrationSession.asStateFlow()

    fun resetMigrationSession() {
        _migrationSession.value = MigrationSessionState()
    }

    /**
     * Decodes a scanned `otpauth-migration://` QR code.
     * For single-QR exports (`batchSize == 1`), imports immediately and navigates to Main.
     * For multi-QR exports (`batchSize > 1`), accumulates batches by `batchId` and `batchIndex`
     * until all QR codes are scanned, keeping the scanner active just like Google Authenticator.
     */
    fun importMigrationUri(raw: String): MigrationScanOutcome {
        val app = getApplication<Application>()
        val result = try {
            MigrationPayloadDecoder.decode(raw)
        } catch (e: MigrationPayloadDecoder.DecodeException) {
            return MigrationScanOutcome.Error(e.message ?: app.getString(R.string.error_migration_decode_failed))
        } catch (e: Exception) {
            return MigrationScanOutcome.Error(app.getString(R.string.error_migration_decode_failed))
        }
        if (result.accounts.isEmpty() && result.skipped == 0) {
            return MigrationScanOutcome.Error(app.getString(R.string.error_migration_no_supported_accounts))
        }

        if (result.batchSize <= 1) {
            if (result.accounts.isEmpty()) {
                return MigrationScanOutcome.Error(app.getString(R.string.error_migration_no_supported_accounts))
            }
            commitMigrationAccounts(
                incomingAccounts = result.accounts,
                skippedHotp = result.skipped,
                scannedBatches = 1,
                totalBatches = 1
            )
            return MigrationScanOutcome.Completed
        }

        val current = _migrationSession.value
        val isDifferentBatch = current.batchId != null &&
            result.batchId != 0 &&
            current.batchId != result.batchId
        val isDifferentTotal = current.totalBatches > 0 && current.totalBatches != result.batchSize
        val baseSession = if (isDifferentBatch || isDifferentTotal) {
            MigrationSessionState()
        } else {
            current
        }

        if (result.batchIndex in baseSession.scannedIndices) {
            return MigrationScanOutcome.ContinueScanning(
                scannedCount = baseSession.scannedIndices.size,
                totalBatches = result.batchSize,
                alreadyScannedBatch = true
            )
        }

        val updatedIndices = baseSession.scannedIndices + result.batchIndex
        val updatedAccounts = (baseSession.collectedAccounts + result.accounts).distinctBy { it.secret }
        val updatedSkipped = baseSession.skippedHotpCount + result.skipped
        val resolvedBatchId = if (result.batchId != 0) result.batchId else baseSession.batchId

        if (updatedIndices.size >= result.batchSize) {
            if (updatedAccounts.isEmpty()) {
                _migrationSession.value = MigrationSessionState()
                return MigrationScanOutcome.Error(app.getString(R.string.error_migration_no_supported_accounts))
            }
            commitMigrationAccounts(
                incomingAccounts = updatedAccounts,
                skippedHotp = updatedSkipped,
                scannedBatches = updatedIndices.size,
                totalBatches = result.batchSize
            )
            return MigrationScanOutcome.Completed
        }

        _migrationSession.value = MigrationSessionState(
            batchId = resolvedBatchId,
            totalBatches = result.batchSize,
            scannedIndices = updatedIndices,
            collectedAccounts = updatedAccounts,
            skippedHotpCount = updatedSkipped
        )
        return MigrationScanOutcome.ContinueScanning(
            scannedCount = updatedIndices.size,
            totalBatches = result.batchSize,
            alreadyScannedBatch = false
        )
    }

    fun finishPartialMigrationSession() {
        val session = _migrationSession.value
        if (session.collectedAccounts.isEmpty()) {
            resetMigrationSession()
            _currentScreen.value = OnyxScreen.Main
            return
        }
        commitMigrationAccounts(
            incomingAccounts = session.collectedAccounts,
            skippedHotp = session.skippedHotpCount,
            scannedBatches = session.scannedIndices.size,
            totalBatches = session.totalBatches.coerceAtLeast(1)
        )
    }

    private fun commitMigrationAccounts(
        incomingAccounts: List<OnyxAccount>,
        skippedHotp: Int,
        scannedBatches: Int,
        totalBatches: Int
    ) {
        val app = getApplication<Application>()
        _migrationSession.value = MigrationSessionState()
        viewModelScope.launch {
            val merged = withContext(Dispatchers.Default) {
                val existingSecrets = _accounts.value.map { it.secret }.toHashSet()
                val fresh = incomingAccounts.filter { it.secret !in existingSecrets }.distinctBy { it.secret }
                Triple(fresh, (fresh + _accounts.value).distinctBy { it.id }, incomingAccounts.size - fresh.size)
            }
            val (fresh, all, duplicates) = merged
            hasLocalAccountMutation = true
            _accounts.value = all
            syncWidgetsWithAccounts(all, pruneMissing = true)
            refreshBackupHealth(all)
            withContext(Dispatchers.IO) {
                runCatching {
                    storeMutex.withLock { accountsStore.save(all) }
                }.onFailure {
                    Log.e("OnyxViewModel", "Failed to save migrated accounts", it)
                }
            }
            if (all.isNotEmpty() && backupHealthTracker.autoBackupEnabled) {
                runAutoBackup(force = false)
            }
            val msg = buildString {
                append(app.resources.getQuantityString(R.plurals.imported_accounts_success, fresh.size, fresh.size))
                if (duplicates > 0) append(app.getString(R.string.migration_skipped_duplicates, duplicates))
                if (skippedHotp > 0) append(app.getString(R.string.migration_skipped_hotp, skippedHotp))
                if (totalBatches > 1 && scannedBatches < totalBatches) {
                    append(app.getString(R.string.migration_partial_batch_info, scannedBatches, totalBatches))
                }
            }
            showUserMessage(msg)
            _currentScreen.value = OnyxScreen.Main
        }
    }

    // ---- Vault export / import (.ox) & Auto-Backup -----------------------------------------

    sealed class VaultResult {
        data class Success(val message: String) : VaultResult()
        data class Error(val message: String) : VaultResult()
    }

    private val _vaultResult = MutableStateFlow<VaultResult?>(null)
    val vaultResult: StateFlow<VaultResult?> = _vaultResult.asStateFlow()
    fun clearVaultResult() { _vaultResult.value = null }

    /** Encrypts all accounts and writes them into the granted "Onyx" folder. */
    fun exportVault(password: CharArray) {
        val app = getApplication<Application>()
        val snapshot = _accounts.value
        viewModelScope.launch {
            _vaultResult.value = try {
                val path = withContext(Dispatchers.Default) {
                    val bytes = OnyxVault.export(snapshot, password)
                    withContext(Dispatchers.IO) { vaultFolders.writeVault(bytes) }
                }
                if (path != null) {
                    backupHealthTracker.recordSuccessfulBackup(snapshot, path)
                    refreshBackupHealth()
                    VaultResult.Success(app.getString(R.string.vault_export_success, path))
                } else {
                    VaultResult.Error(app.getString(R.string.vault_export_write_failed))
                }
            } catch (e: Exception) {
                VaultResult.Error(e.message ?: app.getString(R.string.vault_export_failed))
            } finally {
                password.fill('\u0000')
            }
        }
    }

    fun enableAutoBackup(password: CharArray) {
        backupHealthTracker.enableAutoBackup(password)
        refreshBackupHealth()
        runAutoBackup(force = true)
    }

    fun disableAutoBackup() {
        backupHealthTracker.disableAutoBackup()
        refreshBackupHealth()
    }

    fun runAutoBackup(force: Boolean = false) {
        val app = getApplication<Application>()
        if (!backupHealthTracker.autoBackupEnabled && !force) return
        if (vaultFolders.grantedTreeUri == null) return
        val snapshot = _accounts.value
        if (snapshot.isEmpty()) return

        viewModelScope.launch {
            val pwd = backupHealthTracker.getAutoBackupPassword() ?: return@launch
            try {
                val path = withContext(Dispatchers.Default) {
                    val bytes = OnyxVault.export(snapshot, pwd)
                    withContext(Dispatchers.IO) { vaultFolders.writeAutoBackup(bytes) }
                }
                if (path != null) {
                    backupHealthTracker.recordSuccessfulBackup(snapshot, path)
                    refreshBackupHealth()
                    if (force) {
                        _vaultResult.value = VaultResult.Success(app.getString(R.string.backup_auto_success, path))
                    }
                } else if (force) {
                    _vaultResult.value = VaultResult.Error(app.getString(R.string.vault_export_write_failed))
                }
            } catch (e: Exception) {
                if (force) {
                    _vaultResult.value = VaultResult.Error(e.message ?: app.getString(R.string.vault_export_failed))
                }
            } finally {
                pwd.fill('\u0000')
            }
        }
    }

    /** Decrypts a picked .ox file and merges its accounts (existing ids are replaced). */
    fun importVault(uri: Uri, password: CharArray) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            _vaultResult.value = try {
                val imported = withContext(Dispatchers.IO) {
                    OnyxVault.import(vaultFolders.readBytes(uri), password, app)
                }
                val merged = (imported + _accounts.value).distinctBy { it.id }
                hasLocalAccountMutation = true
                _accounts.value = merged
                syncWidgetsWithAccounts(merged, pruneMissing = true)
                refreshBackupHealth(merged)
                withContext(Dispatchers.IO) {
                    storeMutex.withLock { accountsStore.save(merged) }
                }
                if (merged.isNotEmpty() && backupHealthTracker.autoBackupEnabled) {
                    runAutoBackup(force = false)
                }
                VaultResult.Success(app.resources.getQuantityString(R.plurals.imported_accounts_success, imported.size, imported.size))
            } catch (e: Exception) {
                VaultResult.Error(e.message ?: app.getString(R.string.vault_import_failed))
            } finally {
                password.fill('\u0000')
            }
        }
    }

    /** Imports unencrypted backups from Aegis (JSON), 2FAS, Ente Auth, or otpauth URI list files. */
    fun importCompetitorBackup(uri: Uri, navigateToMainOnSuccess: Boolean = false) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val outcomeResult = try {
                val parsed = withContext(Dispatchers.IO) {
                    val bytes = vaultFolders.readBytes(uri)
                    withContext(Dispatchers.Default) {
                        CompetitorBackupImporter.parseBytes(bytes, app)
                    }
                }
                val existingKeys = _accounts.value
                    .map { "${OnyxAccount.normalizeType(it.type)}:${it.secret}" }
                    .toHashSet()
                val fresh = parsed.accounts
                    .filter { "${OnyxAccount.normalizeType(it.type)}:${it.secret}" !in existingKeys }
                    .distinctBy { "${OnyxAccount.normalizeType(it.type)}:${it.secret}" }
                val duplicates = parsed.accounts.size - fresh.size

                if (fresh.isNotEmpty()) {
                    hasLocalAccountMutation = true
                    val merged = (fresh + _accounts.value).distinctBy { it.id }
                    _accounts.value = merged
                    syncWidgetsWithAccounts(merged, pruneMissing = true)
                    refreshBackupHealth(merged)
                    withContext(Dispatchers.IO) {
                        runCatching {
                            storeMutex.withLock { accountsStore.save(merged) }
                        }.onFailure {
                            Log.e("OnyxViewModel", "Failed to save imported accounts", it)
                        }
                    }
                    if (backupHealthTracker.autoBackupEnabled) {
                        runAutoBackup(force = false)
                    }
                }

                val formatLabel = when (parsed.format) {
                    CompetitorBackupImporter.SourceFormat.AEGIS -> app.getString(R.string.format_aegis)
                    CompetitorBackupImporter.SourceFormat.TWO_FAS -> app.getString(R.string.format_2fas)
                    CompetitorBackupImporter.SourceFormat.ENTE_AUTH -> app.getString(R.string.format_ente)
                    CompetitorBackupImporter.SourceFormat.URI_LIST -> app.getString(R.string.format_uri_list)
                }

                val message = if (fresh.isEmpty()) {
                    app.getString(R.string.competitor_import_all_duplicates, formatLabel, duplicates)
                } else {
                    val countLabel = app.resources.getQuantityString(R.plurals.imported_accounts_success, fresh.size, fresh.size)
                    buildString {
                        append(app.getString(R.string.competitor_import_success, countLabel, formatLabel))
                        if (duplicates > 0) append(app.getString(R.string.migration_skipped_duplicates, duplicates))
                    }
                }
                if (navigateToMainOnSuccess && fresh.isNotEmpty()) {
                    showUserMessage(message)
                    _currentScreen.value = OnyxScreen.Main
                    null
                } else {
                    VaultResult.Success(message)
                }
            } catch (e: Exception) {
                val msg = e.message ?: app.getString(R.string.vault_import_failed)
                if (navigateToMainOnSuccess) {
                    showUserMessage(msg)
                    null
                } else {
                    VaultResult.Error(msg)
                }
            }
            if (outcomeResult != null) {
                _vaultResult.value = outcomeResult
            }
        }
    }

    // ---- QR Transfer Export (otpauth-migration batches) -------------------------------------

    sealed class QrExportState {
        object Idle : QrExportState()
        data class Ready(
            val batches: List<MigrationPayloadEncoder.ExportBatch>,
            val skippedCount: Int
        ) : QrExportState()
        data class Error(val message: String) : QrExportState()
    }

    private val _qrExportState = MutableStateFlow<QrExportState>(QrExportState.Idle)
    val qrExportState: StateFlow<QrExportState> = _qrExportState.asStateFlow()

    fun prepareQrExport() {
        val app = getApplication<Application>()
        val snapshot = _accounts.value
        if (snapshot.isEmpty()) {
            _qrExportState.value = QrExportState.Error(app.getString(R.string.qr_export_empty_error))
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                MigrationPayloadEncoder.encode(snapshot)
            }
            _qrExportState.value = if (result.batches.isEmpty()) {
                QrExportState.Error(app.getString(R.string.qr_export_no_valid_accounts))
            } else {
                QrExportState.Ready(
                    batches = result.batches,
                    skippedCount = result.skippedCount
                )
            }
        }
    }

    fun clearQrExportState() {
        _qrExportState.value = QrExportState.Idle
    }

    fun wipeAllAccountsAfterExport() {
        val app = getApplication<Application>()
        hasLocalAccountMutation = true
        hasLocalPinFoldersMutation = true
        _accounts.value = emptyList()
        _trashedAccounts.value = emptyList()
        _pinFoldersState.value = PinFoldersState()
        _activeFolderId.value = null
        _isReorderMode.value = false
        _mainToastMessage.value = null
        _copiedCodeId.value = null
        _revealedCodeId.value = null
        _searchQuery.value = ""
        _qrExportState.value = QrExportState.Idle
        clipboardClearJob?.cancel()
        backupHealthTracker.clearHistoryOnWipe()
        widgetSelectionStore.clearAll()
        _widgetSelectedAccountIds.value = emptyList()
        syncWidgetsWithAccounts(emptyList(), pruneMissing = true)
        refreshBackupHealth(emptyList())
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                storeMutex.withLock {
                    accountsStore.wipeAll()
                    trashStore.wipeAll()
                    pinFoldersStore.wipeAll()
                    accountIconStore.wipeAll()
                }
            }.onFailure {
                Log.e("OnyxViewModel", "Failed to wipe accounts store after export", it)
            }
        }
        showUserMessage(app.getString(R.string.qr_export_wipe_done_toast))
        _currentScreen.value = OnyxScreen.EmptyState
    }

    // ---- Home Widget Selection (IDs only, max 3) ------------------------------------------

    fun setAccountInWidget(accountId: String, enabled: Boolean): Boolean {
        val app = getApplication<Application>()
        if (enabled && _accounts.value.none { it.id == accountId }) {
            return false
        }
        return when (val result = widgetSelectionStore.setAccountEnabled(accountId, enabled)) {
            is WidgetSelectionStore.ToggleResult.CapacityReached -> {
                _widgetSelectedAccountIds.value = result.currentIds
                showUserMessage(app.getString(R.string.widget_limit_reached_toast))
                false
            }
            is WidgetSelectionStore.ToggleResult.Updated -> {
                _widgetSelectedAccountIds.value = result.selectedIds
                WidgetAccountsResolver.updateInProcessAccounts(_accounts.value)
                WidgetUpdateDispatcher.requestWidgetSync(app)
                if (result.added && result.selectedIds.size == 1) {
                    com.example.widget.WidgetTilePrompter.maybePromptAddTile(app, widgetSelectionStore)
                }
                true
            }
        }
    }

    fun refreshWidgetSelections() {
        syncWidgetsWithAccounts(_accounts.value, pruneMissing = true)
    }

    private fun syncWidgetsWithAccounts(
        snapshot: List<OnyxAccount>,
        pruneMissing: Boolean
    ) {
        WidgetAccountsResolver.updateInProcessAccounts(snapshot)
        if (pruneMissing) {
            val validIds = snapshot.map { it.id }.toSet()
            _widgetSelectedAccountIds.value = widgetSelectionStore.pruneToValidIds(validIds)
        } else {
            _widgetSelectedAccountIds.value = widgetSelectionStore.getSelectedAccountIds()
        }
        WidgetUpdateDispatcher.requestWidgetSync(getApplication())
    }

    private companion object { const val CLIPBOARD_TTL_MS = 30_000L }
}
