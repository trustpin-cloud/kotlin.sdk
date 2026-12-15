package cloud.trustpin.android.sample.domain

import cloud.trustpin.android.sample.domain.model.DomainError
import cloud.trustpin.android.sample.domain.usecase.ValidateConnectionUseCase
import cloud.trustpin.android.sample.fakes.FakeConnectionRepository
import cloud.trustpin.android.sample.fakes.RecordingLogger
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The sample's connection check (TrustPin 8 `validateConnection`), with a fake repository. */
class ValidateConnectionUseCaseTest {

    private val logger = RecordingLogger()
    private val connections = FakeConnectionRepository()
    private val useCase = ValidateConnectionUseCase(connections, logger)

    @Test
    fun checksTheHostOnPort443ByDefault() = runTest {
        val verdict = useCase("https://api.example.com/health.json")
        assertEquals(listOf("api.example.com" to 443), connections.calls)
        assertEquals("LEAF_KEY", verdict.matchedPin)
        assertTrue(logger.lines.contains("success" to "Connection accepted by TrustPin"))
        assertTrue(logger.lines.contains("info" to "Matched pin: LEAF_KEY, CA coverage: NOT_CONFIGURED"))
    }

    @Test
    fun checksThePortTheUrlNames() = runTest {
        useCase("https://api.example.com:8443/")
        assertEquals(listOf("api.example.com" to 8443), connections.calls)
    }

    @Test
    fun blankOrInvalidUrlIsRefusedWithoutAConnection() = runTest {
        for (url in listOf("", "   ", "not a url", "https:///path")) {
            assertFailsWith<DomainError.Validation>(url) { useCase(url) }
        }
        assertTrue(connections.calls.isEmpty())
    }

    @Test
    fun refusalIsLoggedAndRethrown() = runTest {
        connections.error = DomainError.Pinning("PinsMismatch", "PinsMismatch")
        val thrown = assertFailsWith<DomainError.Pinning> { useCase("https://api.example.com") }
        assertEquals("PinsMismatch", thrown.typeName)
        assertTrue(logger.lines.contains("error" to "Connection check failed: PinsMismatch"))
    }
}
