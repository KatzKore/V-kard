package com.katzkore.vkard

import android.content.Context
import com.katzkore.vkard.data.ProfileRepository
import com.katzkore.vkard.nfc.NfcSessionBus
import com.katzkore.vkard.nfc.NfcStateMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Lightweight manual dependency container keeping app wiring simple and explicit.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val profileRepository = ProfileRepository(appContext)
    val nfcSessionBus = NfcSessionBus()
    val nfcStateMonitor = NfcStateMonitor(appContext)

    init {
        appScope.launch {
            profileRepository.profileFlow.collectLatest { profile ->
                nfcSessionBus.updateProfile(profile)
            }
        }
    }
}
