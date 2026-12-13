package com.example.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.crypto.MigrationPayloadDecoder
import com.example.crypto.MigrationPayloadEncoder
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.security.SecurityPreferences
import com.example.data.AccountsStore
import com.example.vault.OnyxVault
import com.example.vault.VaultFolderManager
import android.net.Uri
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
    object BackupSync : OnyxScreen()
    object Welcome : OnyxScreen()
    object TotpExplanation : OnyxScreen()
    object AddFirstCode : OnyxScreen()
}

class OnyxViewModel(application: Application) : AndroidViewModel(application) {

    private val securityPrefs = SecurityPreferences(application)
    private val accountsStore = AccountsStore(application)
    val vaultFolders = VaultFolderManager(application)

    private val _accounts = MutableStateFlow<List<OnyxAccount>>(emptyList())
    val accounts: StateFlow<List<OnyxAccount>> = _accounts.asStateFlow()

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

    private val _isAccountsLoading = MutableStateFlow(true)
    val isAccountsLoading: StateFlow<Boolean> = _isAccountsLoading.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                storeMutex.withLock { accountsStore.load() }
            }
            if (!hasLocalAccountMutation) {
                _accounts.value = loaded
            } else if (loaded.isNotEmpty()) {
                val merged = (_accounts.value + loaded).distinctBy { it.id }
                _accounts.value = merged
                withContext(Dispatchers.IO) {
                    storeMutex.withLock { accountsStore.save(merged) }
                }
            }
            _isAccountsLoading.value = false
        }
        viewModelScope.launch {
            while (isActive) {
                _currentTimeSeconds.value = System.currentTimeMillis() / 1000L
                delay(500)
            }
        }
    }

    private fun persistAccountsAsync(snapshot: List<OnyxAccount>) {
        viewModelScope.launch(Dispatchers.IO) {
            storeMutex.withLock {
                accountsStore.save(snapshot)
            }
        }
    }

    fun navigateTo(screen: OnyxScreen) {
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

    /** Activity.onStart: re-lock if the configured grace period has elapsed. */
    fun onAppForegrounded() {
        if (systemPickerInFlight) { systemPickerInFlight = false; return }
        if (!_biometricEnabled.value || backgroundedAt < 0L) return
        val elapsed = SystemClock.elapsedRealtime() - backgroundedAt
        backgroundedAt = -1L
        if (elapsed >= SecurityPreferences.autoLockMillis(_autoLockOption.value)) {
            _currentScreen.value = OnyxScreen.Lock
        }
    }

    private var clipboardClearJob: Job? = null

    fun copyCode(context: Context, account: OnyxAccount) {
        val code = TotpGenerator.generateTotpOrNull(
            secretBase32 = account.secret,
            timeSeconds = _currentTimeSeconds.value,
            period = account.period,
            digits = account.digits,
            algorithm = account.algorithm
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

    /**
     * Validates and adds an account. Returns null on success or an Arabic error message.
     * Nothing is auto-filled: blank issuer/account or an invalid Base32 secret is rejected.
     */
    fun addAccount(
        issuer: String,
        accountName: String,
        secret: String,
        algorithm: String = "SHA-1",
        digits: Int = 6,
        period: Int = 30
    ): String? {
        validateAccountInput(issuer, accountName, secret, algorithm, digits, period)?.let { return it }
        val newAccount = OnyxAccount(
            id = "acc_${System.currentTimeMillis()}",
            issuer = issuer.trim(),
            accountName = accountName.trim(),
            secret = secret.trim().uppercase().replace(" ", ""),
            algorithm = algorithm,
            digits = digits,
            period = period,
            addedDate = todayLabel()
        )
        hasLocalAccountMutation = true
        val updatedList = listOf(newAccount) + _accounts.value
        _accounts.value = updatedList
        persistAccountsAsync(updatedList)
        _currentScreen.value = OnyxScreen.Main
        return null
    }

    /** Updates issuer/account name (and optionally the TOTP parameters) of an existing account. */
    fun updateAccount(
        accountId: String,
        issuer: String,
        accountName: String,
        secret: String,
        algorithm: String,
        digits: Int,
        period: Int
    ): String? {
        validateAccountInput(issuer, accountName, secret, algorithm, digits, period)?.let { return it }
        val existing = _accounts.value.firstOrNull { it.id == accountId }
            ?: return getApplication<Application>().getString(R.string.error_account_not_found)
        val updated = existing.copy(
            issuer = issuer.trim(),
            accountName = accountName.trim(),
            secret = secret.trim().uppercase().replace(" ", ""),
            algorithm = algorithm,
            digits = digits,
            period = period
        )
        hasLocalAccountMutation = true
        val updatedList = _accounts.value.map { if (it.id == accountId) updated else it }
        _accounts.value = updatedList
        persistAccountsAsync(updatedList)
        _currentScreen.value = OnyxScreen.CodeDetail(accountId)
        return null
    }

    private fun validateAccountInput(
        issuer: String, accountName: String, secret: String, algorithm: String, digits: Int, period: Int
    ): String? {
        val app = getApplication<Application>()
        return when {
            issuer.isBlank() -> app.getString(R.string.error_issuer_required)
            accountName.isBlank() -> app.getString(R.string.error_account_name_required)
            secret.isBlank() -> app.getString(R.string.error_secret_required)
            !TotpGenerator.isValidSecret(secret) -> app.getString(R.string.error_secret_invalid_base32)
            TotpGenerator.normalizeAlgorithm(algorithm) == null -> app.getString(R.string.error_unsupported_algorithm)
            digits !in TotpGenerator.SUPPORTED_DIGITS -> app.getString(R.string.error_invalid_digits)
            period <= 0 || period > 3600 -> app.getString(R.string.error_invalid_period)
            else -> null
        }
    }

    private fun todayLabel(): String {
        val locale = Locale.getDefault()
        val pattern = if (locale.language == "ar") "d MMMM yyyy" else "MMM d, yyyy"
        return SimpleDateFormat(pattern, locale).format(Date())
    }

    fun deleteAccount(accountId: String) {
        hasLocalAccountMutation = true
        val updatedList = _accounts.value.filterNot { it.id == accountId }
        _accounts.value = updatedList
        persistAccountsAsync(updatedList)
        if (updatedList.isEmpty()) {
            _currentScreen.value = OnyxScreen.EmptyState
        } else {
            _currentScreen.value = OnyxScreen.Main
        }
    }

    fun clearAllAccounts() {
        hasLocalAccountMutation = true
        _accounts.value = emptyList()
        _copiedCodeId.value = null
        _revealedCodeId.value = null
        _searchQuery.value = ""
        viewModelScope.launch(Dispatchers.IO) {
            storeMutex.withLock {
                accountsStore.wipeAll()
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
            withContext(Dispatchers.IO) {
                storeMutex.withLock { accountsStore.save(all) }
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

    // ---- Vault export / import (.ox) --------------------------------------------------------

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
        viewModelScope.launch {
            _vaultResult.value = try {
                val path = withContext(Dispatchers.Default) {
                    val bytes = OnyxVault.export(_accounts.value, password)
                    withContext(Dispatchers.IO) { vaultFolders.writeVault(bytes) }
                }
                if (path != null) VaultResult.Success(app.getString(R.string.vault_export_success, path))
                else VaultResult.Error(app.getString(R.string.vault_export_write_failed))
            } catch (e: Exception) {
                VaultResult.Error(e.message ?: app.getString(R.string.vault_export_failed))
            } finally {
                password.fill('\u0000')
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
                withContext(Dispatchers.IO) {
                    storeMutex.withLock { accountsStore.save(merged) }
                }
                VaultResult.Success(app.resources.getQuantityString(R.plurals.imported_accounts_success, imported.size, imported.size))
            } catch (e: Exception) {
                VaultResult.Error(e.message ?: app.getString(R.string.vault_import_failed))
            } finally {
                password.fill('\u0000')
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
        _accounts.value = emptyList()
        _copiedCodeId.value = null
        _revealedCodeId.value = null
        _searchQuery.value = ""
        _qrExportState.value = QrExportState.Idle
        clipboardClearJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            storeMutex.withLock {
                accountsStore.wipeAll()
            }
        }
        showUserMessage(app.getString(R.string.qr_export_wipe_done_toast))
        _currentScreen.value = OnyxScreen.EmptyState
    }

    private companion object { const val CLIPBOARD_TTL_MS = 30_000L }
}
