package cloud.trustpin.android.sample.presentation

/**
 * User intents the activity forwards to [MainViewModel.dispatch]. Keeping
 * these as a sealed hierarchy means new buttons add one case here and one
 * branch in the ViewModel, never a new public method on the ViewModel.
 */
sealed interface UiAction {
    data class Configure(
        val organizationId: String,
        val projectId: String,
        val publicKey: String,
    ) : UiAction

    data object ConfigureFromAssets : UiAction

    data class TestConnection(val url: String) : UiAction

    data class ValidateConnection(val url: String) : UiAction

    data object ClearLog : UiAction

    data object SetupAttestation : UiAction

    data object CallProtectedEndpoint : UiAction

    data object CallSensitiveOperation : UiAction

    data object SignOut : UiAction

    data object ResetAttestation : UiAction

    data object ConsumeTransientMessage : UiAction

    data class SelectTab(val tab: UiState.Tab) : UiAction
}
