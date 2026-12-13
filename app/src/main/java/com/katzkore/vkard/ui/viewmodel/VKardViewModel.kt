package com.katzkore.vkard.ui.viewmodel

import android.app.Activity
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.katzkore.vkard.AppContainer
import com.katzkore.vkard.domain.model.AppThemeMode
import com.katzkore.vkard.domain.model.AvatarShape
import com.katzkore.vkard.domain.model.CardFontStyle
import com.katzkore.vkard.domain.model.CardLayoutStyle
import com.katzkore.vkard.domain.model.CardPattern
import com.katzkore.vkard.domain.model.CardPreset
import com.katzkore.vkard.domain.model.CardThemeConfig
import com.katzkore.vkard.domain.model.EmailEntry
import com.katzkore.vkard.domain.model.EmailType
import com.katzkore.vkard.domain.model.FieldVisibility
import com.katzkore.vkard.domain.model.PhoneEntry
import com.katzkore.vkard.domain.model.PhoneType
import com.katzkore.vkard.domain.model.VCardProfile
import com.katzkore.vkard.domain.vcard.VCardSerializer
import com.katzkore.vkard.domain.vcard.VCardTarget
import com.katzkore.vkard.nfc.NfcAvailability
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/**
 * Immutable UI state consumed by all V-Kard Compose screens.
 */
data class VKardUiState(
    val profile: VCardProfile = VCardProfile(),
    val themeConfig: CardThemeConfig = CardThemeConfig(),
    val nfcAvailability: NfcAvailability = NfcAvailability.NO_HCE_HARDWARE,
    val tapCount: Int = 0,
    val lastTapTimestampMs: Long? = null,
    val nfcPayloadByteSize: Int = 0,
    val qrVCardPayload: String = VCardSerializer.serialize(VCardProfile(), VCardTarget.QR_CODE),
    val isLoaded: Boolean = false
)

/**
 * One-shot UI events emitted from [VKardViewModel].
 */
sealed interface VKardUiEvent {
    data class ShowMessage(val message: String) : VKardUiEvent
    data class ShareVcfUri(val uri: Uri, val displayName: String) : VKardUiEvent
}

/**
 * Coordinates profile editing, visual customization, `.vcf` import/export, and NFC HCE readiness.
 */
class VKardViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.profileRepository
    private val nfcBus = container.nfcSessionBus
    private val nfcMonitor = container.nfcStateMonitor

    private val _nfcAvailability = MutableStateFlow(nfcMonitor.currentStatus())
    private val _uiState = MutableStateFlow(VKardUiState(nfcAvailability = _nfcAvailability.value))
    val uiState: StateFlow<VKardUiState> = _uiState.asStateFlow()

    private val _pendingProfilePersist = MutableStateFlow<VCardProfile?>(null)

    private val _events = MutableSharedFlow<VKardUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<VKardUiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val initialProfile = repo.profileFlow.first()
            val initialQr = withContext(Dispatchers.Default) {
                nfcBus.updateProfile(initialProfile)
                VCardSerializer.serialize(initialProfile, VCardTarget.QR_CODE)
            }
            _uiState.update { current ->
                current.copy(
                    profile = initialProfile,
                    qrVCardPayload = initialQr,
                    isLoaded = true
                )
            }
        }

        viewModelScope.launch {
            combine(
                repo.themeFlow,
                _nfcAvailability,
                nfcBus.tapCount,
                nfcBus.lastTapTimestampMs,
                nfcBus.nfcPayloadByteSize
            ) { values ->
                val theme = values[0] as CardThemeConfig
                val availability = values[1] as NfcAvailability
                val taps = values[2] as Int
                val lastTap = values[3] as Long?
                val payloadSize = values[4] as Int

                _uiState.update { current ->
                    current.copy(
                        themeConfig = theme,
                        nfcAvailability = availability,
                        tapCount = taps,
                        lastTapTimestampMs = lastTap,
                        nfcPayloadByteSize = payloadSize
                    )
                }
            }.collectLatest { }
        }

        @OptIn(FlowPreview::class)
        viewModelScope.launch(Dispatchers.Default) {
            _pendingProfilePersist
                .filterNotNull()
                .debounce(250.milliseconds)
                .collectLatest { profile ->
                    withContext(NonCancellable) {
                        repo.saveProfile(profile)
                    }
                    nfcBus.updateProfile(profile)
                    val qrPayload = VCardSerializer.serialize(profile, VCardTarget.QR_CODE)
                    _uiState.update { current ->
                        current.copy(qrVCardPayload = qrPayload)
                    }
                }
        }
    }

    /**
     * Re-checks device NFC/HCE state when returning from system settings.
     */
    fun refreshNfcStatus() {
        _nfcAvailability.value = nfcMonitor.currentStatus()
    }

    /**
     * Enables or disables OS foreground HCE preferred routing for [activity].
     */
    fun setForegroundNfcPriority(activity: Activity, active: Boolean) {
        nfcMonitor.setForegroundPreferred(activity, active)
    }

    /**
     * Updates the in-memory [VCardProfile] synchronously and schedules debounced persistence.
     */
    fun updateProfile(transform: (VCardProfile) -> VCardProfile) {
        var updatedProfile: VCardProfile? = null
        _uiState.update { current ->
            val updated = transform(current.profile)
            updatedProfile = updated
            current.copy(profile = updated)
        }
        updatedProfile?.let { _pendingProfilePersist.value = it }
    }

    /**
     * Updates and persists [FieldVisibility] flags.
     */
    fun updateVisibility(transform: (FieldVisibility) -> FieldVisibility) {
        updateProfile { profile ->
            profile.copy(visibility = transform(profile.visibility))
        }
    }

    /**
     * Adds a new phone slot to the profile.
     */
    fun addPhone() {
        updateProfile { profile ->
            val nextId = "p${System.currentTimeMillis()}"
            profile.copy(
                phones = profile.phones + PhoneEntry(
                    id = nextId,
                    type = PhoneType.WORK,
                    number = ""
                )
            )
        }
    }

    /**
     * Updates a specific phone entry by [id].
     */
    fun updatePhone(id: String, transform: (PhoneEntry) -> PhoneEntry) {
        updateProfile { profile ->
            profile.copy(
                phones = profile.phones.map { entry ->
                    if (entry.id == id) {
                        transform(entry)
                    } else {
                        entry
                    }
                }
            )
        }
    }

    /**
     * Removes a phone slot if more than one exists.
     */
    fun removePhone(id: String) {
        updateProfile { profile ->
            val remaining = profile.phones.filterNot { it.id == id }
            if (remaining.isEmpty()) {
                profile.copy(phones = listOf(PhoneEntry(id = "p1", type = PhoneType.MOBILE)))
            } else {
                profile.copy(phones = remaining)
            }
        }
    }

    /**
     * Adds a new email slot to the profile.
     */
    fun addEmail() {
        updateProfile { profile ->
            val nextId = "e${System.currentTimeMillis()}"
            profile.copy(
                emails = profile.emails + EmailEntry(
                    id = nextId,
                    type = EmailType.PERSONAL,
                    address = ""
                )
            )
        }
    }

    /**
     * Updates a specific email entry by [id].
     */
    fun updateEmail(id: String, transform: (EmailEntry) -> EmailEntry) {
        updateProfile { profile ->
            profile.copy(
                emails = profile.emails.map { entry ->
                    if (entry.id == id) {
                        transform(entry)
                    } else {
                        entry
                    }
                }
            )
        }
    }

    /**
     * Removes an email slot if more than one exists.
     */
    fun removeEmail(id: String) {
        updateProfile { profile ->
            val remaining = profile.emails.filterNot { it.id == id }
            if (remaining.isEmpty()) {
                profile.copy(emails = listOf(EmailEntry(id = "e1", type = EmailType.WORK)))
            } else {
                profile.copy(emails = remaining)
            }
        }
    }

    /**
     * Imports a user avatar image from [uri], cropping it and generating a compact NFC thumbnail.
     */
    fun pickAvatar(uri: Uri) {
        viewModelScope.launch {
            val result = repo.saveAvatarFromUri(uri)
            if (result == null) {
                _events.emit(VKardUiEvent.ShowMessage("Could not decode selected photo"))
                return@launch
            }
            val (path, nfcBase64) = result
            updateProfile { profile ->
                profile.copy(avatarPath = path, avatarNfcBase64 = nfcBase64)
            }
            _events.emit(VKardUiEvent.ShowMessage("Profile photo updated"))
        }
    }

    /**
     * Removes the current profile photo.
     */
    fun clearAvatar() {
        val oldPath = _uiState.value.profile.avatarPath
        viewModelScope.launch {
            repo.clearImageFile(oldPath)
            updateProfile { profile ->
                profile.copy(avatarPath = null, avatarNfcBase64 = null)
            }
            _events.emit(VKardUiEvent.ShowMessage("Profile photo removed"))
        }
    }

    /**
     * Imports a company/brand logo from [uri].
     */
    fun pickCompanyLogo(uri: Uri) {
        viewModelScope.launch {
            val path = repo.saveCompanyLogoFromUri(uri)
            if (path == null) {
                _events.emit(VKardUiEvent.ShowMessage("Could not decode selected logo"))
                return@launch
            }
            updateProfile { profile ->
                profile.copy(companyLogoPath = path)
            }
            _events.emit(VKardUiEvent.ShowMessage("Brand logo updated"))
        }
    }

    /**
     * Removes the company/brand logo.
     */
    fun clearCompanyLogo() {
        val oldPath = _uiState.value.profile.companyLogoPath
        viewModelScope.launch {
            repo.clearImageFile(oldPath)
            updateProfile { profile ->
                profile.copy(companyLogoPath = null)
            }
        }
    }

    /**
     * Prepares a temporary `.vcf` file and launches Android's share sheet.
     */
    fun shareAsVcfFile() {
        viewModelScope.launch {
            val profile = _uiState.value.profile
            val uri = repo.createShareableVcfUri(profile)
            _events.emit(VKardUiEvent.ShareVcfUri(uri, profile.displayFullName()))
        }
    }

    /**
     * Writes `.vcf` to a user-selected document destination [uri].
     */
    fun exportVcfToUri(uri: Uri) {
        viewModelScope.launch {
            val ok = repo.exportVcfToUri(_uiState.value.profile, uri)
            val msg = if (ok) {
                "Saved vCard (.vcf) backup"
            } else {
                "Failed to save .vcf file"
            }
            _events.emit(VKardUiEvent.ShowMessage(msg))
        }
    }

    /**
     * Imports contact fields from a `.vcf` file at [uri].
     */
    fun importVcfFromUri(uri: Uri) {
        viewModelScope.launch {
            val imported = repo.importVcfFromUri(uri, _uiState.value.profile)
            if (imported == null) {
                _events.emit(VKardUiEvent.ShowMessage("Invalid or unsupported .vcf file"))
                return@launch
            }
            val qrPayload = withContext(Dispatchers.Default) {
                nfcBus.updateProfile(imported)
                VCardSerializer.serialize(imported, VCardTarget.QR_CODE)
            }
            _uiState.update { current ->
                current.copy(profile = imported, qrVCardPayload = qrPayload)
            }
            _pendingProfilePersist.value = null
            repo.saveProfile(imported)
            _events.emit(VKardUiEvent.ShowMessage("Imported contact into your V-Kard"))
        }
    }

    /**
     * Updates and persists [CardThemeConfig].
     */
    fun updateTheme(transform: (CardThemeConfig) -> CardThemeConfig) {
        val updated = transform(_uiState.value.themeConfig)
        viewModelScope.launch {
            repo.saveTheme(updated)
        }
    }

    fun applyPreset(preset: CardPreset) = updateTheme { it.applyPreset(preset) }
    fun setLayout(layout: CardLayoutStyle) = updateTheme { it.copy(layoutStyle = layout) }
    fun setPattern(pattern: CardPattern) = updateTheme { it.copy(pattern = pattern) }
    fun setFontStyle(font: CardFontStyle) = updateTheme { it.copy(fontStyle = font) }
    fun setAvatarShape(shape: AvatarShape) = updateTheme { it.copy(avatarShape = shape) }
    fun setAppThemeMode(mode: AppThemeMode) = updateTheme { it.copy(appThemeMode = mode) }

    fun resetThemeToDefault() {
        updateTheme { CardThemeConfig() }
        viewModelScope.launch {
            _events.emit(VKardUiEvent.ShowMessage("Card design reset to Obsidian Pro"))
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VKardViewModel(container) as T
        }
    }
}
