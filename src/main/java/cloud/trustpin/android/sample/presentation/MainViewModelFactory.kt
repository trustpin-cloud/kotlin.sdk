package cloud.trustpin.android.sample.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import cloud.trustpin.android.sample.ServiceLocator

/**
 * Manual factory pulling collaborators from [ServiceLocator]. A real app
 * would use a DI framework — this is the simplest equivalent that keeps the
 * activity ignorant of construction.
 */
class MainViewModelFactory(
    private val locator: ServiceLocator,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(MainViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return MainViewModel(
            configurationRepository = locator.configurationRepository,
            configurePinning = { logger -> locator.configurePinningUseCase(logger) },
            configureFromAssets = { logger -> locator.configurePinningFromAssetsUseCase(logger) },
            testConnection = { logger -> locator.testPinnedConnectionUseCase(logger) },
            validateConnection = { logger -> locator.validateConnectionUseCase(logger) },
            attestationRepository = locator.attestationRepository,
            setUpAttestation = { logger -> locator.setUpAttestationUseCase(logger) },
            callProtectedEndpoint = { logger -> locator.callProtectedEndpointUseCase(logger) },
            callSensitiveOperation = { logger -> locator.callSensitiveOperationUseCase(logger) },
            signOut = { logger -> locator.signOutUseCase(logger) },
            resetAttestation = { logger -> locator.resetAttestationUseCase(logger) },
            // The on-screen log, attestation SDK lines and events included, also
            // goes to logcat so `adb logcat -s TrustPinSample` tells the whole story.
            mirrorLog = { entry -> Log.println(entry.level.priority, LOG_TAG, entry.message) },
        ) as T
    }

    private companion object {
        const val LOG_TAG = "TrustPinSample"
    }
}
