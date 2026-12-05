package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ThemeMode
import com.example.data.TwinPreferencesRepository
import com.example.data.TwinRepository
import com.example.data.local.CloneMode
import com.example.data.local.ClonedAppEntity
import com.example.data.local.TwinDatabase
import com.example.twin.AppCategory
import com.example.twin.DeviceProfileStatus
import com.example.twin.InstalledAppInfo
import com.example.twin.TwinProfileEngine
import com.example.twin.WebClonePreset
import com.example.twin.WorkCloneActionResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface TwinUiEvent {
    data class ShowMessage(val message: String) : TwinUiEvent
    data class LaunchIntent(val intent: Intent) : TwinUiEvent
    data class OpenWebSandbox(val cloneId: Long) : TwinUiEvent
}

data class TwinDashboardState(
    val clones: List<ClonedAppEntity> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val profileStatus: DeviceProfileStatus = DeviceProfileStatus(),
    val isLoadingApps: Boolean = true,
    val searchQuery: String = "",
    val selectedCategory: AppCategory = AppCategory.ALL,
    val hideSystemApps: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val isPinEnabled: Boolean = false,
    val isUnlocked: Boolean = true
)

class TwinViewModel(application: Application) : AndroidViewModel(application) {

    private val database = TwinDatabase.getInstance(application)
    private val repository = TwinRepository(database.clonedAppDao())
    private val prefs = TwinPreferencesRepository(application)
    val profileEngine = TwinProfileEngine(application)

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _profileStatus = MutableStateFlow(DeviceProfileStatus())
    private val _isLoadingApps = MutableStateFlow(true)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow(AppCategory.ALL)
    private val _isUnlocked = MutableStateFlow(true)

    private val _events = MutableSharedFlow<TwinUiEvent>()
    val events = _events.asSharedFlow()

    private val _activeWebClone = MutableStateFlow<ClonedAppEntity?>(null)
    val activeWebClone: StateFlow<ClonedAppEntity?> = _activeWebClone

    val uiState: StateFlow<TwinDashboardState> = combine(
        repository.allClones,
        _installedApps,
        _profileStatus,
        _isLoadingApps,
        _searchQuery,
        _selectedCategory,
        prefs.hideSystemApps,
        prefs.themeMode,
        prefs.isPinEnabled,
        _isUnlocked
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val clones = values[0] as List<ClonedAppEntity>
        @Suppress("UNCHECKED_CAST")
        val apps = values[1] as List<InstalledAppInfo>
        val status = values[2] as DeviceProfileStatus
        val loading = values[3] as Boolean
        val query = values[4] as String
        val category = values[5] as AppCategory
        val hideSystem = values[6] as Boolean
        val theme = values[7] as ThemeMode
        val pinEnabled = values[8] as Boolean
        val unlocked = values[9] as Boolean

        TwinDashboardState(
            clones = clones,
            installedApps = apps,
            profileStatus = status,
            isLoadingApps = loading,
            searchQuery = query,
            selectedCategory = category,
            hideSystemApps = hideSystem,
            themeMode = theme,
            isPinEnabled = pinEnabled,
            isUnlocked = if (!pinEnabled) true else unlocked
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TwinDashboardState()
    )

    init {
        viewModelScope.launch {
            prefs.isPinEnabled.collect { enabled ->
                if (enabled) {
                    _isUnlocked.value = false
                }
            }
        }
        refreshEnvironment()
    }

    fun refreshEnvironment() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            val status = profileEngine.inspectEnvironment()
            val apps = profileEngine.loadInstalledApps()
            _profileStatus.value = status
            _installedApps.value = apps
            _isLoadingApps.value = false
            syncWorkProfileClones(apps)
        }
    }

    private suspend fun syncWorkProfileClones(apps: List<InstalledAppInfo>) {
        // Auto-register any newly detected apps installed in the secondary/work profile
        apps.filter { it.isInSecondaryProfile }.forEach { app ->
            val existing = repository.findByPackageAndMode(app.packageName, CloneMode.WORK_PROFILE)
            if (existing == null) {
                repository.addClone(
                    ClonedAppEntity(
                        packageName = app.packageName,
                        displayName = app.appName,
                        cloneLabel = "Twin #2",
                        mode = CloneMode.WORK_PROFILE,
                        profileId = "work_${app.packageName}",
                        badgeColorHex = 0xFF00D2FF
                    )
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: AppCategory) {
        _selectedCategory.value = category
    }

    fun setHideSystemApps(hide: Boolean) {
        viewModelScope.launch { prefs.setHideSystemApps(hide) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun verifyPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = prefs.verifyPin(pin)
            if (ok) _isUnlocked.value = true
            onResult(ok)
        }
    }

    fun updatePin(pin: String?) {
        viewModelScope.launch {
            prefs.setPin(pin)
            _isUnlocked.value = true
            val msg = if (pin.isNullOrBlank()) "App Lock disabled" else "4-digit Privacy PIN enabled"
            _events.emit(TwinUiEvent.ShowMessage(msg))
        }
    }

    fun requestCreateWorkProfile() {
        viewModelScope.launch {
            val intent = profileEngine.createProvisionManagedProfileIntent()
            if (intent != null) {
                _events.emit(TwinUiEvent.LaunchIntent(intent))
            } else {
                _events.emit(
                    TwinUiEvent.ShowMessage(
                        "Managed Work Profile provisioning is not allowed on this device/ROM. You can still use Dual Web Sandboxes or OEM Dual Apps."
                    )
                )
            }
        }
    }

    fun toggleQuietMode() {
        viewModelScope.launch {
            val target = !_profileStatus.value.isQuietModeEnabled
            val ok = profileEngine.toggleQuietMode(target)
            if (ok) {
                refreshEnvironment()
                _events.emit(
                    TwinUiEvent.ShowMessage(
                        if (target) "Twin Work Profile paused (Quiet Mode)" else "Twin Work Profile resumed"
                    )
                )
            } else {
                _events.emit(
                    TwinUiEvent.ShowMessage("Requires Android 9+ with an active Work Profile.")
                )
            }
        }
    }

    fun cloneInstalledApp(
        app: InstalledAppInfo,
        mode: CloneMode,
        cloneLabel: String,
        badgeColorHex: Long,
        customWebUrl: String = app.matchingWebPresetUrl.orEmpty(),
        desktopMode: Boolean = false
    ) {
        viewModelScope.launch {
            if (mode == CloneMode.WORK_PROFILE) {
                when (val result = profileEngine.cloneAppIntoWorkProfile(app.packageName)) {
                    WorkCloneActionResult.EnabledDirectly -> {
                        repository.addClone(
                            ClonedAppEntity(
                                packageName = app.packageName,
                                displayName = app.appName,
                                cloneLabel = cloneLabel.ifBlank { "Twin #2" },
                                mode = CloneMode.WORK_PROFILE,
                                profileId = "work_${app.packageName}",
                                badgeColorHex = badgeColorHex
                            )
                        )
                        refreshEnvironment()
                        _events.emit(TwinUiEvent.ShowMessage("${app.appName} cloned into Twin Profile!"))
                    }
                    WorkCloneActionResult.OpenedStoreInTwinProfile -> {
                        repository.addClone(
                            ClonedAppEntity(
                                packageName = app.packageName,
                                displayName = app.appName,
                                cloneLabel = cloneLabel.ifBlank { "Twin #2" },
                                mode = CloneMode.WORK_PROFILE,
                                profileId = "work_${app.packageName}",
                                badgeColorHex = badgeColorHex
                            )
                        )
                        _events.emit(
                            TwinUiEvent.ShowMessage(
                                "Install ${app.appName} inside your Twin Work Profile store, then tap Launch 2nd here."
                            )
                        )
                    }
                    WorkCloneActionResult.NeedsWorkProfileSetup -> {
                        _events.emit(
                            TwinUiEvent.ShowMessage("Activate Twin Work Profile first to clone native APKs.")
                        )
                    }
                    is WorkCloneActionResult.Error -> {
                        _events.emit(TwinUiEvent.ShowMessage(result.message))
                    }
                }
            } else {
                val safeUrl = normalizeUrl(customWebUrl)
                if (safeUrl.isBlank()) {
                    _events.emit(TwinUiEvent.ShowMessage("Please enter a valid web URL for this sandbox."))
                    return@launch
                }
                val profileId = "web_${UUID.randomUUID().toString().take(8)}"
                val id = repository.addClone(
                    ClonedAppEntity(
                        packageName = app.packageName,
                        displayName = app.appName,
                        cloneLabel = cloneLabel.ifBlank { "Account #2" },
                        mode = CloneMode.WEB_SANDBOX,
                        webUrl = safeUrl,
                        profileId = profileId,
                        badgeColorHex = badgeColorHex,
                        desktopMode = desktopMode
                    )
                )
                _events.emit(TwinUiEvent.OpenWebSandbox(id))
            }
        }
    }

    fun addWebPresetClone(
        preset: WebClonePreset,
        cloneLabel: String,
        customUrl: String = preset.url,
        desktopMode: Boolean = preset.defaultDesktopMode
    ) {
        viewModelScope.launch {
            val safeUrl = normalizeUrl(customUrl)
            val matchedPkg = _installedApps.value.firstOrNull { app ->
                preset.packageHints.any { hint ->
                    app.packageName.lowercase().contains(hint) ||
                        app.appName.lowercase().contains(hint)
                }
            }?.packageName ?: "web.${preset.id}"

            val profileId = "web_${preset.id}_${UUID.randomUUID().toString().take(6)}"
            val id = repository.addClone(
                ClonedAppEntity(
                    packageName = matchedPkg,
                    displayName = preset.name,
                    cloneLabel = cloneLabel.ifBlank { "Account #2" },
                    mode = CloneMode.WEB_SANDBOX,
                    webUrl = safeUrl,
                    profileId = profileId,
                    badgeColorHex = preset.badgeColorHex,
                    desktopMode = desktopMode
                )
            )
            _events.emit(TwinUiEvent.OpenWebSandbox(id))
        }
    }

    fun addCustomWebClone(
        name: String,
        url: String,
        cloneLabel: String,
        badgeColorHex: Long,
        desktopMode: Boolean
    ) {
        viewModelScope.launch {
            val safeUrl = normalizeUrl(url)
            if (name.isBlank() || safeUrl.isBlank()) {
                _events.emit(TwinUiEvent.ShowMessage("Enter both a name and a valid URL."))
                return@launch
            }
            val profileId = "web_custom_${UUID.randomUUID().toString().take(8)}"
            val id = repository.addClone(
                ClonedAppEntity(
                    packageName = "web.custom",
                    displayName = name.trim(),
                    cloneLabel = cloneLabel.ifBlank { "Twin #2" },
                    mode = CloneMode.WEB_SANDBOX,
                    webUrl = safeUrl,
                    profileId = profileId,
                    badgeColorHex = badgeColorHex,
                    desktopMode = desktopMode
                )
            )
            _events.emit(TwinUiEvent.OpenWebSandbox(id))
        }
    }

    fun launchTwinInstance(clone: ClonedAppEntity) {
        viewModelScope.launch {
            if (clone.isFrozen) {
                _events.emit(TwinUiEvent.ShowMessage("${clone.displayName} is frozen. Unfreeze it first."))
                return@launch
            }
            repository.recordLaunch(clone.id)
            if (clone.mode == CloneMode.WEB_SANDBOX) {
                _activeWebClone.value = clone
                _events.emit(TwinUiEvent.OpenWebSandbox(clone.id))
            } else {
                profileEngine.launchTwinWorkApp(clone.packageName)
                    .onFailure { err ->
                        _events.emit(
                            TwinUiEvent.ShowMessage(
                                err.localizedMessage ?: "App not installed in Twin Work Profile yet."
                            )
                        )
                    }
            }
        }
    }

    fun launchCloneById(cloneId: Long) {
        viewModelScope.launch {
            val clone = repository.getCloneById(cloneId) ?: return@launch
            launchTwinInstance(clone)
        }
    }

    fun loadWebClone(cloneId: Long) {
        viewModelScope.launch {
            _activeWebClone.value = repository.getCloneById(cloneId)
        }
    }

    fun launchPrimaryInstance(packageName: String) {
        viewModelScope.launch {
            if (packageName.startsWith("web.")) {
                _events.emit(TwinUiEvent.ShowMessage("This is a standalone Web Sandbox clone."))
                return@launch
            }
            profileEngine.launchPrimaryApp(packageName)
                .onFailure { err ->
                    _events.emit(
                        TwinUiEvent.ShowMessage(err.localizedMessage ?: "Could not launch primary app.")
                    )
                }
        }
    }

    fun renameClone(clone: ClonedAppEntity, newLabel: String) {
        viewModelScope.launch {
            if (newLabel.isNotBlank()) {
                repository.updateClone(clone.copy(cloneLabel = newLabel.trim()))
            }
        }
    }

    fun toggleDesktopMode(clone: ClonedAppEntity) {
        viewModelScope.launch {
            val updated = clone.copy(desktopMode = !clone.desktopMode)
            repository.updateClone(updated)
            if (_activeWebClone.value?.id == clone.id) {
                _activeWebClone.value = updated
            }
        }
    }

    fun toggleFreezeClone(clone: ClonedAppEntity) {
        viewModelScope.launch {
            val targetFreeze = !clone.isFrozen
            if (clone.mode == CloneMode.WORK_PROFILE) {
                profileEngine.setWorkAppHidden(clone.packageName, targetFreeze)
            }
            repository.updateClone(clone.copy(isFrozen = targetFreeze))
            _events.emit(
                TwinUiEvent.ShowMessage(
                    if (targetFreeze) "${clone.displayName} frozen" else "${clone.displayName} unfrozen"
                )
            )
        }
    }

    fun pinShortcut(clone: ClonedAppEntity) {
        viewModelScope.launch {
            val ok = profileEngine.pinTwinShortcut(
                cloneId = clone.id,
                label = "${clone.displayName} (${clone.cloneLabel})",
                packageName = clone.packageName
            )
            _events.emit(
                TwinUiEvent.ShowMessage(
                    if (ok) "Pinned shortcut request sent to launcher" else "Launcher does not support pinned shortcuts"
                )
            )
        }
    }

    fun removeClone(clone: ClonedAppEntity) {
        viewModelScope.launch {
            repository.removeClone(clone.id)
            _events.emit(TwinUiEvent.ShowMessage("Removed ${clone.displayName} from TwinSpace"))
        }
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }
}
