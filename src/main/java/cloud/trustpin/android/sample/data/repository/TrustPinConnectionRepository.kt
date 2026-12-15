package cloud.trustpin.android.sample.data.repository

import cloud.trustpin.android.sample.data.mapErrors
import cloud.trustpin.android.sample.domain.model.ConnectionVerdict
import cloud.trustpin.android.sample.domain.repository.ConnectionRepository
import cloud.trustpin.kotlin.sdk.TrustPin
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Checks the server with [TrustPin.validateConnection]: the SDK opens a TLS connection to the
 * host and port, completes the handshake, sends nothing, closes it, and returns the verdict of
 * its trust evaluation. A refusal throws the SDK's error, which [mapErrors] turns into a
 * [cloud.trustpin.android.sample.domain.model.DomainError].
 *
 * TrustPin 8 removed `fetchCertificate`: a certificate obtained outside a pinned connection
 * proved nothing. `validateConnection` returns no certificate.
 */
class TrustPinConnectionRepository(
    private val ioDispatcher: CoroutineDispatcher,
) : ConnectionRepository {

    override suspend fun validate(host: String, port: Int): ConnectionVerdict = mapErrors("Failed to check the server") {
        val outcome = withContext(ioDispatcher) { TrustPin.validateConnection(host, port) }
        ConnectionVerdict(
            host = host,
            port = port,
            matchedPin = outcome.matchedPin.name,
            caCoverage = outcome.caCoverage.name,
        )
    }
}
